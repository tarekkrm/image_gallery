<script setup lang="ts">
import { ref, onMounted, watch, computed } from "vue";
/**
 * 1. FIX: TYPE ALIASING
 * We rename 'Image' to 'GalleryImage' to prevent conflicts 
 * with the browser's native 'Image' constructor.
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

// 2. LOGIC & COMPONENT IMPORTS
import { useImageProcessing } from "./useImageProcessing";
import ImageCanvasView from "./ImageCanvasView.vue";
import ImageDetailsSidebar from "./ImageDetailsSidebar.vue";
import ImageAdjustPanel from "./ImageAdjustPanel.vue";
import ImageCarousel from "./ImageCarousel.vue";

// Destructure reactive state and methods from our custom logic
const { 
  brightness, 
  contrast, 
  activeFilterId, 
  activeFilterCss, 
  FILTERS, 
  resetAdjustments, 
  downloadProcessedImage 
} = useImageProcessing();

// --- STATE ---
const images = ref<GalleryImage[]>([]);
const allImages = ref<GalleryImage[]>([]);
const selectedImage = ref<GalleryImage | null>(null);
const metaData = ref<ImageMetadata | null>(null);
const isLoading = ref(true);

// Banana (Like) logic state
const bananaCount = ref(0);
const userHasBananaed = ref(false);
const bananaError = ref("");

// Auth check: Controls if user can edit/like/delete
const canManage = computed(() => currentUser.value !== null);

// --- METHODS ---

/**
 * Loads all images for the initial grid view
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
 * Loads specific data (Metadata and Like status) when an image is selected
 */
const loadFullDetails = async (id: number) => {
  try {
    // Parallel fetching for better performance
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
 * Handles the Like/Unlike functionality
 */
const handleToggleLike = async () => {
  if (!selectedImage.value || !canManage.value) return;
  
  const wasLiked = userHasBananaed.value;
  // Optimistic UI update
  userHasBananaed.value = !wasLiked;
  bananaCount.value += wasLiked ? -1 : 1;

  try {
    if (wasLiked) await unlikeImage(selectedImage.value.id);
    else await likeImage(selectedImage.value.id);
  } catch (e) {
    // Revert state if server call fails
    userHasBananaed.value = wasLiked;
    bananaCount.value += wasLiked ? 1 : -1;
    bananaError.value = "Failed to update like. Check your connection.";
  }
};

/**
 * Deletes a keyword and refreshes the metadata display
 */
const handleDeleteKeyword = async (kw: string) => {
  if (!selectedImage.value) return;
  try {
    await deleteKeyword(selectedImage.value.id, kw);
    await loadFullDetails(selectedImage.value.id); 
  } catch (err) {
    console.error("Keyword deletion failed:", err);
  }
};

/**
 * Downloads the original raw file (bypassing CSS filters)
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

// When a user selects an image, clear filters and fetch info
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
      <div v-if="isLoading" class="loading">Fetching data...</div>
      
      <ImageCarousel 
        v-else
        :images="images" 
        :can-manage="canManage"
        @select="selectedImage = $event" 
      />
    </div>

    <div v-else class="detail-view">
      <div class="navigation-bar">
        <button @click="selectedImage = null" class="back-btn">← Return to Gallery</button>
      </div>

      <div class="main-editor-layout">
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
/* Page Layout Styling */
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

.main-editor-layout {
  display: flex;
  gap: 30px;
  align-items: flex-start;
}

.back-btn {
  padding: 12px 24px;
  border: none;
  border-radius: 10px;
  background: #f1f5f9;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s;
}

.back-btn:hover {
  background: #e2e8f0;
  transform: translateX(-5px);
}

.loading {
  text-align: center;
  padding: 100px;
  color: #94a3b8;
  font-size: 1.2rem;
}

/* Vertical stack on small screens */
@media (max-width: 1024px) {
  .main-editor-layout {
    flex-direction: column;
  }
}
</style>