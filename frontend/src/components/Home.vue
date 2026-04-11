<script setup lang="ts">
import { ref, computed, onMounted } from "vue";
import { useRouter } from "vue-router";
import axios from "axios";
import { getImagePath } from "../http-api.ts";
import MonkeyFigure from "./MonkeyFigure.vue";

const router = useRouter();
const images = ref<any[]>([]);
const selectedId = ref<number>(0);
const isLoading = ref(true);
const hasError = ref(false);

const selectedImage = computed(
  () => images.value.find((img) => img.id === selectedId.value) ?? null,
);

const selectImage = (id: number) => {
  selectedId.value = id;
};

const loadHomeImages = async () => {
  try {
    const response = await axios.get("/images");
    if (response.status === 200) {
      images.value = response.data;
      if (images.value.length > 0) selectedId.value = images.value[0].id;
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
    <div v-if="isLoading" class="state">
      <div class="state-icon">
        <MonkeyFigure pose="sit" :size="56" color="var(--ink-4)" />
      </div>
      <p>Loading collection…</p>
    </div>

    <div v-else-if="hasError" class="state">
      <MonkeyFigure
        pose="hang"
        :size="48"
        color="var(--danger)"
        :opacity="0.5"
      />
      <p>Could not reach the server.</p>
    </div>

    <div v-else-if="images.length === 0" class="state">
      <MonkeyFigure pose="wave" :size="64" color="var(--ink)" />
      <h2>The collection is empty.</h2>
      <p>Upload the first image.</p>
      <button class="btn-primary" @click="router.push('/upload')">
        Upload Image
      </button>
    </div>

    <template v-else>
      <!-- Hero header -->
      <div class="hero">
        <div class="hero-left">
          <p class="hero-label">Image Laboratory</p>
          <h1>MonkeyClat<br /><span>Collection</span></h1>
          <p class="hero-count">{{ images.length }} works indexed</p>
        </div>
        <div class="hero-mark" aria-hidden="true">
          <MonkeyFigure
            pose="sit"
            :size="96"
            color="var(--ink)"
            :opacity="0.08"
          />
        </div>
      </div>

      <div class="divider-rule"></div>

      <div class="layout">
        <!-- Sidebar -->
        <aside class="sidebar">
          <div class="sidebar-top">
            <span class="sidebar-label">Index</span>
            <span class="count-tag">{{ images.length }}</span>
          </div>

          <select v-model.number="selectedId" class="mobile-select">
            <option v-for="img in images" :key="img.id" :value="img.id">
              {{ img.name }}
            </option>
          </select>

          <ul class="image-list" role="listbox">
            <li
              v-for="img in images"
              :key="img.id"
              class="image-item"
              :class="{ active: img.id === selectedId }"
              role="option"
              :aria-selected="img.id === selectedId"
              @click="selectImage(img.id)"
            >
              <span class="item-index"
                >#{{ String(img.id).padStart(3, "0") }}</span
              >
              <div class="item-thumb">
                <img
                  :src="getImagePath(img.id)"
                  :alt="img.name"
                  loading="lazy"
                />
              </div>
              <span class="item-name">{{ img.name }}</span>
            </li>
          </ul>
        </aside>

        <!-- Viewer -->
        <main class="viewer">
          <div v-if="selectedImage" class="viewer-inner">
            <div class="image-frame">
              <img
                :src="getImagePath(selectedId)"
                :alt="selectedImage.name"
                class="main-image"
              />
              <div class="frame-tag">
                <span>#{{ String(selectedId).padStart(3, "0") }}</span>
              </div>
            </div>

            <div class="viewer-bar">
              <div class="bar-left">
                <span class="bar-name">{{ selectedImage.name }}</span>
                <div
                  v-if="selectedImage.keywords?.length > 0"
                  class="bar-keywords"
                >
                  <span
                    v-for="kw in selectedImage.keywords.slice(0, 4)"
                    :key="kw"
                    class="kw"
                    >{{ kw }}</span
                  >
                </div>
              </div>
              <div class="bar-actions">
                <button class="btn-ghost" @click="router.push('/gallery')">
                  Open in Gallery
                </button>
                <a
                  :href="getImagePath(selectedId)"
                  :download="selectedImage.name"
                  class="btn-primary"
                >
                  Download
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
.home-page {
  width: 100%;
  animation: emerge 0.3s ease;
}

/* State */
.state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  min-height: 55vh;
  text-align: center;
}
.state-icon {
  animation: monkey-float 4s ease-in-out infinite;
}
.state h2 {
  font-size: 1.4rem;
}
.state p {
  color: var(--ink-3);
  font-size: 0.9rem;
}

/* Hero */
.hero {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 28px;
  gap: 20px;
}

.hero-label {
  font-size: 0.72rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-3);
  margin-bottom: 10px;
}

.hero h1 {
  font-size: clamp(2rem, 5vw, 3.2rem);
  font-weight: 700;
  color: var(--ink);
  line-height: 1.05;
  letter-spacing: -0.03em;
}

.hero h1 span {
  color: var(--amber);
}

.hero-count {
  margin-top: 10px;
  font-size: 0.82rem;
  color: var(--ink-3);
}

.hero-mark {
  flex-shrink: 0;
  margin-top: -8px;
}

.divider-rule {
  height: 1px;
  background: var(--rule);
  margin-bottom: 28px;
}

/* Layout */
.layout {
  display: grid;
  grid-template-columns: 240px 1fr;
  gap: 24px;
  height: calc(100vh - 320px);
  min-height: 360px;
}

/* Sidebar */
.sidebar {
  display: flex;
  flex-direction: column;
  gap: 10px;
  border: 1px solid var(--rule);
  border-radius: var(--r-lg);
  padding: 14px;
  background: var(--white);
  overflow: hidden;
}

.sidebar-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--rule);
}

