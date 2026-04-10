<script setup lang="ts">
import type { ImageFilter } from './useImageProcessing.ts';

const props = defineProps<{
  brightness: number;
  contrast: number;
  activeFilterId: string;
  filters: ImageFilter[];
}>();

const emit = defineEmits(['update:brightness', 'update:contrast', 'update:activeFilterId', 'reset', 'download']);
</script>

<template>
  <section class="adjustment-panel">
    <div class="manual-controls">
      <div class="control-group">
        <label>Brightness: <strong>{{ brightness }}%</strong></label>
        <input type="range" min="-100" max="100" 
               :value="brightness" @input="emit('update:brightness', +($event.target as HTMLInputElement).value)" />
      </div>
      <div class="control-group">
        <label>Contrast: <strong>{{ contrast }}%</strong></label>
        <input type="range" min="-100" max="100" 
               :value="contrast" @input="emit('update:contrast', +($event.target as HTMLInputElement).value)" />
      </div>
      <button class="btn-reset" @click="emit('reset')">Reset all</button>
    </div>

    <div class="filter-grid">
      <button v-for="f in filters" :key="f.id" 
              class="filter-card" :class="{ active: activeFilterId === f.id }"
              @click="emit('update:activeFilterId', f.id)">
        <span class="preview" :style="{ filter: f.css }">🖼</span>
        <span class="label">{{ f.label }}</span>
      </button>
    </div>

    <button class="btn-download" @click="emit('download')">💾 Download Processed Image</button>
  </section>
</template>

<style scoped>
.adjustment-panel { background: #f8fafc; padding: 20px; border-radius: 16px; border: 1px solid #e2e8f0; margin-top: 20px; }
.manual-controls { display: grid; grid-template-columns: 1fr 1fr auto; gap: 20px; align-items: end; margin-bottom: 20px; }
.control-group { display: flex; flex-direction: column; gap: 8px; }
.filter-grid { display: flex; gap: 10px; overflow-x: auto; padding-bottom: 10px; }
.filter-card { padding: 10px; border: 2px solid #e2e8f0; border-radius: 12px; cursor: pointer; min-width: 80px; display: flex; flex-direction: column; align-items: center; }
.filter-card.active { border-color: #6366f1; background: #e0e7ff; }
.btn-download { width: 100%; padding: 12px; background: #6366f1; color: white; border: none; border-radius: 12px; font-weight: bold; cursor: pointer; margin-top: 15px; }
</style>