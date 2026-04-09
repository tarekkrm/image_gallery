<script setup lang="ts">
import { ref, onMounted, watch, computed } from "vue";
import {
  getAllImages,
  deleteImage,
  getImagePath,
  getMetaData,
  getSimilarImages,
  getAllKeywords,
  addKeyword,
  deleteKeyword,
  searchImageIds,
  likeImage,
  unlikeImage,
  getLikeStatus,
  type Image,
  type ImageMetadata,
  type LikeStatus,
} from "../http-api";
import { currentUser } from "../auth";
import ImageCarousel from "./ImageCarousel.vue";
// --- ADDED: Import the new comment component ---
import CommentForm from "../components/CommentForm.vue";

// Types used locally for similarity results.
interface SimilarImage {
  id: number;
  score: number;
}

// Core page state: gallery content, loading state and selected image.
const images = ref<Image[]>([]);
const isLoading = ref(true);
const errorMessage = ref("");
const selectedImage = ref<Image | null>(null);

// Detail panel state: metadata and similarity results for the selected image.
const metaData = ref<ImageMetadata | null>(null);
const similarImages = ref<SimilarImage[]>([]);
const isSearchingSimilar = ref(false);

// Similarity search settings controlled by the detail panel.
const similarityCount = ref(5);
const selectedDescriptor = ref("rgb");

// Keyword edition state for the selected image.
const allKeywords = ref<string[]>([]);
const newKeyword = ref("");
const keywordError = ref("");
const keywordSuccess = ref("");

// Banana (like) state for the currently selected image.
const bananaCount = ref(0);
const userHasBananaed = ref(false);
const bananaError = ref("");

// Search/filter state for the gallery view.
const allImages = ref<Image[]>([]); // To keep a full local copy
const isSearching = ref(false);
const searchCriteria = ref({
  name: "",
  format: "",
  width: null as number | null,
  height: null as number | null,
});
const searchKeywordsInput = ref("");
const canManageImages = computed(() => currentUser.value !== null);

// Computed keyword suggestions used by the add-keyword autocomplete.
const filteredKeywords = computed(() => {
  if (!newKeyword.value.trim()) return allKeywords.value;
  return allKeywords.value.filter((kw) =>
    kw.toLowerCase().includes(newKeyword.value.toLowerCase()),
  );
});

/**
 * Loads the gallery image list from the backend and refreshes both local collections.
 */
const loadImages = async () => {
  isLoading.value = true;
  errorMessage.value = "";
  try {
    const fetchedImages = await getAllImages();
    allImages.value = fetchedImages;
    // Keep both the full dataset and the currently displayed subset in sync.
    images.value = [...fetchedImages];
  } catch (error) {
    errorMessage.value = "Failed to load images from server";
  } finally {
    isLoading.value = false;
  }
};

/**
 * Loads the global keyword list used by the gallery autocomplete.
 */
const loadKeywords = async () => {
  try {
    allKeywords.value = await getAllKeywords();
  } catch (error) {
    console.error("Error loading keywords:", error);
  }
};

/**
 * Loads the metadata displayed in the selected image detail panel.
 *
 * @param id identifier of the selected image
 */
const loadMetaData = async (id: number) => {
  try {
    metaData.value = await getMetaData(id);
  } catch (error) {
    console.error("Error loading metadata:", error);
  }
};

/**
 * Loads the similarity results for the selected image using the active descriptor settings.
 *
 * @param id identifier of the selected image
 */
const loadSimilarImages = async (id: number) => {
  isSearchingSimilar.value = true;
  try {
    const results = await getSimilarImages(
      id,
      selectedDescriptor.value,
      similarityCount.value,
    );
    similarImages.value = results;
  } catch (error) {
    similarImages.value = [];
  } finally {
    isSearchingSimilar.value = false;
  }
};

/**
 * Applies the current gallery search filters and updates the visible image subset.
 */
