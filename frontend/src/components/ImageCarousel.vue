<script setup lang="ts">
import { ref, watch } from "vue";
import { getImagePath, type Image } from "../http-api";

const props = defineProps<{
  images: Image[];
  canManage: boolean;
}>();

const emit = defineEmits<{
  (e: "select", image: Image): void;
  (e: "delete", id: number): void;
  (e: "download", image: Image): void;
}>();

const currentIndex = ref(0);

watch(
  () => props.images.length,
  (n) => {
    if (currentIndex.value >= n && n > 0) currentIndex.value = n - 1;
  },
);

const next = () => {
  currentIndex.value = (currentIndex.value + 1) % props.images.length;
};
const prev = () => {
  currentIndex.value =
    (currentIndex.value - 1 + props.images.length) % props.images.length;
};
const goTo = (i: number) => {
  currentIndex.value = i;
};
</script>

<template>
  <div class="carousel-wrap" v-if="images.length > 0">
    <!-- Meta bar -->
    <div class="carousel-meta">
      <div class="meta-left">
        <span class="meta-label">Gallery</span>
        <h2>Image Collection</h2>
      </div>
      <div class="meta-right">
        <span class="meta-index">
          {{ String(currentIndex + 1).padStart(2, "0") }}
          <span class="meta-sep">/</span>
          {{ String(images.length).padStart(2, "0") }}
        </span>
        <p class="meta-hint">Click to open full view</p>
      </div>
    </div>

    <div class="carousel-rule"></div>

    <!-- Viewport -->
    <div class="carousel-viewport">
      <div
        class="carousel-track"
        :style="{ transform: `translateX(-${currentIndex * 100}%)` }"
      >
        <div
          v-for="image in images"
          :key="image.id"
          class="carousel-slide"
          @click="emit('select', image)"
        >
          <img :src="getImagePath(image.id)" :alt="image.name" loading="lazy" />

          <div class="slide-overlay">
            <div class="overlay-inner">
              <div class="overlay-name-block">
                <span class="overlay-index"
                  >#{{ String(image.id).padStart(3, "0") }}</span
                >
                <span class="overlay-name">{{ image.name }}</span>
              </div>
              <div class="overlay-actions">
                <button
                  v-if="canManage"
                  class="action-btn action-del"
                  @click.stop="emit('delete', image.id)"
                >
                  Delete
                </button>
                <button
                  class="action-btn action-save"
                  @click.stop="emit('download', image)"
                >
                  Save
                </button>
                <button class="action-btn action-open">Open</button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Nav arrows -->
      <button class="nav-btn nav-prev" @click.stop="prev" aria-label="Previous">
        &#8592;
      </button>
      <button class="nav-btn nav-next" @click.stop="next" aria-label="Next">
        &#8594;
      </button>
    </div>

    <!-- Dot strip -->
    <div class="dot-strip" v-if="images.length <= 30">
      <button
        v-for="(_, i) in images"
        :key="i"
        class="dot"
        :class="{ active: i === currentIndex }"
        @click="goTo(i)"
        :aria-label="`Go to ${i + 1}`"
      ></button>
    </div>
  </div>
</template>

<style scoped>
.carousel-wrap {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 16px;
  animation: emerge 0.3s ease;
}

/* Meta bar */
.carousel-meta {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
}

.meta-label {
  font-size: 0.7rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-3);
  display: block;
  margin-bottom: 4px;
}

h2 {
  font-size: 1.4rem;
  font-weight: 700;
  letter-spacing: -0.025em;
  color: var(--ink);
}

.meta-right {
  text-align: right;
}

.meta-index {
  font-family: "Courier New", monospace;
  font-size: 1.1rem;
  font-weight: 400;
  color: var(--ink);
  display: block;
  letter-spacing: 0.02em;
}

.meta-sep {
  color: var(--ink-4);
  margin: 0 4px;
}

.meta-hint {
  font-size: 0.74rem;
  color: var(--ink-4);
  margin-top: 3px;
}

.carousel-rule {
  height: 1px;
  background: var(--rule);
}

/* Viewport */
.carousel-viewport {
  position: relative;
  border-radius: var(--r-xl);
  overflow: hidden;
  background: var(--white);
  border: 1px solid var(--rule);
  aspect-ratio: 16 / 9;
}

.carousel-track {
  display: flex;
  height: 100%;
  transition: transform 0.46s cubic-bezier(0.4, 0, 0.2, 1);
  will-change: transform;
}

/* Slide */
.carousel-slide {
  min-width: 100%;
  height: 100%;
  position: relative;
  cursor: pointer;
  overflow: hidden;
}

.carousel-slide img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.5s ease;
}

.carousel-slide:hover img {
  transform: scale(1.02);
}

/* Overlay */
.slide-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(
    to top,
    rgba(26, 23, 20, 0.82) 0%,
    rgba(26, 23, 20, 0.25) 45%,
    transparent 70%
  );
  opacity: 0;
  transition: opacity 0.28s;
  display: flex;
  align-items: flex-end;
}

.carousel-slide:hover .slide-overlay {
  opacity: 1;
}

.overlay-inner {
  padding: 22px;
  width: 100%;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
}

.overlay-name-block {
  display: flex;
  flex-direction: column;
  gap: 3px;
  overflow: hidden;
}

.overlay-index {
  font-family: "Courier New", monospace;
  font-size: 0.7rem;
  color: rgba(240, 235, 224, 0.55);
}

.overlay-name {
  font-size: 1rem;
  font-weight: 700;
  color: var(--paper);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.overlay-actions {
  display: flex;
  gap: 6px;
  flex-shrink: 0;
}

.action-btn {
  padding: 6px 13px;
  border-radius: var(--r-sm);
  font-size: 0.78rem;
  font-weight: 700;
  font-family: inherit;
  cursor: pointer;
  transition: opacity 0.18s;
  border: none;
  letter-spacing: 0.02em;
  text-transform: uppercase;
}

.action-open {
  background: var(--paper);
  color: var(--ink);
}
.action-save {
  background: rgba(240, 235, 224, 0.2);
  color: var(--paper);
  border: 1px solid rgba(240, 235, 224, 0.3);
}
.action-del {
  background: var(--danger-2);
  color: var(--danger);
  border: 1px solid rgba(168, 50, 40, 0.3);
}

.action-btn:hover {
  opacity: 0.8;
}

/* Nav arrows */
.nav-btn {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 40px;
  height: 40px;
  background: var(--paper);
  border: 1px solid var(--rule-2);
  border-radius: 50%;
  color: var(--ink);
  font-size: 1rem;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 10;
  transition:
    background 0.18s,
    transform 0.15s;
}
.nav-btn:hover {
  background: var(--amber);
  transform: translateY(-50%) scale(1.08);
}

.nav-prev {
  left: 12px;
}
.nav-next {
  right: 12px;
}

/* Dots */
.dot-strip {
  display: flex;
  justify-content: center;
  gap: 5px;
  flex-wrap: wrap;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--rule-2);
  border: none;
  cursor: pointer;
  transition:
    background 0.22s,
    width 0.22s,
    border-radius 0.22s;
  padding: 0;
}

.dot:hover {
  background: var(--ink-3);
}

.dot.active {
  background: var(--ink);
  width: 20px;
  border-radius: var(--r-pill);
}
</style>
