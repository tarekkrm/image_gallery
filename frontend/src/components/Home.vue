<script setup lang="ts">
import { ref, computed, onMounted } from "vue";
import { useRouter } from "vue-router";
import axios from "axios";
import { getImagePath } from "../http-api.ts";

const router = useRouter();

const images = ref<any[]>([]);
const selectedId = ref<number>(0);
const isLoading = ref(true);
const hasError = ref(false);

const selectedImage = computed(() =>
  images.value.find((img) => img.id === selectedId.value) ?? null
);

/**
 * Marks an image as selected in the home page viewer.
 *
 * @param id identifier of the image to display
 */
const selectImage = (id: number) => {
  selectedId.value = id;
};

/**
 * Loads the image list displayed on the home page hero viewer.
 */
const loadHomeImages = async () => {
  try {
    const response = await axios.get("/images");
    if (response.status === 200) {
      images.value = response.data;
      if (images.value.length > 0) {
        selectedId.value = images.value[0].id;
      }
    }
  } catch (error) {
    console.error(error);
    hasError.value = true;
  } finally {
    isLoading.value = false;
  }
};

onMounted(loadHomeImages);
</script>

<template>
  <div class="home-page">

    <div v-if="isLoading" class="state-box">
      <p>Loading images…</p>
    </div>

    <div v-else-if="hasError" class="state-box error">
      <p>Could not load images from server.</p>
    </div>

    <div v-else-if="images.length === 0" class="state-box">
      <p>No images available yet.</p>
      <button @click="router.push('/upload')" class="btn-primary">Upload your first image</button>
    </div>

    <template v-else>
      <div class="layout">

        <!-- Sidebar: image list -->
        <aside class="sidebar">
          <h2 class="sidebar-title">Images <span class="count-badge">{{ images.length }}</span></h2>

          <!-- Mobile: dropdown fallback -->
          <select
            v-model.number="selectedId"
            class="mobile-select"
            aria-label="Select image"
          >
            <option v-for="img in images" :key="img.id" :value="img.id">
              {{ img.name }}
            </option>
          </select>

          <!-- Desktop: scrollable list -->
          <ul class="image-list" role="listbox" aria-label="Image list">
            <li
              v-for="img in images"
              :key="img.id"
              class="image-item"
              :class="{ active: img.id === selectedId }"
              role="option"
              :aria-selected="img.id === selectedId"
              @click="selectImage(img.id)"
            >
              <div class="thumb-preview">
                <img :src="getImagePath(img.id)" :alt="img.name" loading="lazy" />
              </div>
              <span class="item-name">{{ img.name }}</span>
            </li>
          </ul>
        </aside>

        <!-- Main: image viewer -->
        <main class="viewer">
          <div class="viewer-inner" v-if="selectedImage">
            <div class="image-frame">
              <img
                :src="getImagePath(selectedId)"
                :alt="selectedImage.name"
                class="main-image"
              />
            </div>
            <div class="viewer-footer">
              <span class="image-name">{{ selectedImage.name }}</span>
              <div class="footer-actions">
                <button class="btn-secondary" @click="router.push('/gallery')">
                  Open in gallery →
                </button>
                <a :href="getImagePath(selectedId)" :download="`${selectedImage.name}`" class="btn-primary">
                  ⬇ Download
                </a>
              </div>
            </div>
          </div>
        </main>

      </div>
    </template>
  </div>
</template>

<style scoped>
/* ── Page shell ── */
.home-page {
  width: 100%;
  height: 100%;
}

.state-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  min-height: 40vh;
  color: var(--text-color);
  opacity: 0.6;
  font-size: 1rem;
}

.state-box.error {
  color: #ef4444;
  opacity: 1;
}

/* ── Two-column layout ── */
.layout {
  display: grid;
  /* sidebar fixed width, viewer takes the rest */
  grid-template-columns: 260px 1fr;
  grid-template-rows: 1fr;
  gap: 24px;
  /* Fill the available viewport height (navbar ~61px, footer ~65px, padding ~32px) */
  height: calc(100vh - 158px);
  min-height: 400px;
}

/* ── Sidebar ── */
.sidebar {
  display: flex;
  flex-direction: column;
  gap: 12px;
  overflow: hidden;
}