const executeSearch = async () => {
  if (
    !searchCriteria.value.name &&
    !searchCriteria.value.format &&
    !searchCriteria.value.width &&
    !searchCriteria.value.height &&
    !searchKeywordsInput.value
  ) {
    resetSearch();
    return;
  }

  isSearching.value = true;
  errorMessage.value = "";

  try {
    const kws = searchKeywordsInput.value
      .split(",")
      .map((k) => k.trim())
      .filter((k) => k);

    const matchingIds = await searchImageIds({
      name: searchCriteria.value.name || undefined,
      format: searchCriteria.value.format || undefined,
      // Convert null UI values to undefined so omitted filters are not sent.
      width: searchCriteria.value.width ?? undefined,
      height: searchCriteria.value.height ?? undefined,
      keywords: kws.length > 0 ? kws.join(",") : undefined,
    });

    images.value = allImages.value.filter((img) =>
      matchingIds.includes(img.id),
    );
  } catch (error: any) {
    images.value = [];
  } finally {
    isSearching.value = false;
  }
};

/**
 * Opens the image detail panel for the selected gallery item.
 *
 * @param image image chosen by the user
 */
const openImage = (image: Image) => {
  selectedImage.value = image;
};

/**
 * Closes the image detail panel and returns to the gallery overview.
 */
const closeDetail = () => {
  selectedImage.value = null;
  resetZoom();
};

/**
 * Adds the keyword currently typed in the detail panel to the selected image.
 */
const submitAddKeyword = async () => {
  if (!canManageImages.value || !newKeyword.value.trim() || !selectedImage.value) return;

  keywordError.value = "";
  keywordSuccess.value = "";

  try {
    await addKeyword(selectedImage.value.id, newKeyword.value.trim());

    // Apply the change locally right away so the modal updates without a full reload.
    if (
      metaData.value &&
      !metaData.value.keywords.includes(newKeyword.value.trim())
    ) {
      metaData.value.keywords.push(newKeyword.value.trim());
    }

    // Keep the autocomplete source list in sync if the keyword is new.
    if (!allKeywords.value.includes(newKeyword.value.trim())) {
      allKeywords.value.push(newKeyword.value.trim());
    }

    keywordSuccess.value = `Added!`;
    newKeyword.value = "";
    setTimeout(() => {
      keywordSuccess.value = "";
    }, 3000);
  } catch (error: any) {
    keywordError.value = "Error adding keyword";
  }
};

/**
 * Removes a keyword from the selected image and refreshes the keyword cache.
 *
 * @param kw keyword to remove from the selected image
 */
const submitDeleteKeyword = async (kw: string) => {
  if (!canManageImages.value) return;

  try {
    await deleteKeyword(selectedImage.value!.id, kw);
    // Update the metadata panel because it is the source currently shown to the user.
    if (metaData.value) {
      metaData.value.keywords = metaData.value.keywords.filter((k) => k !== kw);
    }
    // Refresh the global keyword list so autocomplete stays accurate.
    await loadKeywords();
  } catch (error: any) {
    keywordError.value = `Error deleting keyword: ${error.response?.data || error.message}`;
    setTimeout(() => {
      keywordError.value = "";
    }, 3000);
  }
};

/**
 * Copies a suggested keyword into the keyword input field.
 *
 * @param kw keyword selected from the autocomplete list
 */
const selectKeyword = (kw: string) => {
  newKeyword.value = kw;
};

/**
 * Deletes an image from the gallery after confirmation and updates local state.
 *
 * @param imageId identifier of the image to remove
 */
const removeImage = async (imageId: number) => {
  if (!canManageImages.value) {
    errorMessage.value = "Please sign in to manage images.";
    return;
  }

  if (!confirm("Are you sure?")) return;
  try {
    await deleteImage(imageId);
    images.value = images.value.filter((img) => img.id !== imageId);
    if (selectedImage.value?.id === imageId) closeDetail();
  } catch (error) {
    console.error(error);
  }
};

/**
 * Downloads an image file directly from the backend.
 *
 * @param image image to download
 */
