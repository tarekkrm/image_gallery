<script setup lang="ts">
import { ref, onMounted, watch, computed } from "vue";
import {
  getAllImages, getImagePath, getMetaData, getLikeStatus,
  likeImage, unlikeImage, deleteKeyword, addKeyword,
  getSimilarImages, // Needed for the descriptor search
  type Image as GalleryImage, type ImageMetadata
} from "../http-api";
import { currentUser } from "../auth";

import { useImageProcessing } from "./useImageProcessing";
import ImageCanvasView from "./ImageCanvasView.vue";
import ImageDetailsSidebar from "./ImageDetailsSidebar.vue";
import ImageAdjustPanel from "./ImageAdjustPanel.vue";
import ImageCarousel from "./ImageCarousel.vue";

const { 
  brightness, contrast, activeFilterId, activeFilterCss, 
  FILTERS, resetAdjustments, downloadProcessedImage 
} = useImageProcessing();

// --- STATE ---
const images = ref<GalleryImage[]>([]);
const selectedImage = ref<GalleryImage | null>(null);
const metaData = ref<ImageMetadata | null>(null);

// Similarity State
const similarImages = ref<{ id: number; score: number }[]>([]);
const similarityCount = ref(6);
const selectedDescriptor = ref("rgb"); // Default algorithm

// Banana State
const bananaCount = ref(0);
const userHasBananaed = ref(false);
const bananaError = ref("");

const canManage = computed(() => currentUser.value !== null);

// --- METHODS ---

/**
 * Loads all image-related data (Metadata, Likes, Similarities)
 */
const loadAllDetails = async (id: number) => {
  try {
    const [meta, status, similar] = await Promise.all([
      getMetaData(id),
      getLikeStatus(id),
      getSimilarImages(id, selectedDescriptor.value, similarityCount.value)
    ]);
    
    // Check if meta.size exists (e.g. "1920x1080")
    metaData.value = meta;
    bananaCount.value = status.count;
    userHasBananaed.value = status.liked;
    similarImages.value = similar;
  } catch (err) {
    console.error("Error loading image data:", err);
  }
};

const handleAddKeyword = async (tag: string) => {
  if (!selectedImage.value) return;
  await addKeyword(selectedImage.value.id, tag);
  await loadAllDetails(selectedImage.value.id); 
};

const handleDeleteKeyword = async (tag: string) => {
  if (!selectedImage.value) return;
  await deleteKeyword(selectedImage.value.id, tag);
  await loadAllDetails(selectedImage.value.id);
};

const handleLike = async () => {
  if (!selectedImage.value || !canManage.value) return;
  try {
    if (userHasBananaed.value) await unlikeImage(selectedImage.value.id);
    else await likeImage(selectedImage.value.id);
    await loadAllDetails(selectedImage.value.id);
  } catch (e) { bananaError.value = "Auth error."; }
};

const downloadRaw = async () => {
  if (!selectedImage.value) return;
  const url = getImagePath(selectedImage.value.id);
  const response = await fetch(url);
  const blob = await response.blob();
  const link = document.createElement("a");
  link.href = URL.createObjectURL(blob);
  link.download = `ORIGINAL_${selectedImage.value.name}.jpg`;
  link.click();
};

// --- WATCHERS ---

// Trigger a new search whenever the algorithm or count changes
watch([similarityCount, selectedDescriptor], () => {
  if (selectedImage.value) {
    loadAllDetails(selectedImage.value.id);
  }
});

watch(() => selectedImage.value?.id, (id) => {
  if (id) {
    resetAdjustments();
    loadAllDetails(id);
  }
});

onMounted(async () => {
  images.value = await getAllImages();
});
</script>

<template>
  <div class="gallery-container">
    <ImageCarousel 
      v-if="!selectedImage" 
      :images="images" 
      :can-manage="canManage" 
      @select="selectedImage = $event" 
    />

    <div v-else class="editor-view">
      <button @click="selectedImage = null" class="btn-back">← Back</button>

      <div class="editor-layout">
        <ImageCanvasView 
          :image-path="getImagePath(selectedImage.id)" 
          :filter-css="activeFilterCss" 
        />
        
        <ImageDetailsSidebar 
          :image="selectedImage" 
          :meta-data="metaData"
          :can-manage="canManage" 
          :banana-count="bananaCount"
          :user-has-bananaed="userHasBananaed" 
          :banana-error="bananaError"
          @toggle-banana="handleLike"
          @add-keyword="handleAddKeyword"
          @delete-keyword="handleDeleteKeyword"
          @download-original="downloadRaw"
          @refresh-meta="loadAllDetails(selectedImage.id)"
        />
      </div>

      <ImageAdjustPanel 
        v-model:brightness="brightness" 
        v-model:contrast="contrast"
        v-model:activeFilterId="activeFilterId" 
        :filters="FILTERS"
        @reset="resetAdjustments"
        @download="downloadProcessedImage(selectedImage.id, selectedImage.name)"
      />

      <section class="similarity-section">
        <div class="similarity-header">
          <h3>Similar Images</h3>
          <div class="similarity-settings">
            <div class="input-group">
              <label>Algorithm:</label>
              <select v-model="selectedDescriptor">
                <option value="rgb">RGB Histogram</option>
                <option value="hsv">HSV Histogram</option>
                <option value="gradient">Gradient</option>
              </select>
            </div>
            <div class="input-group">
              <label>Limit: {{ similarityCount }}</label>
              <input type="range" v-model="similarityCount" min="1" max="24" />
            </div>
          </div>
        </div>

        <div class="similar-grid">
          <div 
            v-for="sim in similarImages" 
            :key="sim.id" 
            class="sim-card"
            @click="selectedImage = { id: sim.id, name: 'Similar' } as any"
          >
            <img :src="getImagePath(sim.id)" />
            <div class="sim-badge">Score: {{ sim.score.toFixed(3) }}</div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.editor-layout { display: flex; gap: 20px; align-items: flex-start; }
.btn-back { margin-bottom: 15px; padding: 8px 16px; border-radius: 8px; cursor: pointer; border: none; background: #f1f5f9; font-weight: bold; }

.similarity-section { margin-top: 40px; padding-top: 20px; border-top: 2px solid #e2e8f0; }
.similarity-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.similarity-settings { display: flex; gap: 20px; background: #f8fafc; padding: 10px 15px; border-radius: 8px; }
.input-group { display: flex; align-items: center; gap: 8px; font-size: 13px; }

.similar-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(140px, 1fr)); gap: 15px; }
.sim-card { cursor: pointer; border-radius: 10px; overflow: hidden; background: #000; position: relative; transition: transform 0.2s; }
.sim-card:hover { transform: scale(1.03); }
.sim-card img { width: 100%; height: 100px; object-fit: cover; opacity: 0.8; }
.sim-badge { position: absolute; bottom: 0; width: 100%; font-size: 10px; background: rgba(0,0,0,0.6); color: #fff; text-align: center; padding: 3px 0; }
</style>