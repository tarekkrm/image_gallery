<script setup lang="ts">
import { ref } from 'vue';

const props = defineProps<{
  imagePath: string;
  filterCss: string;
}>();

const zoomLevel = ref(1);
const zoomOffset = ref({ x: 0, y: 0 });
const isDragging = ref(false);
const dragStart = ref({ x: 0, y: 0 });

const onWheel = (event: WheelEvent) => {
  event.preventDefault();
  const delta = event.deltaY > 0 ? -0.2 : 0.2;
  zoomLevel.value = Math.min(5, Math.max(1, zoomLevel.value + delta));
  if (zoomLevel.value === 1) zoomOffset.value = { x: 0, y: 0 };
};

const onMouseDown = (event: MouseEvent) => {
  if (zoomLevel.value <= 1) return;
  isDragging.value = true;
  dragStart.value = { x: event.clientX - zoomOffset.value.x, y: event.clientY - zoomOffset.value.y };
};

const onMouseMove = (event: MouseEvent) => {
  if (!isDragging.value) return;
  zoomOffset.value = { x: event.clientX - dragStart.value.x, y: event.clientY - dragStart.value.y };
};
</script>

<template>
  <div class="image-focus" 
       @wheel.prevent="onWheel" 
       @mousedown="onMouseDown" 
       @mousemove="onMouseMove" 
       @mouseup="isDragging = false" 
       @mouseleave="isDragging = false"
       :class="{ zoomed: zoomLevel > 1 }">
    <img 
      :src="imagePath" 
      :style="{ 
        transform: `scale(${zoomLevel}) translate(${zoomOffset.x / zoomLevel}px, ${zoomOffset.y / zoomLevel}px)`,
        filter: filterCss 
      }" 
    />
    <div class="zoom-indicator" v-if="zoomLevel > 1">{{ Math.round(zoomLevel * 100) }}%</div>
  </div>
</template>

<style scoped>
.image-focus {
  flex: 2; background: #1a202c; padding: 15px; border-radius: 16px;
  overflow: hidden; position: relative; display: flex; justify-content: center;
}
.image-focus img {
  max-width: 100%; max-height: 70vh; object-fit: contain;
  transition: transform 0.1s ease, filter 0.3s ease;
}
.zoomed { cursor: grab; }
.zoom-indicator { position: absolute; top: 10px; right: 10px; background: rgba(0,0,0,0.5); color: white; padding: 4px 10px; border-radius: 20px; }
</style>