const downloadImage = async (image: Image) => {
  const response = await fetch(getImagePath(image.id));
  const blob = await response.blob();
  const url = window.URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = `IMG_${image.name}.jpg`;
  link.click();
};

/**
 * Clears the current search filters and restores the full gallery.
 */
const resetSearch = () => {
  searchCriteria.value = { name: "", format: "", width: null, height: null };
  searchKeywordsInput.value = "";
  // Restore the original unfiltered gallery view.
  images.value = [...allImages.value];
};

/**
 * Loads the banana (like) count and the authenticated user's like state for the selected image.
 *
 * @param id identifier of the selected image
 */
const loadBananaStatus = async (id: number) => {
  try {
    const status: LikeStatus = await getLikeStatus(id);
    bananaCount.value = status.count;
    userHasBananaed.value = status.liked;
  } catch (error) {
    // Non-critical — silently reset to safe defaults on failure.
    bananaCount.value = 0;
    userHasBananaed.value = false;
  }
};

/**
 * Toggles the banana (like) state for the currently selected image.
 * Optimistically updates the local counter and reverts on network error.
 */
const toggleBanana = async () => {
  if (!canManageImages.value || !selectedImage.value) return;

  bananaError.value = "";

  // Optimistic update — flip the state immediately for a snappier feel.
  const wasBananaed = userHasBananaed.value;
  userHasBananaed.value = !wasBananaed;
  bananaCount.value += wasBananaed ? -1 : 1;

  try {
    if (wasBananaed) {
      await unlikeImage(selectedImage.value.id);
    } else {
      await likeImage(selectedImage.value.id);
    }
  } catch (error: any) {
    // Revert the optimistic update on failure and show an error message.
    userHasBananaed.value = wasBananaed;
    bananaCount.value += wasBananaed ? 1 : -1;
    bananaError.value =
      error.response?.status === 409
        ? "Already bananaed."
        : "Could not update. Try again.";
    setTimeout(() => {
      bananaError.value = "";
    }, 3000);
  }
};

// Zoom state ----------------------------------------------------------------
const zoomLevel = ref(1);
const zoomOffset = ref({ x: 0, y: 0 });
const isDragging = ref(false);
const dragStart = ref({ x: 0, y: 0 });
const MIN_ZOOM = 1;
const MAX_ZOOM = 5;

/**
 * Handles mouse wheel events to zoom in or out on the selected image.
 *
 * @param event wheel event triggered on the image container
 */
const onWheel = (event: WheelEvent) => {
  event.preventDefault();
  const delta = event.deltaY > 0 ? -0.2 : 0.2;
  const newZoom = Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, zoomLevel.value + delta));
  if (newZoom === MIN_ZOOM) zoomOffset.value = { x: 0, y: 0 };
  zoomLevel.value = newZoom;
};

/**
 * Starts tracking a drag gesture for panning the zoomed image.
 *
 * @param event mouse down event on the image container
 */
const onMouseDown = (event: MouseEvent) => {
  if (zoomLevel.value <= MIN_ZOOM) return;
  isDragging.value = true;
  dragStart.value = {
    x: event.clientX - zoomOffset.value.x,
    y: event.clientY - zoomOffset.value.y,
  };
};

/**
 * Updates the pan offset while the user drags the zoomed image.
 *
 * @param event mouse move event on the image container
 */
const onMouseMove = (event: MouseEvent) => {
  if (!isDragging.value) return;
  zoomOffset.value = {
    x: event.clientX - dragStart.value.x,
    y: event.clientY - dragStart.value.y,
  };
};

/** Ends the drag gesture. */
const onMouseUp = () => {
  isDragging.value = false;
};

/** Resets zoom and pan when closing the detail view or switching images. */
const resetZoom = () => {
  zoomLevel.value = 1;
  zoomOffset.value = { x: 0, y: 0 };
  isDragging.value = false;
};

// Filter state --------------------------------------------------------------

interface ImageFilter {
  id: string;
  label: string;
  css: string;
}

