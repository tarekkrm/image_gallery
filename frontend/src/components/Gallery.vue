<script setup lang="ts">
import { ref, onMounted, watch, computed } from "vue";
import {
  getAllImages,
  getImagePath,
  getMetaData,
  getLikeStatus,
  likeImage,
  unlikeImage,
  deleteKeyword,
  addKeyword,
  getSimilarImages,
  deleteImage,
  type Image as GalleryImage,
  type ImageMetadata,
} from "../http-api";
import { currentUser } from "../auth";
import { useImageProcessing } from "./useImageProcessing";
import ImageCanvasView from "./ImageCanvasView.vue";
import ImageDetailsSidebar from "./ImageDetailsSidebar.vue";
import ImageAdjustPanel from "./ImageAdjustPanel.vue";
import ImageCarousel from "./ImageCarousel.vue";

const {
  brightness,
  contrast,
  activeFilterId,
  activeFilterCss,
  FILTERS,
  resetAdjustments,
  downloadProcessedImage,
} = useImageProcessing();

const images = ref<GalleryImage[]>([]);
const selectedImage = ref<GalleryImage | null>(null);
const metaData = ref<ImageMetadata | null>(null);
const similarImages = ref<{ id: number; score: number }[]>([]);
const similarityCount = ref(6);
const selectedDescriptor = ref("rgb");
const bananaCount = ref(0);
const userHasBananaed = ref(false);
const bananaError = ref("");

const canManage = computed(() => currentUser.value !== null);

const loadAllDetails = async (id: number) => {
  try {
    const [meta, status, similar] = await Promise.all([
      getMetaData(id),
      getLikeStatus(id),
      getSimilarImages(id, selectedDescriptor.value, similarityCount.value),
    ]);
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
  } catch (e) {
    bananaError.value = "Auth error.";
  }
};

const downloadRaw = async () => {
  if (!selectedImage.value) return;
  const res = await fetch(getImagePath(selectedImage.value.id));
  const blob = await res.blob();
  const link = document.createElement("a");
  link.href = URL.createObjectURL(blob);
  link.download = `ORIGINAL_${selectedImage.value.name}.jpg`;
  link.click();
};

/**
 * Deletes an image from the carousel view and refreshes the list.
 *
 * @param imageId identifier of the image to delete
 */
const deleteFromGallery = async (imageId: number) => {
  if (!confirm("Delete this image permanently?")) return;
  try {
    await deleteImage(imageId);
    images.value = images.value.filter((img) => img.id !== imageId);
  } catch (err) {
    console.error("Delete failed:", err);
  }
};

/**
 * Downloads an image directly from the carousel without opening the detail view.
 *
 * @param image image to download
 */
const downloadFromCarousel = async (image: GalleryImage) => {
  const res = await fetch(getImagePath(image.id));
  const blob = await res.blob();
  const link = document.createElement("a");
  link.href = URL.createObjectURL(blob);
  link.download = `IMG_${image.name}.jpg`;
  link.click();
};

watch([similarityCount, selectedDescriptor], () => {
  if (selectedImage.value) loadAllDetails(selectedImage.value.id);
});
watch(
  () => selectedImage.value?.id,
  (id) => {
    if (id) {
      resetAdjustments();
      loadAllDetails(id);
    }
  },
);
onMounted(async () => {
  images.value = await getAllImages();
});
</script>

