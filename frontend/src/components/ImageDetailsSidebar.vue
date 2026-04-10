<script setup lang="ts">
/**
 * PROPS DEFINITION
 * These values must be passed by the parent (Gallery.vue).
 * If they are missing in the UI, check the v-bind in the parent.
 */
defineProps<{
  image: any;
  metaData: any;          // Expected: { name: string, size: string, keywords: string[] }
  canManage: boolean;     // User authentication status
  bananaCount: number;    // Total likes
  userHasBananaed: boolean; // Current user's like status
  bananaError: string;    // Error message for likes
}>();

/**
 * EVENTS
 * Every event used in the @click must be declared here.
 */
const emit = defineEmits([
  'toggle-banana', 
  'add-keyword', 
  'delete-keyword', 
  'refresh-meta',
  'download-original' // Added this to fix the "not working" button
]);
</script>

<template>
  <aside class="side-panel">
    <section class="metadata-info" v-if="metaData">
      <h3>Information</h3>
      <p><strong>Name:</strong> {{ metaData.name || 'Unknown' }}</p>
      <p><strong>Resolution:</strong> {{ metaData.size || 'N/A' }}</p>

      <div class="tags-container" v-if="metaData.keywords && metaData.keywords.length">
        <span v-for="tag in metaData.keywords" :key="tag" class="keyword-tag">
          #{{ tag }}
          <button 
            v-if="canManage" 
            class="kw-delete-btn" 
            @click="emit('delete-keyword', tag)"
            title="Remove keyword"
          >✕</button>
        </span>
      </div>
      <p v-else class="no-tags">No keywords associated.</p>
    </section>

    <section v-else class="metadata-loading">
      <p>Loading metadata...</p>
    </section>

    <hr class="separator" />

    <section class="banana-section">
      <div class="banana-controls">
        <button
          v-if="canManage"
          class="banana-btn"
          :class="{ bananaed: userHasBananaed }"
          @click="emit('toggle-banana')"
          title="Give a banana!"
        >
          🍌 <span class="banana-count">{{ bananaCount }}</span>
        </button>
        <span v-else class="banana-count-static">🍌 {{ bananaCount }}</span>
      </div>
      <p v-if="bananaError" class="banana-error">{{ bananaError }}</p>
    </section>

    <hr class="separator" />

    <div class="actions-section">
      <button class="download-btn-simple" @click="emit('download-original')">
        ⬇️ Download Original
      </button>
    </div>
  </aside>
</template>

<style scoped>
/* Sidebar Layout */
.side-panel { 
  flex: 1; 
  background: white; 
  padding: 25px; 
  border-radius: 16px; 
  border: 1px solid #e2e8f0; 
  min-width: 300px;
}

/* Keywords UI */
.tags-container { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 15px; }
.keyword-tag { 
  background: #e0e7ff; 
  color: #3730a3; 
  padding: 5px 12px; 
  border-radius: 15px; 
  font-size: 13px; 
  font-weight: 600; 
  display: flex; 
  align-items: center; 
  gap: 8px; 
}

.kw-delete-btn { 
  background: none; 
  border: none; 
  color: #ef4444; 
  cursor: pointer; 
  font-weight: bold;
}

/* Banana / Like Button */
.banana-btn { 
  display: flex; 
  align-items: center; 
  gap: 10px; 
  padding: 10px 20px; 
  border: 2px solid #e2e8f0; 
  border-radius: 25px; 
  background: #f8fafc; 
  cursor: pointer; 
  font-weight: bold; 
  transition: 0.2s;
}

.banana-btn.bananaed { 
  background: #fffbeb; 
  border-color: #f59e0b; 
  color: #d97706; 
}

/* General Utils */
.separator { margin: 25px 0; border: none; border-top: 1px solid #edf2f7; }
.download-btn-simple { 
  width: 100%; 
  padding: 12px; 
  border-radius: 10px; 
  cursor: pointer; 
  background: #10b981; 
  color: white; 
  border: none; 
  font-weight: bold; 
}
.no-tags, .metadata-loading { color: #94a3b8; font-size: 14px; font-style: italic; }
.banana-error { color: #ef4444; font-size: 12px; margin-top: 8px; }
</style>