const FILTERS: ImageFilter[] = [
  { id: "original", label: "Original", css: "none" },
  { id: "grayscale", label: "Grayscale", css: "grayscale(100%)" },
  { id: "sepia", label: "Sepia", css: "sepia(100%)" },
  { id: "invert", label: "Invert", css: "invert(100%)" },
  { id: "warm", label: "Warm", css: "sepia(40%) saturate(150%) hue-rotate(-10deg)" },
  { id: "cool", label: "Cool", css: "saturate(120%) hue-rotate(30deg) brightness(105%)" },
  { id: "vivid", label: "Vivid", css: "saturate(200%) contrast(110%)" },
  { id: "dramatic", label: "Dramatic", css: "grayscale(30%) contrast(140%) brightness(90%)" },
];

const activeFilterId = ref<string>("original");
const filterError = ref<string>("");

const activeFilterCss = computed(() => {
  const filter = FILTERS.find((f) => f.id === activeFilterId.value);
  return filter ? filter.css : "none";
});

const applyFilter = (filterId: string) => {
  const filter = FILTERS.find((f) => f.id === filterId);
  if (!filter) {
    filterError.value = `Filter "${filterId}" does not exist.`;
    setTimeout(() => {
      filterError.value = "";
    }, 3000);
    return;
  }
  activeFilterId.value = filterId;
  filterError.value = "";
};

const resetFilter = () => {
  activeFilterId.value = "original";
  filterError.value = "";
};

const downloadWithFilter = async (image: Image) => {
  const activeFilter = FILTERS.find((f) => f.id === activeFilterId.value);
  if (!activeFilter || activeFilter.css === "none") return;

  const response = await fetch(getImagePath(image.id));
  const blob = await response.blob();
  const objectUrl = URL.createObjectURL(blob);

  const img = new window.Image();
  img.src = objectUrl;

  await new Promise<void>((resolve) => {
    img.onload = () => resolve();
  });

  const canvas = document.createElement("canvas");
  canvas.width = img.naturalWidth;
  canvas.height = img.naturalHeight;
  const ctx = canvas.getContext("2d")!;
  ctx.filter = activeFilter.css;
  ctx.drawImage(img, 0, 0);

  URL.revokeObjectURL(objectUrl);

  canvas.toBlob((outputBlob) => {
    if (!outputBlob) return;
    const link = document.createElement("a");
    link.href = URL.createObjectURL(outputBlob);
    link.download = `IMG_${image.name}_${activeFilterId.value}.jpg`;
    link.click();
  }, "image/jpeg", 0.95);
};

// Watchers ------------------------------------------------------------------
watch(
  () => selectedImage.value?.id,
  (newId) => {
    // Opening a new image refreshes both metadata and similarity suggestions.
      if (newId) {
        resetZoom();
        resetFilter();
        loadMetaData(newId);
        loadSimilarImages(newId);
        loadBananaStatus(newId);
      }
  },
);

watch([similarityCount, selectedDescriptor], () => {
  // Re-run the similarity search whenever the descriptor mode or requested count changes.
  if (selectedImage.value) loadSimilarImages(selectedImage.value.id);
});

onMounted(() => {
  loadImages();
  loadKeywords();
});
</script>

