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
  searchImageIds,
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

// ── Search ──────────────────────────────────────────────────────────────────
/** Full unfiltered list — never mutated after the initial load. */
const allImages = ref<GalleryImage[]>([]);

/** Search form fields. */
const searchName = ref("");
const searchFormat = ref("");
const searchWidth = ref<number | null>(null);
const searchHeight = ref<number | null>(null);
const searchKeywords = ref<string[]>([]); // active keyword chips
const keywordInput = ref(""); // text currently being typed

const isSearching = ref(false);
const isFiltered = ref(false);

/** True when at least one filter has a value. */
const hasActiveFilters = computed(
  () =>
    !!searchName.value ||
    !!searchFormat.value ||
    searchWidth.value !== null ||
    searchHeight.value !== null ||
    searchKeywords.value.length > 0,
);

/**
 * Adds the current keywordInput value as a chip, then clears the input.
 */
const addKeywordChip = () => {
  const kw = keywordInput.value.trim().toLowerCase();
  if (kw && !searchKeywords.value.includes(kw)) {
    searchKeywords.value.push(kw);
  }
  keywordInput.value = "";
};

/**
 * Removes a keyword chip by value.
 *
 * @param kw keyword to remove
 */
const removeKeywordChip = (kw: string) => {
  searchKeywords.value = searchKeywords.value.filter((k) => k !== kw);
};

/**
 * Executes the attribute search and filters the visible image list.
 */
const executeSearch = async () => {
  // Flush any partially typed keyword into chips first.
  if (keywordInput.value.trim()) addKeywordChip();

  if (!hasActiveFilters.value) {
    images.value = [...allImages.value];
    isFiltered.value = false;
    return;
  }

  isSearching.value = true;
  try {
    const params: Record<string, any> = {};
    if (searchName.value) params.name = searchName.value;
    if (searchFormat.value) params.format = searchFormat.value;
    if (searchWidth.value !== null) params.width = searchWidth.value;
    if (searchHeight.value !== null) params.height = searchHeight.value;
    if (searchKeywords.value.length > 0)
      params.keywords = searchKeywords.value.join(",");

    const matchingIds = await searchImageIds(params);
    images.value = allImages.value.filter((img) =>
      matchingIds.includes(img.id),
    );
    isFiltered.value = true;
  } catch (err) {
    console.error("Search error:", err);
  } finally {
    isSearching.value = false;
  }
};

/**
 * Clears all search filters and restores the full collection.
 */
const clearSearch = () => {
  searchName.value = "";
  searchFormat.value = "";
  searchWidth.value = null;
  searchHeight.value = null;
  searchKeywords.value = [];
  keywordInput.value = "";
  images.value = [...allImages.value];
  isFiltered.value = false;
};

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
  const fetched = await getAllImages();
  allImages.value = fetched;
  images.value = fetched;
});
</script>

