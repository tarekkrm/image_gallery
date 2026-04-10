<script setup lang="ts">
import { ref, onMounted, watch, computed } from "vue";
/**
 * 1. FIX: IMPORT ALIAS
 * We rename 'Image' to 'GalleryImage' to avoid a crash with the 
 * browser's built-in 'Image' object used in canvas processing.
 */
import {
  getAllImages,
  getImagePath,
  getMetaData,
  getLikeStatus,
  likeImage,
  unlikeImage,
  deleteKeyword,
  type Image as GalleryImage, 
  type ImageMetadata,
} from "../http-api";
import { currentUser } from "../auth";

// 2. Logic & Sub-components Imports
import { useImageProcessing } from "./useImageProcessing";
import ImageCanvasView from "./ImageCanvasView.vue";
import ImageDetailsSidebar from "./ImageDetailsSidebar.vue";
import ImageAdjustPanel from "./ImageAdjustPanel.vue";
import ImageCarousel from "./ImageCarousel.vue";

// Destructure tools from the processing composable
const { 
  brightness, contrast, activeFilterId, activeFilterCss, 
  FILTERS, resetAdjustments, downloadProcessedImage 
} = useImageProcessing();

// --- STATE MANAGEMENT ---
const images = ref<GalleryImage[]>([]);
const allImages = ref<GalleryImage[]>([]);
const selectedImage = ref<GalleryImage | null>(null);
const metaData = ref<ImageMetadata | null>(null);
const isLoading = ref(true);

// Banana (Like) State
const bananaCount = ref(0);
const userHasBananaed = ref(false);
const bananaError = ref("");

// Auth Computed
const canManage = computed(() => currentUser.value !== null);

// --- CORE METHODS ---

/**
 * Loads all images for the gallery grid
 */
const loadImages = async () => {
  isLoading.value = true;
  try {
    const fetched = await getAllImages();
    allImages.value = fetched;
    images.value = [...fetched];
  } catch (err) {
    console.error("Failed to load gallery:", err);
  } finally {
    isLoading.value = false;
  }
};

/**
 * Loads specific data (Metadata + Likes) when an image is opened
 */
const loadFullDetails = async (id: number) => {
  try {
    // Parallel fetch for speed
    const [meta, status] = await Promise.all([
      getMetaData(id),
      getLikeStatus(id)
    ]);
    metaData.value = meta;
    bananaCount.value = status.count;
    userHasBananaed.value = status.liked;
  } catch (err) {
    console.error("Failed to load details:", err);
  }
};

/**
 * Handles the Like/Unlike logic
 */
const handleToggleLike = async () => {
  if (!selectedImage.value || !canManage.value) return;
  
  const wasLiked = userHasBananaed.value;
  // Optimistic Update (UI updates before server responds)
  userHasBananaed.value = !wasLiked;
  bananaCount.value += wasLiked ? -1 : 1;

  try {
    if (wasLiked) await unlikeImage(selectedImage.value.id);
    else await likeImage(selectedImage.value.id);
  } catch (e) {
    // Revert on failure
    userHasBananaed.value = wasLiked;
    bananaCount.value += wasLiked ? 1 : -1;
    bananaError.value = "Auth failed or server error.";
  }
};

/**
 * Deletes a keyword and refreshes metadata
 */
const handleDeleteKeyword = async (kw: string) => {
  if (!selectedImage.value) return;
  try {
    await deleteKeyword(selectedImage.value.id, kw);
    await loadFullDetails(selectedImage.value.id); 
  } catch (err) {
    console.error("Delete keyword failed:", err);
  }
};

/**
 * Downloads the RAW original file (No filters)
 */
const downloadRaw = async () => {
  if (!selectedImage.value) return;
  const url = getImagePath(selectedImage.value.id);
  const response = await fetch(url);
  const blob = await response.blob();
  const blobUrl = URL.createObjectURL(blob);
  
  const link = document.createElement("a");
  link.href = blobUrl;
  link.download = `ORIGINAL_${selectedImage.value.name}.jpg`;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(blobUrl);
};

// --- WATCHERS ---

// When a new image is selected, reset editor and fetch all details
watch(() => selectedImage.value?.id, (newId) => {
  if (newId) {
    resetAdjustments();
    loadFullDetails(newId);
  }
});

onMounted(() => {
  loadImages();
});
</script>

<template>
  <div class="gallery-container">
    <div v-if="!selectedImage">
      <h2 class="title">Media Library</h2>
      <div v-if="isLoading" class="loading">Fetching images...</div>
      <ImageCarousel 
        v-else
        :images="images" 
        @select="selectedImage = $event" 
      />
    </div>

    <div v-else class="detail-view">
      <div class="header">
        <button @click="selectedImage = null" class="back-btn">← Back to Gallery</button>
      </div>

      <div class="main-content-layout">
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
          @toggle-banana="handleToggleLike"
          @delete-keyword="handleDeleteKeyword"
          @download-original="downloadRaw"
          @refresh-meta="loadFullDetails(selectedImage.id)"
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
    </div>
  </div>
</template>

<style scoped>
.gallery-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

.detail-view {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.main-content-layout {
  display: flex;
  gap: 30px;
  align-items: flex-start;
}

.back-btn {
  padding: 10px 20px;
  border: none;
  border-radius: 8px;
  background: #f1f5f9;
  font-weight: bold;
  cursor: pointer;
  transition: background 0.2s;
}

.back-btn:hover {
  background: #e2e8f0;
}

.loading {
  text-align: center;
  padding: 100px;
  color: #64748b;
}

@media (max-width: 1024px) {
  .main-content-layout {
    flex-direction: column;
  }
}
</style>