<template>
  <div class="gallery-container">
    <h2>Interactive Media Library</h2>
    <div class="search-panel" v-show="!selectedImage">
      <div class="search-inputs">
        <input
          v-model="searchCriteria.name"
          type="text"
          placeholder="Image Name"
          @keyup.enter="executeSearch"
        />

        <select v-model="searchCriteria.format">
          <option value="">All Formats</option>
          <option value="image/jpeg">JPEG / JPG</option>
          <option value="image/png">PNG</option>
        </select>

        <input
          v-model="searchCriteria.width"
          type="number"
          placeholder="Width (px)"
          @keyup.enter="executeSearch"
        />
        <input
          v-model="searchCriteria.height"
          type="number"
          placeholder="Height (px)"
          @keyup.enter="executeSearch"
        />

        <input
          v-model="searchKeywordsInput"
          type="text"
          placeholder="Keywords (comma separated)"
          @keyup.enter="executeSearch"
        />
      </div>

      <div class="search-actions">
        <button
          class="btn-search"
          @click="executeSearch"
          :disabled="isSearching"
        >
          {{ isSearching ? "Searching..." : "🔍 Filter" }}
        </button>
        <button class="btn-reset" @click="resetSearch" :disabled="isSearching">
          ✖ Clear
        </button>
      </div>
    </div>

    <div v-if="isLoading" class="status-box">
      <p>Loading collection...</p>
    </div>

    <div v-else-if="errorMessage" class="status-box error">
      <p>{{ errorMessage }}</p>
      <button @click="loadImages">Retry</button>
    </div>

    <ImageCarousel
      v-else-if="!selectedImage && images.length > 0"
      :images="images"
      :can-manage="canManageImages"
      @select="openImage"
      @delete="removeImage"
      @download="downloadImage"
    ></ImageCarousel>

    <div v-else-if="images.length === 0" class="status-box">
      <p>No images in database.</p>
    </div>

    <div v-else-if="selectedImage" class="detail-view">
      <div class="header-actions">
        <button @click="closeDetail" class="back-btn">← Back to gallery</button>
      </div>

      <div class="main-detail-content">
        <div
          class="image-focus"
          @wheel.prevent="onWheel"
          @mousedown="onMouseDown"
          @mousemove="onMouseMove"
          @mouseup="onMouseUp"
          @mouseleave="onMouseUp"
          :class="{ dragging: isDragging, zoomed: zoomLevel > 1 }"
        >
          <img
            :src="getImagePath(selectedImage.id)"
            :alt="selectedImage.name"
            :style="{
              transform: `scale(${zoomLevel}) translate(${zoomOffset.x / zoomLevel}px, ${zoomOffset.y / zoomLevel}px)`,
              transition: isDragging ? 'none' : 'transform 0.15s ease, filter 0.3s ease',
              filter: activeFilterCss,
            }"
          />
          <div class="zoom-indicator" v-if="zoomLevel > 1">
            {{ Math.round(zoomLevel * 100) }}%
          </div>
          <div class="zoom-hint" v-if="zoomLevel === 1">
            🔍 Scroll to zoom
          </div>
        </div>

        <aside class="side-panel">
          <section class="metadata-info" v-if="metaData">
            <h3>Information</h3>
            <p><strong>Name:</strong> {{ metaData.name }}</p>
            <p><strong>Resolution:</strong> {{ metaData.size }}</p>

            <div class="tags-container">
              <span
                v-for="tag in metaData.keywords"
                :key="tag"
                class="keyword-tag"
              >
                #{{ tag }}
                <button
                  v-if="canManageImages"
                  class="kw-delete-btn"
                  @mousedown.prevent="submitDeleteKeyword(tag)"
                >
                  ✕
                </button>
              </span>
            </div>

            <div v-if="canManageImages" class="add-keyword-area">
              <div class="input-wrapper">
                <input
                  v-model="newKeyword"
                  type="text"
                  placeholder="Add keyword..."
                  @keyup.enter="submitAddKeyword"
                />
              </div>
              <button class="add-btn" @click="submitAddKeyword">Add</button>
            </div>

            <p v-else class="auth-hint">Sign in to add or remove keywords.</p>

            <div
              v-if="canManageImages && filteredKeywords.length > 0"
              class="suggestion-tags"
            >
              <span class="suggestion-label">Available keywords:</span>
              <span
                v-for="kw in filteredKeywords"
                :key="kw"
                class="suggestion-tag"
                @click="selectKeyword(kw)"
              >
                {{ kw }}
              </span>
            </div>
            <p v-if="keywordSuccess" class="kw-success">{{ keywordSuccess }}</p>
            <p v-if="keywordError" class="kw-error">{{ keywordError }}</p>
          </section>

          <hr class="separator" />
          <section class="comments-section">
            <h3>Community</h3>
            <CommentForm 
              :imageId="selectedImage.id" 
              @comment-added="loadMetaData(selectedImage.id)" 
            />
          </section>

          <hr class="separator" />

          <!-- Banana section — visible to all; interactive only when authenticated -->
          <section class="banana-section">
            <button
              v-if="canManageImages"
              class="banana-btn"
              :class="{ bananaed: userHasBananaed }"
              @click="toggleBanana"
              :title="userHasBananaed ? 'Remove banana' : 'Give a banana'"
            >
              🍌 <span class="banana-count">{{ bananaCount }}</span>
            </button>
            <span v-else class="banana-count-static">🍌 {{ bananaCount }}</span>
            <p v-if="bananaError" class="banana-error">{{ bananaError }}</p>
          </section>

          <hr class="separator" />
            <h3>Similarity Search</h3>
            <div class="control-group">
              <label
                >Display: <strong>{{ similarityCount }}</strong> images</label
              >
              <input type="range" v-model="similarityCount" min="1" max="24" />
            </div>
            <div class="control-group">
              <label>Algorithm</label>
              <select v-model="selectedDescriptor">
                <option value="rgb">RGB Histogram</option>
                <option value="hsv">HSV Histogram</option>
                <option value="gradient">Gradient</option>
              </select>
            </div>
          

          <button class="download-btn" @click="downloadImage(selectedImage)">
            ⬇️ Download Original
          </button>
        </aside>
      </div>

      <!-- Filter panel — displayed below the image/sidebar row -->
      <section class="filter-section">
        <h3>Image Filters</h3>
        <p v-if="filterError" class="filter-error">{{ filterError }}</p>
        <div class="filter-grid">
          <button
            v-for="filter in FILTERS"
            :key="filter.id"
            class="filter-btn"
            :class="{ active: activeFilterId === filter.id }"
            @click="applyFilter(filter.id)"
          >
            <span
              class="filter-preview"
              :style="{ filter: filter.css === 'none' ? '' : filter.css }"
            >🖼</span>
            <span class="filter-label">{{ filter.label }}</span>
          </button>
        </div>
        <button
          v-if="activeFilterId !== 'original'"
          class="download-filter-btn"
          @click="downloadWithFilter(selectedImage)"
        >
          ⬇️ Download with {{ FILTERS.find(f => f.id === activeFilterId)?.label }} filter
        </button>
      </section>

      <section class="similar-section">
        <h3>Similar Results</h3>
        <div v-if="isSearchingSimilar" class="loading-similar">
          Finding matches...
        </div>
        <div v-else class="similar-grid">
          <div
            v-for="sim in similarImages"
            :key="sim.id"
            class="similar-card"
            @click="openImage({ id: sim.id, name: 'Similar' } as Image)"
          >
            <img :src="getImagePath(sim.id)" alt="Similar" />
            <div class="score-badge">Score: {{ sim.score.toFixed(4) }}</div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
