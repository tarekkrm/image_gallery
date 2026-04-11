<script setup lang="ts">
import { ref } from 'vue';
import CommentForm from './CommentForm.vue';
import { useMonkeyParty } from './useMonkeyParty';
import MonkeyFigure from './MonkeyFigure.vue';

const props = defineProps<{
  image: any;
  metaData: any;
  canManage: boolean;
  bananaCount: number;
  userHasBananaed: boolean;
  bananaError: string;
}>();

const emit = defineEmits(['toggle-banana', 'delete-keyword', 'add-keyword', 'download-original', 'refresh-meta']);

const newKeyword = ref("");
const bananaRef  = ref<HTMLElement | null>(null);
const { spawnMonkeys } = useMonkeyParty();

const submitTag = () => {
  if (newKeyword.value.trim()) {
    emit('add-keyword', newKeyword.value.trim());
    newKeyword.value = "";
  }
};

/**
 * Handles the banana button — emits toggle and spawns monkey party.
 */
const handleBanana = () => {
  emit('toggle-banana');
  if (bananaRef.value) spawnMonkeys(bananaRef.value, 6);
};
</script>

<template>
  <aside class="sidebar">

    <!-- Image header -->
    <div class="sidebar-head">
      <div class="head-id">
        <span class="id-label">ID</span>
        <span class="id-value">{{ String(image?.id).padStart(3, '0') }}</span>
      </div>
      <h2>{{ image?.name || 'Untitled' }}</h2>
    </div>

    <div class="rule"></div>

    <!-- Metadata -->
    <section v-if="metaData" class="section">
      <p class="section-label">Metadata</p>

      <div class="meta-table">
        <div class="meta-row">
          <span>Resolution</span>
          <span>{{ metaData.size && metaData.size !== '0x0' ? metaData.size : '—' }}</span>
        </div>
        <div class="meta-row">
          <span>Format</span>
          <span>{{ metaData.type || 'N/A' }}</span>
        </div>
      </div>

      <!-- Tags -->
      <div class="tags-wrap">
        <span v-for="kw in metaData.keywords" :key="kw" class="tag">
          {{ kw }}
          <button v-if="canManage" class="tag-del" @click="emit('delete-keyword', kw)">&#215;</button>
        </span>
      </div>

      <div v-if="canManage" class="add-tag">
        <input v-model="newKeyword" placeholder="Add keyword" @keyup.enter="submitTag" />
        <button @click="submitTag">Add</button>
      </div>
      <p v-else class="hint">Sign in to manage keywords.</p>
    </section>

    <div class="rule"></div>

    <!-- Banana / appreciate -->
    <section class="section">
      <p class="section-label">Appreciate</p>
      <button
        ref="bananaRef"
        class="btn-banana"
        :class="{ bananaed: userHasBananaed }"
        @click="handleBanana"
      >
        <span class="banana-figure">
          <MonkeyFigure pose="sit" :size="22" :color="userHasBananaed ? 'var(--amber)' : 'var(--ink-3)'" />
        </span>
        <span class="banana-count">{{ bananaCount }}</span>
        <span class="banana-label">{{ userHasBananaed ? 'Appreciated' : 'Appreciate' }}</span>
      </button>
      <p v-if="bananaError" class="err-text">{{ bananaError }}</p>
    </section>

    <div class="rule"></div>

    <!-- Comments -->
    <section class="section">
      <p class="section-label">Comments</p>
      <CommentForm v-if="canManage" :imageId="image.id" @comment-added="emit('refresh-meta')" />
      <p v-else class="hint">Sign in to comment.</p>
    </section>

    <button class="btn-download" @click="emit('download-original')">
      Download Original
    </button>

  </aside>
</template>

<style scoped>
.sidebar {
  flex: 1;
  min-width: 268px;
  max-width: 310px;
  background: var(--white);
  border: 1px solid var(--rule);
  border-radius: var(--r-xl);
  padding: 18px;
  position: sticky;
  top: 80px;
  display: flex;
  flex-direction: column;
  gap: 0;
}

/* Head */
.sidebar-head { margin-bottom: 4px; }

.head-id {
  display: flex; align-items: center; gap: 6px;
  margin-bottom: 8px;
}