.sidebar-label {
  font-size: 0.68rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-3);
}

.count-tag {
  font-size: 0.68rem;
  font-weight: 600;
  color: var(--amber);
  background: var(--amber-3);
  border: 1px solid var(--amber-2);
  padding: 1px 8px;
  border-radius: var(--r-pill);
  font-family: "Courier New", monospace;
}

.image-list {
  list-style: none;
  overflow-y: auto;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 1px;
  scrollbar-width: thin;
}

.image-item {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 7px 8px;
  border-radius: var(--r-sm);
  cursor: pointer;
  transition: background 0.15s;
  flex-shrink: 0;
}

.image-item:hover {
  background: var(--paper);
}
.image-item.active {
  background: var(--amber-3);
}

.item-index {
  font-family: "Courier New", monospace;
  font-size: 0.66rem;
  color: var(--ink-4);
  flex-shrink: 0;
  width: 28px;
}

.image-item.active .item-index {
  color: var(--amber);
}

.item-thumb {
  width: 34px;
  height: 34px;
  border-radius: var(--r-xs);
  overflow: hidden;
  flex-shrink: 0;
  border: 1px solid var(--rule);
}

.item-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.item-name {
  font-size: 0.78rem;
  color: var(--ink-2);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
}

.image-item.active .item-name {
  color: var(--ink);
  font-weight: 600;
}

.mobile-select {
  display: none;
}

/* Viewer */
.viewer {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.viewer-inner {
  display: flex;
  flex-direction: column;
  height: 100%;
  gap: 10px;
}

.image-frame {
  flex: 1;
  min-height: 0;
  position: relative;
  background: var(--white);
  border: 1px solid var(--rule);
  border-radius: var(--r-lg);
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
}

.main-image {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  display: block;
}

.frame-tag {
  position: absolute;
  top: 12px;
  left: 12px;
  background: var(--paper);
  border: 1px solid var(--rule-2);
  border-radius: var(--r-xs);
  padding: 2px 8px;
  font-family: "Courier New", monospace;
  font-size: 0.68rem;
  color: var(--ink-3);
}

.viewer-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  background: var(--white);
  border: 1px solid var(--rule);
  border-radius: var(--r-lg);
  padding: 12px 16px;
  flex-shrink: 0;
}

.bar-left {
  display: flex;
  flex-direction: column;
  gap: 5px;
  overflow: hidden;
}

.bar-name {
  font-size: 0.92rem;
  font-weight: 700;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.bar-keywords {
  display: flex;
  gap: 4px;
  flex-wrap: wrap;
}

.kw {
  font-size: 0.68rem;
  font-weight: 600;
  color: var(--ink-3);
  background: var(--paper-2);
  border: 1px solid var(--rule);
  padding: 1px 7px;
  border-radius: var(--r-pill);
  text-transform: lowercase;
}

.bar-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

/* Buttons */
.btn-primary {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 18px;
  background: var(--ink);
  color: var(--paper);
  border: none;
  border-radius: var(--r-sm);
  font-size: 0.82rem;
  font-weight: 600;
  letter-spacing: 0.01em;
  cursor: pointer;
  text-decoration: none;
  transition:
    opacity 0.18s,
    transform 0.15s;
}
.btn-primary:hover {
  opacity: 0.82;
  transform: translateY(-1px);
  color: var(--paper);
}

.btn-ghost {
  padding: 8px 14px;
  background: transparent;
  color: var(--ink-2);
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
  font-size: 0.82rem;
  font-weight: 500;
  cursor: pointer;
  transition:
    color 0.18s,
    border-color 0.18s;
}
.btn-ghost:hover {
  color: var(--ink);
  border-color: var(--rule-3);
}

/* Responsive */
@media (max-width: 900px) {
  .layout {
    grid-template-columns: 190px 1fr;
  }
}

@media (max-width: 600px) {
  .layout {
    grid-template-columns: 1fr;
    grid-template-rows: auto 1fr;
    height: auto;
  }
  .sidebar {
    overflow: visible;
  }
  .mobile-select {
    display: block;
    width: 100%;
    padding: 9px 12px;
    background: var(--white);
    border: 1px solid var(--rule-2);
    border-radius: var(--r-sm);
    color: var(--ink);
    font-size: 0.88rem;
    cursor: pointer;
  }
  .image-list {
    display: none;
  }
  .viewer {
    min-height: 55vw;
  }
  .viewer-bar {
    flex-direction: column;
    align-items: flex-start;
  }
  .bar-actions {
    width: 100%;
  }
  .btn-primary,
  .btn-ghost {
    flex: 1;
    text-align: center;
    justify-content: center;
  }
}
</style>