/* (Styles are identical to your provided code) */
.gallery-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
  font-family: "Inter", sans-serif;
}
.detail-view {
  display: flex;
  flex-direction: column;
  gap: 30px;
  animation: slideUp 0.4s ease-out;
}
.main-detail-content {
  display: flex;
  gap: 30px;
  align-items: flex-start;
}

/* Image Display */
.image-focus {
  flex: 2;
  background: #1a202c;
  padding: 15px;
  border-radius: 16px;
  display: flex;
  justify-content: center;
  overflow: hidden;
  position: relative;
  cursor: zoom-in;
  user-select: none;
}

.image-focus.zoomed {
  cursor: grab;
}

.image-focus.dragging {
  cursor: grabbing;
}

.image-focus img {
  max-width: 100%;
  max-height: 70vh;
  object-fit: contain;
  border-radius: 8px;
  transform-origin: center center;
  will-change: transform;
  pointer-events: none;
}

.zoom-indicator {
  position: absolute;
  top: 12px;
  right: 12px;
  background: rgba(0, 0, 0, 0.6);
  color: white;
  font-size: 12px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 20px;
  backdrop-filter: blur(4px);
  pointer-events: none;
}

.zoom-hint {
  position: absolute;
  bottom: 12px;
  left: 50%;
  transform: translateX(-50%);
  background: rgba(0, 0, 0, 0.5);
  color: rgba(255,255,255,0.7);
  font-size: 11px;
  padding: 4px 12px;
  border-radius: 20px;
  backdrop-filter: blur(4px);
  pointer-events: none;
  transition: opacity 0.3s;
}