<template>
  <div class="gallery-root">
    <ImageCarousel
      v-if="!selectedImage"
      :images="images"
      :can-manage="canManage"
      @select="selectedImage = $event"
      @delete="deleteFromGallery"
      @download="downloadFromCarousel"
    />

    <div v-else class="editor">
      <!-- Top bar -->
      <div class="editor-bar">
        <button @click="selectedImage = null" class="btn-back">
          &#8592; Gallery
        </button>
        <div class="editor-breadcrumb">
          <span class="bc-label">Editing</span>
          <span class="bc-name">{{ selectedImage.name }}</span>
        </div>
      </div>

      <div class="editor-rule"></div>

      <!-- Canvas + sidebar -->
      <div class="editor-main">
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

      <!-- Adjust panel -->
      <ImageAdjustPanel
        v-model:brightness="brightness"
        v-model:contrast="contrast"
        v-model:activeFilterId="activeFilterId"
        :filters="FILTERS"
        @reset="resetAdjustments"
        @download="downloadProcessedImage(selectedImage.id, selectedImage.name)"
      />

      <!-- Similarity -->
      <section class="sim-section">
        <div class="sim-head">
          <div class="sim-title-block">
            <p class="sim-label">Visual Search</p>
            <h3>Similar Images</h3>
          </div>
          <div class="sim-controls">
            <div class="ctrl">
              <span>Algorithm</span>
              <select v-model="selectedDescriptor">
                <option value="rgb">RGB</option>
                <option value="hsv">HSV</option>
                <option value="gradient">Gradient</option>
                <option value="hog">Hog</option>
              </select>
            </div>
            <div class="ctrl">
              <span>Count: {{ similarityCount }}</span>
              <input type="range" v-model="similarityCount" min="1" max="24" />
            </div>
          </div>
        </div>

        <div class="sim-grid">
          <div
            v-for="sim in similarImages"
            :key="sim.id"
            class="sim-card"
            @click="selectedImage = { id: sim.id, name: 'Similar' } as any"
          >
            <img :src="getImagePath(sim.id)" loading="lazy" />
            <div class="sim-score">{{ sim.score.toFixed(3) }}</div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.gallery-root {
  max-width: 1320px;
  margin: 0 auto;
  animation: emerge 0.3s ease;
}

/* Editor */
.editor {
  animation: emerge 0.25s ease;
}

.editor-bar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 14px;
}

.btn-back {
  padding: 7px 14px;
  background: none;
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
  color: var(--ink-2);
  font-family: inherit;
  font-size: 0.8rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.18s;
  flex-shrink: 0;
  letter-spacing: 0.01em;
}
.btn-back:hover {
  color: var(--ink);
  border-color: var(--rule-3);
}

.editor-breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  overflow: hidden;
}

.bc-label {
  font-size: 0.64rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-4);
  flex-shrink: 0;
}

.bc-name {
  font-size: 0.9rem;
  font-weight: 700;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.editor-rule {
  height: 1px;
  background: var(--rule);
  margin-bottom: 18px;
}

.editor-main {
  display: flex;
  gap: 18px;
  align-items: flex-start;
}

/* Similarity */
.sim-section {
  margin-top: 18px;
  background: var(--white);
  border: 1px solid var(--rule);
  border-radius: var(--r-xl);
  padding: 20px 22px;
}

.sim-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 16px;
  flex-wrap: wrap;
  gap: 12px;
}

.sim-label {
  font-size: 0.64rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-4);
  margin-bottom: 4px;
}

h3 {
  font-size: 1.1rem;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--ink);
  margin: 0;
}

.sim-controls {
  display: flex;
  gap: 14px;
  background: var(--paper);
  border: 1px solid var(--rule);
  padding: 8px 14px;
  border-radius: var(--r-lg);
  flex-wrap: wrap;
}

.ctrl {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 0.78rem;
  color: var(--ink-3);
  font-weight: 500;
}

.ctrl select {
  padding: 4px 9px;
  background: var(--white);
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
  color: var(--ink);
  font-size: 0.78rem;
  font-family: inherit;
  outline: none;
  cursor: pointer;
}

.ctrl input[type="range"] {
  accent-color: var(--amber);
  width: 90px;
  cursor: pointer;
}

.sim-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(138px, 1fr));
  gap: 10px;
}

.sim-card {
  cursor: pointer;
  border-radius: var(--r-lg);
  overflow: hidden;
  background: var(--paper);
  position: relative;
  border: 1px solid var(--rule);
  transition:
    transform 0.18s,
    box-shadow 0.18s;
}
.sim-card:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-sm);
}
.sim-card img {
  width: 100%;
  height: 96px;
  object-fit: cover;
  display: block;
}

.sim-score {
  position: absolute;
  bottom: 0;
  width: 100%;
  background: rgba(240, 235, 224, 0.92);
  backdrop-filter: blur(4px);
  color: var(--amber);
  font-family: "Courier New", monospace;
  font-size: 0.66rem;
  font-weight: 400;
  text-align: center;
  padding: 3px;
  border-top: 1px solid var(--rule);
}

@media (max-width: 1024px) {
  .editor-main {
    flex-direction: column;
  }
}
@media (max-width: 768px) {
  .sim-head {
    flex-direction: column;
    align-items: flex-start;
  }
  .sim-controls {
    width: 100%;
  }
}
</style>