<template>
  <div class="gallery-root">
    <!-- ── Search panel — only visible in gallery view ── -->
    <div v-if="!selectedImage" class="search-panel">
      <div class="search-top">
        <div class="search-heading">
          <p class="search-eyebrow">Filter Collection</p>
          <h2>Search Images</h2>
        </div>
        <div class="search-meta" v-if="isFiltered">
          <span class="results-count">
            {{ images.length }} result{{ images.length !== 1 ? "s" : "" }} of
            {{ allImages.length }}
          </span>
          <button class="btn-clear-all" @click="clearSearch">Clear all</button>
        </div>
      </div>

      <!-- Inputs grid -->
      <div class="search-fields">
        <div class="field-group">
          <label class="field-label">Name</label>
          <input
            v-model="searchName"
            type="text"
            class="search-input"
            placeholder="Partial match…"
            @keyup.enter="executeSearch"
          />
        </div>

        <div class="field-group">
          <label class="field-label">Format</label>
          <select v-model="searchFormat" class="search-input search-select">
            <option value="">Any</option>
            <option value="image/jpeg">JPEG</option>
            <option value="image/png">PNG</option>
          </select>
        </div>

        <div class="field-group">
          <label class="field-label">Width (px)</label>
          <input
            v-model.number="searchWidth"
            type="number"
            class="search-input"
            placeholder="Exact"
            min="1"
            @keyup.enter="executeSearch"
          />
        </div>

        <div class="field-group">
          <label class="field-label">Height (px)</label>
          <input
            v-model.number="searchHeight"
            type="number"
            class="search-input"
            placeholder="Exact"
            min="1"
            @keyup.enter="executeSearch"
          />
        </div>

        <div class="field-group field-group--wide">
          <label class="field-label">Keywords</label>
          <div class="keyword-input-wrap">
            <div class="keyword-chips">
              <span v-for="kw in searchKeywords" :key="kw" class="kw-chip">
                {{ kw }}
                <button
                  class="kw-chip-del"
                  @click="removeKeywordChip(kw)"
                  :title="`Remove '${kw}'`"
                >
                  &#215;
                </button>
              </span>
              <input
                v-model="keywordInput"
                type="text"
                class="keyword-inline-input"
                placeholder="Type keyword, press Enter…"
                @keyup.enter.prevent="addKeywordChip"
                @keyup.comma.prevent="addKeywordChip"
              />
            </div>
          </div>
        </div>
      </div>

      <!-- Actions row -->
      <div class="search-actions">
        <button
          class="btn-search"
          @click="executeSearch"
          :disabled="isSearching"
        >
          <span v-if="isSearching" class="search-spinner"></span>
          <span>{{ isSearching ? "Searching…" : "Search" }}</span>
        </button>
        <button v-if="hasActiveFilters" class="btn-reset" @click="clearSearch">
          Reset
        </button>
      </div>

      <!-- Active filter chips summary -->
      <div v-if="isFiltered" class="active-filters">
        <span class="af-label">Active filters:</span>
        <span v-if="searchName" class="af-chip"
          >name: {{ searchName }}
          <button
            @click="
              searchName = '';
              executeSearch();
            "
          >
            &#215;
          </button></span
        >
        <span v-if="searchFormat" class="af-chip"
          >{{ searchFormat === "image/jpeg" ? "JPEG" : "PNG" }}
          <button
            @click="
              searchFormat = '';
              executeSearch();
            "
          >
            &#215;
          </button></span
        >
        <span v-if="searchWidth" class="af-chip"
          >w: {{ searchWidth }}px
          <button
            @click="
              searchWidth = null;
              executeSearch();
            "
          >
            &#215;
          </button></span
        >
        <span v-if="searchHeight" class="af-chip"
          >h: {{ searchHeight }}px
          <button
            @click="
              searchHeight = null;
              executeSearch();
            "
          >
            &#215;
          </button></span
        >
        <span v-for="kw in searchKeywords" :key="kw" class="af-chip">
          #{{ kw }}
          <button
            @click="
              removeKeywordChip(kw);
              executeSearch();
            "
          >
            &#215;
          </button>
        </span>
      </div>

      <div class="search-rule"></div>
    </div>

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

/* ── Search panel ── */
.search-panel {
  margin-bottom: 28px;
  animation: emerge 0.3s ease;
}

.search-top {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.search-eyebrow {
  font-size: 0.68rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-4);
  margin-bottom: 5px;
}

.search-heading h2 {
  font-size: 1.4rem;
  font-weight: 700;
  letter-spacing: -0.025em;
  color: var(--ink);
  margin: 0;
}

.search-meta {
  display: flex;
  align-items: center;
  gap: 12px;
}

.results-count {
  font-family: "Courier New", monospace;
  font-size: 0.8rem;
  color: var(--amber);
  background: var(--amber-3);
  border: 1px solid var(--amber-2);
  padding: 3px 10px;
  border-radius: var(--r-pill);
}

.btn-clear-all {
  font-size: 0.76rem;
  font-weight: 700;
  color: var(--ink-3);
  background: none;
  border: 1px solid var(--rule-2);
  border-radius: var(--r-pill);
  padding: 3px 10px;
  cursor: pointer;
  font-family: inherit;
  transition:
    color 0.18s,
    border-color 0.18s;
  letter-spacing: 0.02em;
}
.btn-clear-all:hover {
  color: var(--danger);
  border-color: var(--danger);
}

/* Fields grid */
.search-fields {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  margin-bottom: 14px;
}

.field-group--wide {
  grid-column: 1 / -1;
}

