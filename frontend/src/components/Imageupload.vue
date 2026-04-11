<script setup lang="ts">
import axios from "axios";
import { ref } from "vue";
import { useRouter } from "vue-router";
import { uploadImage } from "../http-api";
import { useMonkeyParty } from "./useMonkeyParty";
import MonkeyFigure from "./MonkeyFigure.vue";

const router = useRouter();
const { spawnCelebration } = useMonkeyParty();

const file = ref<File | null>(null);
const status = ref<"idle" | "loading" | "success" | "error">("idle");
const isDragging = ref(false);

const handleFileChange = (event: Event) => {
  const target = event.target as HTMLInputElement;
  if (target.files?.[0]) {
    file.value = target.files[0];
    status.value = "idle";
  }
};

const handleDrop = (event: DragEvent) => {
  isDragging.value = false;
  const dropped = event.dataTransfer?.files[0];
  if (dropped) {
    file.value = dropped;
    status.value = "idle";
  }
};

const formatSize = (bytes: number) => {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1048576) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / 1048576).toFixed(1)} MB`;
};

const submitFile = async () => {
  if (!file.value) return;
  status.value = "loading";
  try {
    await uploadImage(file.value);
    status.value = "success";
    file.value = null;
    const input = document.querySelector(
      'input[type="file"]',
    ) as HTMLInputElement;
    if (input) input.value = "";
    spawnCelebration(14);
  } catch (error: unknown) {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      await router.push("/login?redirect=/upload");
    } else {
      status.value = "error";
    }
  }
};

const clearFile = () => {
  file.value = null;
  status.value = "idle";
};
</script>

<template>
  <div class="upload-page">
    <div class="upload-header">
      <p class="upload-label">Upload</p>
      <h2>Add to the Collection</h2>
      <p class="upload-sub">JPEG or PNG accepted</p>
    </div>

    <div class="upload-body">
      <!-- Drop zone -->
      <div
        class="drop-zone"
        :class="{ dragging: isDragging, 'has-file': !!file }"
        @dragover.prevent="isDragging = true"
        @dragleave.prevent="isDragging = false"
        @drop.prevent="handleDrop"
        @click="!file && ($refs.fileInput as HTMLInputElement).click()"
      >
        <input
          ref="fileInput"
          type="file"
          accept="image/jpeg,image/png"
          @change="handleFileChange"
          class="hidden-input"
        />

        <div v-if="!file" class="drop-idle">
          <div class="drop-figure" :class="{ animated: isDragging }">
            <MonkeyFigure
              :pose="isDragging ? 'jump' : 'sit'"
              :size="80"
              color="var(--ink)"
              :opacity="isDragging ? 0.7 : 0.18"
            />
          </div>
          <p class="drop-label">
            {{ isDragging ? "Release to add" : "Drag image here" }}
          </p>
          <p class="drop-hint">or click to browse files</p>
        </div>

        <div v-else class="file-row" @click.stop>
          <div class="file-thumb-wrap">
            <MonkeyFigure pose="wave" :size="36" color="var(--amber)" />
          </div>
          <div class="file-meta">
            <span class="file-name">{{ file.name }}</span>
            <span class="file-size">{{ formatSize(file.size) }}</span>
          </div>
          <button class="btn-clear" @click="clearFile">Remove</button>
        </div>
      </div>

      <!-- Status -->
      <transition name="fade">
        <div v-if="status === 'success'" class="status-ok">
          Image uploaded to the collection.
          <button class="status-link" @click="router.push('/gallery')">
            View Gallery
          </button>
        </div>
        <div v-else-if="status === 'error'" class="status-err">
          Upload failed. Check the file format.
        </div>
      </transition>

      <!-- Upload button -->
      <button
        class="btn-upload"
        @click="submitFile"
        :disabled="!file || status === 'loading'"
      >
        <span v-if="status === 'loading'" class="spinner"></span>
        <span>{{
          status === "loading" ? "Uploading…" : "Upload to Collection"
        }}</span>
      </button>
    </div>
  </div>
</template>

<style scoped>
.upload-page {
  animation: emerge 0.3s ease;
  max-width: 520px;
}

/* Header */
.upload-label {
  font-size: 0.7rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-3);
  margin-bottom: 8px;
}

h2 {
  font-size: 2rem;
  font-weight: 700;
  letter-spacing: -0.03em;
  color: var(--ink);
  margin-bottom: 6px;
}

.upload-sub {
  font-size: 0.86rem;
  color: var(--ink-3);
}

.upload-header {
  margin-bottom: 28px;
}

/* Body */
.upload-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

/* Drop zone */
.drop-zone {
  background: var(--white);
  border: 1.5px dashed var(--rule-2);
  border-radius: var(--r-xl);
  padding: 52px 32px;
  cursor: pointer;
  transition:
    border-color 0.22s,
    background 0.22s;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 220px;
  position: relative;
}

.drop-zone:hover {
  border-color: var(--rule-3);
  background: var(--paper);
}

.drop-zone.dragging {
  border-style: solid;
  border-color: var(--amber);
  background: var(--amber-3);
  box-shadow: var(--amber-glow);
}

.drop-zone.has-file {
  border-style: solid;
  border-color: var(--rule-2);
  padding: 22px 28px;
  min-height: unset;
  cursor: default;
}

.hidden-input {
  position: absolute;
  inset: 0;
  opacity: 0;
  width: 100%;
  height: 100%;
  pointer-events: none; /* click is triggered programmatically only */
}
.drop-zone.has-file .hidden-input {
  display: none;
}

/* Idle */
.drop-idle {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  pointer-events: none;
}

.drop-figure {
  transition: transform 0.3s;
}
.drop-figure.animated {
  transform: scale(1.1);
}

.drop-label {
  font-size: 0.92rem;
  font-weight: 600;
  color: var(--ink);
}
.drop-hint {
  font-size: 0.8rem;
  color: var(--ink-3);
}

/* File row */
.file-row {
  display: flex;
  align-items: center;
  gap: 14px;
  width: 100%;
}

.file-thumb-wrap {
  flex-shrink: 0;
  display: flex;
  align-items: center;
}

.file-meta {
  display: flex;
  flex-direction: column;
  gap: 3px;
  flex: 1;
  overflow: hidden;
}

.file-name {
  font-size: 0.88rem;
  font-weight: 600;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.file-size {
  font-family: "Courier New", monospace;
  font-size: 0.74rem;
  color: var(--ink-3);
}

.btn-clear {
  background: none;
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
  color: var(--ink-3);
  font-size: 0.78rem;
  font-weight: 600;
  padding: 4px 10px;
  cursor: pointer;
  transition:
    color 0.18s,
    border-color 0.18s;
  font-family: inherit;
  flex-shrink: 0;
}
.btn-clear:hover {
  color: var(--danger);
  border-color: var(--danger);
}

/* Status */
.status-ok {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 14px;
  background: var(--ok-2);
  border: 1px solid rgba(45, 106, 63, 0.2);
  border-radius: var(--r-sm);
  font-size: 0.86rem;
  color: var(--ok);
}

.status-err {
  padding: 11px 14px;
  background: var(--danger-2);
  border: 1px solid rgba(168, 50, 40, 0.2);
  border-radius: var(--r-sm);
  font-size: 0.86rem;
  color: var(--danger);
}

.status-link {
  margin-left: auto;
  background: none;
  border: none;
  color: var(--ok);
  font-size: 0.86rem;
  font-weight: 700;
  cursor: pointer;
  font-family: inherit;
  transition: opacity 0.18s;
  padding: 0;
}
.status-link:hover {
  opacity: 0.7;
}

/* Upload button */
.btn-upload {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  padding: 14px;
  background: var(--ink);
  color: var(--paper);
  border: none;
  border-radius: var(--r-sm);
  font-size: 0.9rem;
  font-weight: 700;
  letter-spacing: 0.03em;
  text-transform: uppercase;
  cursor: pointer;
  transition:
    opacity 0.18s,
    transform 0.15s;
}
.btn-upload:hover:not(:disabled) {
  opacity: 0.82;
  transform: translateY(-1px);
}
.btn-upload:disabled {
  opacity: 0.3;
  cursor: not-allowed;
  transform: none;
}

.spinner {
  width: 14px;
  height: 14px;
  border: 2px solid rgba(240, 235, 224, 0.3);
  border-top-color: var(--paper);
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
  flex-shrink: 0;
}

.fade-enter-active,
.fade-leave-active {
  transition:
    opacity 0.25s,
    transform 0.25s;
}
.fade-enter-from {
  opacity: 0;
  transform: translateY(6px);
}
.fade-leave-to {
  opacity: 0;
}
</style>
