<script setup lang="ts">
import { ref } from 'vue';
import CommentForm from './CommentForm.vue';

const props = defineProps<{
  image: any;
  metaData: any; // Expected from Backend: { name: string, size: string, keywords: string[] }
  canManage: boolean;
  bananaCount: number;
  userHasBananaed: boolean;
  bananaError: string;
}>();

const emit = defineEmits(['toggle-banana', 'delete-keyword', 'add-keyword', 'download-original', 'refresh-meta']);
const newKeyword = ref("");

const submitTag = () => {
  if (newKeyword.value.trim()) {
    emit('add-keyword', newKeyword.value.trim());
    newKeyword.value = "";
  }
};
</script>

<template>
  <aside class="sidebar-card">
    <header>
      <h2>{{ image?.name || 'Untitled' }}</h2>
      <span class="img-id">#ID: {{ image?.id }}</span>
    </header>

    <hr class="sep" />

    <section v-if="metaData" class="meta-section">
      <h3>Metadata</h3>
      <div class="meta-item">
        <strong>Resolution:</strong> 
        <span>{{ metaData.size && metaData.size !== '0x0' ? metaData.size : 'Fetching...' }}</span>
      </div>
      <div class="meta-item">
        <strong>Format:</strong> <span>{{ metaData.type || 'N/A' }}</span>
      </div>

      <div class="tags-box">
        <span v-for="kw in metaData.keywords" :key="kw" class="keyword">
          #{{ kw }}
          <button v-if="canManage" @click="emit('delete-keyword', kw)">✕</button>
        </span>
      </div>

      <div v-if="canManage" class="add-tag">
        <input v-model="newKeyword" placeholder="Add tag..." @keyup.enter="submitTag" />
        <button @click="submitTag">Add</button>
      </div>
    </section>

    <hr class="sep" />

    <section class="banana-box">
      <button :class="{ active: userHasBananaed }" @click="emit('toggle-banana')" class="btn-banana">
        🍌 <span>{{ bananaCount }}</span>
      </button>
      <p v-if="bananaError" class="error">{{ bananaError }}</p>
    </section>

    <hr class="sep" />

    <section class="comments">
      <h3>Comments</h3>
      <CommentForm v-if="canManage" :imageId="image.id" @comment-added="emit('refresh-meta')" />
      <p v-else class="hint">Log in to comment.</p>
    </section>

    <button class="btn-dl-raw" @click="emit('download-original')">
      ⬇️ Original File
    </button>
  </aside>
</template>

<style scoped>
.sidebar-card { flex: 1; background: white; padding: 20px; border-radius: 12px; border: 1px solid #e2e8f0; min-width: 300px; }
h2 { margin: 0; font-size: 1.3rem; color: #1e293b; }
.img-id { font-size: 11px; color: #94a3b8; }
.meta-item { margin: 8px 0; font-size: 14px; display: flex; justify-content: space-between; }
.keyword { background: #e0e7ff; color: #3730a3; padding: 4px 10px; border-radius: 12px; font-size: 12px; margin: 3px; display: inline-flex; align-items: center; gap: 5px; }
.add-tag { margin-top: 10px; display: flex; gap: 5px; }
.add-tag input { flex: 1; padding: 6px; border-radius: 6px; border: 1px solid #cbd5e0; font-size: 13px; }
.btn-banana { font-size: 18px; padding: 10px 20px; border-radius: 30px; border: 1px solid #fbbf24; cursor: pointer; }
.btn-banana.active { background: #fffbeb; border-color: #f59e0b; }
.sep { margin: 15px 0; border: none; border-top: 1px solid #f1f5f9; }
.btn-dl-raw { width: 100%; padding: 12px; background: #10b981; color: white; border: none; border-radius: 8px; font-weight: bold; cursor: pointer; margin-top: 10px; }
</style>