/* Side Panel */
.side-panel {
  flex: 1;
  background: white;
  padding: 25px;
  border-radius: 16px;
  border: 1px solid #e2e8f0;
  position: sticky;
  top: 20px;
}
.separator {
  margin: 20px 0;
  border: none;
  border-top: 1px solid #edf2f7;
}

/* --- ADDED: Specific style for comments heading --- */
.comments-section h3 {
  margin-bottom: 10px;
  font-size: 1.1rem;
}

/* Keywords UI */
.tags-container {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin: 15px 0;
}
.keyword-tag {
  background: #e0e7ff;
  color: #3730a3;
  padding: 4px 10px;
  border-radius: 12px;
  font-size: 13px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.kw-delete-btn {
  background: none;
  border: none;
  color: #3730a3;
  cursor: pointer;
  font-size: 11px;
  padding: 0;
  line-height: 1;
}
.kw-delete-btn:hover {
  color: #dc3545;
}
.kw-error {
  color: #dc3545;
  font-size: 12px;
  margin-top: 5px;
}

.auth-hint {
  color: #64748b;
  font-size: 13px;
  margin-top: 12px;
}
.add-keyword-area {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}
.input-wrapper {
  position: relative;
  flex: 1;
}
.input-wrapper input {
  width: 100%;
  padding: 8px;
  border: 1px solid #cbd5e0;
  border-radius: 6px;
}
.suggestions-list {
  position: absolute;
  bottom: 100%;
  left: 0;
  right: 0;
  background: white;
  border: 1px solid #cbd5e0;
  border-radius: 6px;
  z-index: 100;
  max-height: 120px;
  overflow-y: auto;
  box-shadow: 0 -4px 6px -1px rgba(0, 0, 0, 0.1);
}
.suggestions-list li {
  padding: 8px;
  cursor: pointer;
}
.suggestions-list li:hover {
  background: #f0f4ff;
}
.add-btn {
  background: #6366f1;
  color: white;
  border: none;
  padding: 8px 15px;
  border-radius: 6px;
  cursor: pointer;
}
.suggestion-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}
.suggestion-tag {
  background: #f0f4ff;
  color: #6366f1;
  border: 1px solid #c7d2fe;
  padding: 3px 10px;
  border-radius: 12px;
  font-size: 12px;
  cursor: pointer;
  transition: background 0.2s;
}
.suggestion-tag:hover {
  background: #e0e7ff;
}
.suggestion-label {
  font-size: 11px;
  color: #94a3b8;
  width: 100%;
  margin-bottom: 2px;
}

/* Similar Grid */
.similar-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 20px;
  margin-top: 20px;
}
.similar-card {
  cursor: pointer;
  border-radius: 8px;
  overflow: hidden;
  position: relative;
  transition: transform 0.2s;
}
.similar-card img {
  width: 100%;
  height: 120px;
  object-fit: cover;
}
.score-badge {
  position: absolute;
  bottom: 0;
  width: 100%;
  background: rgba(0, 0, 0, 0.7);
  color: white;
  font-size: 10px;
  text-align: center;
  padding: 3px;
}

/* Utils */
.back-btn {
  padding: 10px 18px;
  background: #f1f5f9;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: bold;
}
.control-group {
  margin-bottom: 15px;
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.download-btn {
  width: 100%;
  margin-top: 15px;
  padding: 14px;
  background: #10b981;
  color: white;
  border: none;
  border-radius: 10px;
  font-weight: bold;
  cursor: pointer;
}
.status-box {
  text-align: center;
  padding: 60px;
  background: #f8fafc;
  border-radius: 12px;
}
.kw-success {
  color: #10b981;
  font-size: 12px;
  margin-top: 5px;
}
.search-panel {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 25px;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05);
}