.id-label {
  font-size: 0.62rem; font-weight: 700;
  letter-spacing: 0.1em; text-transform: uppercase;
  color: var(--ink-4);
}

.id-value {
  font-family: "Courier New", monospace;
  font-size: 0.8rem; color: var(--amber);
}

h2 {
  font-size: 1rem; font-weight: 700;
  letter-spacing: -0.02em; color: var(--ink);
  line-height: 1.2;
  white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
  margin: 0;
}

.rule { height: 1px; background: var(--rule); margin: 14px 0; }

/* Sections */
.section-label {
  font-size: 0.64rem; font-weight: 700;
  letter-spacing: 0.1em; text-transform: uppercase;
  color: var(--ink-4); margin-bottom: 10px;
}

/* Metadata */
.meta-table { display: flex; flex-direction: column; gap: 4px; margin-bottom: 10px; }

.meta-row {
  display: flex; justify-content: space-between;
  font-size: 0.8rem;
}

.meta-row span:first-child { color: var(--ink-3); }
.meta-row span:last-child  { font-family: "Courier New", monospace; font-size: 0.76rem; color: var(--ink); }

/* Tags */
.tags-wrap { display: flex; flex-wrap: wrap; gap: 4px; margin-bottom: 10px; }

.tag {
  display: inline-flex; align-items: center; gap: 4px;
  background: var(--paper-2); border: 1px solid var(--rule);
  padding: 2px 8px; border-radius: var(--r-pill);
  font-size: 0.74rem; font-weight: 500; color: var(--ink-2);
}

.tag-del {
  background: none; border: none; color: var(--ink-4);
  cursor: pointer; font-size: 0.7rem; padding: 0; line-height: 1;
  transition: color 0.15s; font-family: inherit;
}
.tag-del:hover { color: var(--danger); }

.add-tag { display: flex; gap: 5px; }

.add-tag input {
  flex: 1; padding: 7px 10px;
  background: var(--paper); border: 1px solid var(--rule-2);
  border-radius: var(--r-sm); color: var(--ink);
  font-size: 0.8rem; font-family: inherit; outline: none;
  transition: border-color 0.18s;
}
.add-tag input::placeholder { color: var(--ink-4); }
.add-tag input:focus { border-color: var(--ink); }

.add-tag button {
  padding: 7px 11px;
  background: var(--ink); color: var(--paper);
  border: none; border-radius: var(--r-sm);
  font-size: 0.76rem; font-weight: 700; font-family: inherit;
  cursor: pointer; transition: opacity 0.18s; white-space: nowrap;
}
.add-tag button:hover { opacity: 0.8; }

.hint { font-size: 0.78rem; color: var(--ink-4); }

/* Banana */
.btn-banana {
  display: flex; align-items: center; gap: 10px;
  width: 100%; padding: 10px 14px;
  background: var(--paper); border: 1px solid var(--rule-2);
  border-radius: var(--r-lg);
  cursor: pointer; transition: border-color 0.18s, background 0.18s;
  text-align: left; font-family: inherit;
}

.btn-banana:hover { border-color: var(--amber); background: var(--amber-3); }

.btn-banana.bananaed { border-color: var(--amber); background: var(--amber-3); }

.banana-figure { flex-shrink: 0; display: flex; align-items: center; }

.banana-count {
  font-family: "Courier New", monospace;
  font-size: 1rem; font-weight: 400;
  color: var(--ink); flex-shrink: 0;
}

.banana-label {
  font-size: 0.78rem; font-weight: 600;
  color: var(--ink-3); flex: 1;
}

.btn-banana.bananaed .banana-label { color: var(--amber); }

.err-text { font-size: 0.76rem; color: var(--danger); margin-top: 6px; }

/* Download */
.btn-download {
  width: 100%; padding: 11px;
  background: var(--ink); color: var(--paper);
  border: none; border-radius: var(--r-sm);
  font-size: 0.82rem; font-weight: 700;
  letter-spacing: 0.03em; text-transform: uppercase;
  font-family: inherit; cursor: pointer;
  margin-top: 14px;
  transition: opacity 0.18s, transform 0.15s;
}
.btn-download:hover { opacity: 0.82; transform: translateY(-1px); }

@media (max-width: 1024px) {
  .sidebar { position: static; max-width: 100%; width: 100%; }
}
</style>