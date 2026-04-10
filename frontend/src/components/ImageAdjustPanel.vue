<script setup lang="ts">
import type { ImageFilter } from './useImageProcessing';

defineProps<{
  brightness: number;
  contrast: number;
  activeFilterId: string;
  filters: ImageFilter[];
}>();

const emit = defineEmits(['update:brightness', 'update:contrast', 'update:activeFilterId', 'reset', 'download']);
</script>

<template>
  <section class="adjust-panel">
    <div class="manual-sliders">
      <div class="field">
        <label>Brightness: {{ brightness }}%</label>
        <input type="range" min="-100" max="100" :value="brightness" 
               @input="emit('update:brightness', Number(($event.target as HTMLInputElement).value))" />
      </div>
      <div class="field">
        <label>Contrast: {{ contrast }}%</label>
        <input type="range" min="-100" max="100" :value="contrast" 
               @input="emit('update:contrast', Number(($event.target as HTMLInputElement).value))" />
      </div>
      <button class="reset-btn" @click="emit('reset')">Reset All</button>
    </div>

    <div class="preset-grid">
      <button v-for="f in filters" :key="f.id" 
              :class="{ active: activeFilterId === f.id }"
              @click="emit('update:activeFilterId', f.id)">
        {{ f.label }}
      </button>
    </div>

    <button class="download-btn" @click="emit('download')">💾 Download with Filters</button>
  </section>
</template>

<style scoped>
.adjust-panel { background: #f8fafc; padding: 20px; border-radius: 12px; border: 1px solid #e2e8f0; margin-top: 20px; }
.manual-sliders { display: flex; gap: 20px; margin-bottom: 20px; align-items: flex-end; }
.field { flex: 1; display: flex; flex-direction: column; gap: 5px; }
.preset-grid { display: flex; gap: 8px; overflow-x: auto; padding-bottom: 10px; }
.preset-grid button { padding: 8px 16px; border-radius: 8px; border: 1px solid #cbd5e0; cursor: pointer; white-space: nowrap; }
.active { background: #6366f1; color: white; border-color: #4f46e5 !important; }
.download-btn { width: 100%; padding: 12px; background: #6366f1; color: white; border: none; border-radius: 8px; font-weight: bold; cursor: pointer; }
</style>