.search-inputs {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 15px;
  margin-bottom: 15px;
}

.search-inputs input,
.search-inputs select {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #cbd5e0;
  border-radius: 8px;
  font-size: 14px;
  background-color: #f8fafc;
  transition: border-color 0.2s;
}

.search-inputs input:focus,
.search-inputs select:focus {
  outline: none;
  border-color: #6366f1;
  background-color: white;
}

.search-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}

.btn-search {
  background: #6366f1;
  color: white;
  border: none;
  padding: 10px 20px;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 600;
  transition: background 0.2s;
}

.btn-search:hover:not(:disabled) {
  background: #4f46e5;
}
.btn-search:disabled {
  background: #9ca3af;
  cursor: not-allowed;
}

.btn-reset {
  background: #f1f5f9;
  color: #475569;
  border: 1px solid #e2e8f0;
  padding: 10px 20px;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 600;
  transition: all 0.2s;
}

.btn-reset:hover:not(:disabled) {
  background: #e2e8f0;
  color: #1e293b;
}

@media (max-width: 1024px) {
  .main-detail-content {
    flex-direction: column;
  }
}

@media (max-width: 768px) {
  /* Put the search actions in a column on mobile */
  .search-actions {
    flex-direction: column;
    width: 100%;
  }
  
  .btn-search, .btn-reset {
    width: 100%;
    margin-bottom: 10px;
  }

  /* Reduce the size of the detailed image so it doesn't take up the whole screen */
  .image-focus img {
    max-height: 50vh; 
  }

  /* Stack the sidebar below the image */
  .main-detail-content {
    flex-direction: column;
  }

  .side-panel {
    position: static; /* Deactivate the "sticky" effect on mobile */
    width: 100%;
    padding: 15px;
  }
}
/* Filters */
.filter-section {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  padding: 20px 25px;
}

.filter-section h3 {
  margin: 0 0 15px 0;
  font-size: 15px;
  color: #1e293b;
}

.filter-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.filter-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 10px 14px;
  border: 2px solid #e2e8f0;
  border-radius: 10px;
  background: #f8fafc;
  cursor: pointer;
  transition: all 0.2s;
  min-width: 72px;
}

.filter-btn:hover {
  border-color: #6366f1;
  background: #f0f4ff;
}

.filter-btn.active {
  border-color: #6366f1;
  background: #e0e7ff;
}

.filter-preview {
  font-size: 22px;
  line-height: 1;
}

.filter-label {
  font-size: 11px;
  font-weight: 600;
  color: #475569;
  white-space: nowrap;
}

.filter-btn.active .filter-label {
  color: #4f46e5;
}

.filter-error {
  color: #dc3545;
  font-size: 13px;
  margin-bottom: 10px;
}

.download-filter-btn {
  margin-top: 15px;
  width: 100%;
  padding: 12px;
  background: #6366f1;
  color: white;
  border: none;
  border-radius: 10px;
  font-weight: 600;
  font-size: 14px;
  cursor: pointer;
  transition: background 0.2s;
}

.download-filter-btn:hover {
  background: #4f46e5;
}

/* Banana section */
.banana-section {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.banana-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  border: 2px solid #e2e8f0;
  border-radius: 20px;
  background: #f8fafc;
  cursor: pointer;
  font-size: 15px;
  font-weight: 600;
  color: #475569;
  transition: all 0.2s;
}
.banana-btn:hover {
  border-color: #f59e0b;
  background: #fffbeb;
  color: #d97706;
}
.banana-btn.bananaed {
  border-color: #f59e0b;
  background: #fffbeb;
  color: #d97706;
}
.banana-count {
  font-size: 14px;
}
.banana-count-static {
  font-size: 14px;
  color: #94a3b8;
}
.banana-error {
  color: #dc3545;
  font-size: 12px;
  margin: 0;
}
</style>