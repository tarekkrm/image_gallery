<script setup lang="ts">
import type { ImageFilter } from "./useImageProcessing";

defineProps<{
  brightness: number;
  contrast: number;
  activeFilterId: string;
  filters: ImageFilter[];
}>();

const emit = defineEmits([
  "update:brightness",
  "update:contrast",
  "update:activeFilterId",
  "reset",
  "download",
]);
</script>

<template>
  <section class="adjust-panel">
    <div class="panel-head">
      <p class="panel-label">Adjustments</p>
      <button class="btn-reset" @click="emit('reset')">Reset</button>
    </div>

    <div class="panel-rule"></div>

    <!-- Sliders -->
    <div class="sliders">
      <div class="slider-field">
        <div class="slider-row">
          <span class="slider-name">Brightness</span>
          <span class="slider-val"
            >{{ brightness > 0 ? "+" : "" }}{{ brightness }}</span
          >
        </div>
        <input
          type="range"
          min="-100"
          max="100"
          :value="brightness"
          @input="
            emit(
              'update:brightness',
              Number(($event.target as HTMLInputElement).value),
            )
          "
        />
      </div>
      <div class="slider-field">
        <div class="slider-row">
          <span class="slider-name">Contrast</span>
          <span class="slider-val"
            >{{ contrast > 0 ? "+" : "" }}{{ contrast }}</span
          >
        </div>
        <input
          type="range"
          min="-100"
          max="100"
          :value="contrast"
          @input="
            emit(
              'update:contrast',
              Number(($event.target as HTMLInputElement).value),
            )
          "
        />
      </div>
    </div>

    <!-- Preset filters -->
    <div class="presets">
      <button
        v-for="f in filters"
        :key="f.id"
        class="preset"
        :class="{ active: activeFilterId === f.id }"
        @click="emit('update:activeFilterId', f.id)"
      >
        {{ f.label }}
      </button>
    </div>

    <button class="btn-download" @click="emit('download')">
      Download with Adjustments
    </button>
  </section>
</template>

<style scoped>
.adjust-panel {
  background: var(--white);
  border: 1px solid var(--rule);
  border-radius: var(--r-xl);
  padding: 18px 22px;
  margin-top: 16px;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-label {
  font-size: 0.64rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-4);
}

.btn-reset {
  background: none;
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
  color: var(--ink-3);
  font-size: 0.76rem;
  font-weight: 600;
  padding: 4px 10px;
  cursor: pointer;
  font-family: inherit;
  transition:
    color 0.18s,
    border-color 0.18s;
}
.btn-reset:hover {
  color: var(--ink);
  border-color: var(--rule-3);
}

.panel-rule {
  height: 1px;
  background: var(--rule);
  margin-bottom: 14px;
}

/* Sliders */
.sliders {
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.slider-field {
  flex: 1;
  min-width: 150px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.slider-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.slider-name {
  font-size: 0.8rem;
  font-weight: 500;
  color: var(--ink-2);
}

.slider-val {
  font-family: "Courier New", monospace;
  font-size: 0.78rem;
  color: var(--amber);
}

input[type="range"] {
  width: 100%;
  accent-color: var(--amber);
  cursor: pointer;
}

/* Presets */
.presets {
  display: flex;
  gap: 5px;
  overflow-x: auto;
  padding-bottom: 2px;
  scrollbar-width: none;
  margin-bottom: 14px;
}
.presets::-webkit-scrollbar {
  display: none;
}

.preset {
  padding: 6px 13px;
  background: var(--paper);
  border: 1px solid var(--rule-2);
  border-radius: var(--r-pill);
  color: var(--ink-2);
  font-size: 0.78rem;
  font-weight: 600;
  font-family: inherit;
  cursor: pointer;
  white-space: nowrap;
  flex-shrink: 0;
  transition: all 0.18s;
  letter-spacing: 0.01em;
}
.preset:hover {
  border-color: var(--rule-3);
  color: var(--ink);
}
.preset.active {
  background: var(--ink);
  color: var(--paper);
  border-color: var(--ink);
}

/* Download */
.btn-download {
  width: 100%;
  padding: 11px;
  background: var(--amber);
  color: var(--ink);
  border: none;
  border-radius: var(--r-sm);
  font-size: 0.82rem;
  font-weight: 700;
  letter-spacing: 0.03em;
  text-transform: uppercase;
  font-family: inherit;
  cursor: pointer;
  transition:
    opacity 0.18s,
    transform 0.15s;
}
.btn-download:hover {
  opacity: 0.85;
  transform: translateY(-1px);
}
</style>
