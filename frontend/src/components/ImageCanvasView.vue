<script setup lang="ts">
import { ref } from "vue";

const props = defineProps<{ imagePath: string; filterCss: string }>();

const zoomLevel = ref(1);
const zoomOffset = ref({ x: 0, y: 0 });
const isDragging = ref(false);
const dragStart = ref({ x: 0, y: 0 });

const onWheel = (e: WheelEvent) => {
  e.preventDefault();
  zoomLevel.value = Math.min(
    5,
    Math.max(1, zoomLevel.value + (e.deltaY > 0 ? -0.2 : 0.2)),
  );
  if (zoomLevel.value === 1) zoomOffset.value = { x: 0, y: 0 };
};

const onMouseDown = (e: MouseEvent) => {
  if (zoomLevel.value <= 1) return;
  isDragging.value = true;
  dragStart.value = {
    x: e.clientX - zoomOffset.value.x,
    y: e.clientY - zoomOffset.value.y,
  };
};

const onMouseMove = (e: MouseEvent) => {
  if (!isDragging.value) return;
  zoomOffset.value = {
    x: e.clientX - dragStart.value.x,
    y: e.clientY - dragStart.value.y,
  };
};
</script>

<template>
  <div
    class="canvas-frame"
    :class="{ zoomed: zoomLevel > 1, dragging: isDragging }"
    @wheel.prevent="onWheel"
    @mousedown="onMouseDown"
    @mousemove="onMouseMove"
    @mouseup="isDragging = false"
    @mouseleave="isDragging = false"
  >
    <img
      :src="imagePath"
      :style="{
        transform: `scale(${zoomLevel}) translate(${zoomOffset.x / zoomLevel}px, ${zoomOffset.y / zoomLevel}px)`,
        filter: filterCss,
      }"
    />

    <div class="zoom-tag" v-if="zoomLevel > 1">
      {{ Math.round(zoomLevel * 100) }}%
    </div>

    <div class="zoom-hint" v-if="zoomLevel === 1">Scroll to zoom</div>
  </div>
</template>

<style scoped>
.canvas-frame {
  flex: 2;
  background: var(--white);
  border: 1px solid var(--rule);
  border-radius: var(--r-xl);
  padding: 16px;
  overflow: hidden;
  position: relative;
  display: flex;
  justify-content: center;
  align-items: center;
  cursor: zoom-in;
  user-select: none;
  min-height: 380px;
}

.canvas-frame img {
  max-width: 100%;
  max-height: 70vh;
  object-fit: contain;
  border-radius: var(--r-sm);
  transition: filter 0.3s ease;
  pointer-events: none;
  will-change: transform;
  display: block;
}

.canvas-frame.zoomed {
  cursor: grab;
}
.canvas-frame.dragging {
  cursor: grabbing;
}

.zoom-tag {
  position: absolute;
  top: 12px;
  right: 12px;
  background: var(--paper);
  border: 1px solid var(--rule-2);
  border-radius: var(--r-xs);
  padding: 3px 9px;
  font-family: "Courier New", monospace;
  font-size: 0.7rem;
  color: var(--amber);
  pointer-events: none;
}

.zoom-hint {
  position: absolute;
  bottom: 12px;
  left: 50%;
  transform: translateX(-50%);
  background: var(--paper);
  border: 1px solid var(--rule);
  border-radius: var(--r-pill);
  padding: 3px 12px;
  font-size: 0.7rem;
  color: var(--ink-4);
  pointer-events: none;
  white-space: nowrap;
  letter-spacing: 0.02em;
}
</style>