.field-label {
  display: block;
  font-size: 0.68rem;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: var(--ink-4);
  margin-bottom: 6px;
}

.search-input {
  width: 100%;
  padding: 9px 12px;
  background: var(--white);
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
  color: var(--ink);
  font-size: 0.86rem;
  font-family: inherit;
  outline: none;
  transition:
    border-color 0.18s,
    box-shadow 0.18s;
}
.search-input::placeholder {
  color: var(--ink-4);
}
.search-input:focus {
  border-color: var(--ink);
  box-shadow: 0 0 0 3px var(--amber-3);
}

.search-select {
  cursor: pointer;
  appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='10' height='10' viewBox='0 0 10 10'%3E%3Cpath fill='%238A837A' d='M5 7L1 3h8z'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 10px center;
  padding-right: 28px;
}
.search-select option {
  background: var(--white);
}

/* Keyword chip input */
.keyword-input-wrap {
  width: 100%;
  background: var(--white);
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
  padding: 6px 10px;
  transition:
    border-color 0.18s,
    box-shadow 0.18s;
  cursor: text;
}
.keyword-input-wrap:focus-within {
  border-color: var(--ink);
  box-shadow: 0 0 0 3px var(--amber-3);
}

.keyword-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  align-items: center;
}

.kw-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  background: var(--ink);
  color: var(--paper);
  padding: 3px 8px 3px 10px;
  border-radius: var(--r-pill);
  font-size: 0.74rem;
  font-weight: 600;
}

.kw-chip-del {
  background: none;
  border: none;
  color: var(--paper);
  opacity: 0.6;
  cursor: pointer;
  font-size: 0.72rem;
  padding: 0;
  line-height: 1;
  font-family: inherit;
  transition: opacity 0.15s;
}
.kw-chip-del:hover {
  opacity: 1;
}

.keyword-inline-input {
  flex: 1;
  min-width: 160px;
  border: none;
  outline: none;
  background: transparent;
  color: var(--ink);
  font-size: 0.86rem;
  font-family: inherit;
  padding: 2px 0;
}
.keyword-inline-input::placeholder {
  color: var(--ink-4);
}

/* Actions */
.search-actions {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 12px;
}

.btn-search {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 9px 24px;
  background: var(--ink);
  color: var(--paper);
  border: none;
  border-radius: var(--r-sm);
  font-size: 0.82rem;
  font-weight: 700;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  font-family: inherit;
  cursor: pointer;
  transition:
    opacity 0.18s,
    transform 0.15s;
}
.btn-search:hover:not(:disabled) {
  opacity: 0.82;
  transform: translateY(-1px);
}
.btn-search:disabled {
  opacity: 0.4;
  cursor: not-allowed;
  transform: none;
}

.search-spinner {
  width: 12px;
  height: 12px;
  border: 2px solid rgba(240, 235, 224, 0.3);
  border-top-color: var(--paper);
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
  flex-shrink: 0;
}

.btn-reset {
  padding: 9px 16px;
  background: none;
  color: var(--ink-3);
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
  font-size: 0.82rem;
  font-weight: 600;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.18s;
}
.btn-reset:hover {
  color: var(--ink);
  border-color: var(--rule-3);
}

/* Active filters row */
.active-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
}

.af-label {
  font-size: 0.68rem;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--ink-4);
}

.af-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  background: var(--amber-2);
  border: 1px solid var(--amber);
  color: var(--ink);
  padding: 2px 8px;
  border-radius: var(--r-pill);
  font-size: 0.74rem;
  font-weight: 600;
}

.af-chip button {
  background: none;
  border: none;
  cursor: pointer;
  color: var(--ink-2);
  font-size: 0.72rem;
  padding: 0;
  line-height: 1;
  font-family: inherit;
  transition: color 0.15s;
}
.af-chip button:hover {
  color: var(--danger);
}

.search-rule {
  height: 1px;
  background: var(--rule);
  margin-top: 4px;
}

@media (max-width: 900px) {
  .search-fields {
    grid-template-columns: 1fr 1fr;
  }
  .field-group--wide {
    grid-column: 1 / -1;
  }
}

@media (max-width: 560px) {
  .search-fields {
    grid-template-columns: 1fr;
  }
}
</style>