.sidebar-title {
  font-size: 1rem;
  font-weight: 700;
  color: var(--text-color);
  margin: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.count-badge {
  background: rgba(100, 108, 255, 0.15);
  color: #646cff;
  font-size: 0.75rem;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 20px;
}

/* Scrollable list fills remaining sidebar height */
.image-list {
  list-style: none;
  margin: 0;
  padding: 0;
  overflow-y: auto;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  /* Custom thin scrollbar */
  scrollbar-width: thin;
  scrollbar-color: rgba(100, 108, 255, 0.3) transparent;
}

.image-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 8px;
  cursor: pointer;
  border: 1px solid transparent;
  transition: background 0.15s ease, border-color 0.15s ease;
  flex-shrink: 0;
}

.image-item:hover {
  background: rgba(100, 108, 255, 0.08);
}

.image-item.active {
  background: rgba(100, 108, 255, 0.15);
  border-color: rgba(100, 108, 255, 0.4);
}

.thumb-preview {
  width: 40px;
  height: 40px;
  border-radius: 6px;
  overflow: hidden;
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.05);
}

.thumb-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.item-name {
  font-size: 0.85rem;
  color: var(--text-color);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.image-item.active .item-name {
  color: #646cff;
  font-weight: 600;
}

/* Mobile dropdown (hidden on desktop) */
.mobile-select {
  display: none;
}

/* ── Viewer ── */
.viewer {
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.viewer-inner {
  display: flex;
  flex-direction: column;
  height: 100%;
  gap: 12px;
}

.image-frame {
  flex: 1;
  min-height: 0; /* critical: lets flex child shrink below content size */
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 12px;
  overflow: hidden;
}

.main-image {
  /* Fill the frame without overflowing */
  max-width: 100%;
  max-height: 100%;
  width: auto;
  height: auto;
  object-fit: contain;
  border-radius: 8px;
  display: block;
}

.viewer-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-shrink: 0;
}

.image-name {
  font-size: 0.95rem;
  font-weight: 600;
  color: var(--text-color);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.footer-actions {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
}

/* ── Buttons ── */
.btn-primary {
  display: inline-block;
  padding: 8px 16px;
  background: #646cff;
  color: #fff;
  border: none;
  border-radius: 8px;
  font-size: 0.85rem;
  font-weight: 600;
  cursor: pointer;
  text-decoration: none;
  transition: background 0.2s ease;
  white-space: nowrap;
}

.btn-primary:hover {
  background: #535bf2;
}

.btn-secondary {
  padding: 8px 16px;
  background: transparent;
  color: var(--text-color);
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-radius: 8px;
  font-size: 0.85rem;
  cursor: pointer;
  transition: background 0.2s ease;
  white-space: nowrap;
}

.btn-secondary:hover {
  background: rgba(255, 255, 255, 0.06);
}

/* ── Responsive: tablet ── */
@media (max-width: 900px) {
  .layout {
    grid-template-columns: 200px 1fr;
    gap: 16px;
    height: calc(100vh - 158px);
  }

  .thumb-preview {
    width: 32px;
    height: 32px;
  }
}

/* ── Responsive: mobile ── */
@media (max-width: 600px) {
  .layout {
    /* Stack vertically on mobile */
    grid-template-columns: 1fr;
    grid-template-rows: auto 1fr;
    height: auto;
    min-height: unset;
  }

  /* On mobile, sidebar becomes a compact header strip */
  .sidebar {
    overflow: visible;
  }

  /* Show dropdown, hide the list */
  .mobile-select {
    display: block;
    width: 100%;
    padding: 10px 12px;
    border: 1px solid rgba(255, 255, 255, 0.15);
    border-radius: 8px;
    background: rgba(255, 255, 255, 0.05);
    color: var(--text-color);
    font-size: 0.9rem;
    cursor: pointer;
    appearance: auto;
  }

  .image-list {
    display: none;
  }

  /* Viewer fills the screen nicely below the dropdown */
  .viewer {
    min-height: 55vw;
  }

  .image-frame {
    min-height: 55vw;
  }

  .viewer-footer {
    flex-direction: column;
    align-items: flex-start;
  }

  .footer-actions {
    width: 100%;
  }

  .btn-primary,
  .btn-secondary {
    flex: 1;
    text-align: center;
  }
}
</style>
