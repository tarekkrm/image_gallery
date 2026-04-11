<script setup lang="ts">
import { ref, computed, onMounted } from "vue";
import { useRouter } from "vue-router";
import { currentUser, logoutCurrentUser } from "../auth";
import { getMyProfile, getImagePath, type UserProfile } from "../http-api";
import { useMonkeyParty } from "./useMonkeyParty";
import MonkeyFigure from "./MonkeyFigure.vue";

const router = useRouter();
const logoutRef = ref<HTMLElement | null>(null);
const { spawnMonkeys } = useMonkeyParty();

const user = computed(() => currentUser.value);
const profile = ref<UserProfile | null>(null);
const isLoadingProfile = ref(false);
const profileError = ref("");

/**
 * Loads the authenticated user's profile dashboard from the backend.
 */
const loadProfile = async () => {
  isLoadingProfile.value = true;
  profileError.value = "";
  try {
    profile.value = await getMyProfile();
  } catch {
    profileError.value = "Could not load profile statistics.";
  } finally {
    isLoadingProfile.value = false;
  }
};

/**
 * Signs the current user out — spawns monkeys before redirect.
 */
const handleLogout = async () => {
  if (logoutRef.value) spawnMonkeys(logoutRef.value, 5);
  setTimeout(async () => {
    await logoutCurrentUser();
    await router.push("/login");
  }, 320);
};

const goToUpload = () => router.push("/upload");
const goToGallery = () => router.push("/gallery");

onMounted(loadProfile);
</script>

<template>
  <div v-if="user" class="profile-page">
    <!-- Page header -->
    <div class="page-header">
      <p class="page-label">Profile</p>
      <h1>{{ user.username }}</h1>
    </div>

    <div class="header-rule"></div>

    <div class="profile-grid">
      <!-- Left column: identity -->
      <div class="col-identity">
        <div class="identity-card">
          <div class="avatar-block">
            <div class="avatar-figure">
              <MonkeyFigure
                pose="sit"
                :size="64"
                color="var(--ink)"
                :opacity="0.85"
              />
            </div>
            <div class="avatar-letter">
              {{ user.username.charAt(0).toUpperCase() }}
            </div>
          </div>

          <div class="identity-fields">
            <div class="i-field">
              <span class="i-label">Username</span>
              <span class="i-val">{{ user.username }}</span>
            </div>
            <div class="i-field">
              <span class="i-label">Email</span>
              <span class="i-val">{{ user.email }}</span>
            </div>
            <div class="i-field">
              <span class="i-label">Member Since</span>
              <span v-if="isLoadingProfile" class="i-val i-loading">—</span>
              <span v-else class="i-val i-mono">{{
                profile?.joinDate ?? "—"
              }}</span>
            </div>
          </div>
        </div>

        <!-- Stats -->
        <div class="stats-row">
          <div class="stat">
            <span class="stat-num" v-if="!isLoadingProfile">{{
              profile?.likedImageIds?.length ?? 0
            }}</span>
            <span class="stat-num i-loading" v-else>—</span>
            <span class="stat-label">Liked Images</span>
          </div>
          <div class="stat-divider"></div>
          <div class="stat">
            <span class="stat-num" v-if="!isLoadingProfile">{{
              profile?.comments?.length ?? 0
            }}</span>
            <span class="stat-num i-loading" v-else>—</span>
            <span class="stat-label">Comments</span>
          </div>
        </div>

        <p v-if="profileError" class="error-msg">{{ profileError }}</p>

        <!-- Actions -->
        <div class="actions">
          <button class="btn-action btn-primary" @click="goToUpload">
            Upload Image
          </button>
          <button class="btn-action btn-ghost" @click="goToGallery">
            Open Gallery
          </button>
          <button
            ref="logoutRef"
            class="btn-action btn-out"
            @click="handleLogout"
          >
            Sign Out
          </button>
        </div>
      </div>

      <!-- Right column: activity -->
      <div class="col-activity">
        <!-- Liked images -->
        <div
          class="activity-block"
          v-if="profile && profile.likedImageIds?.length > 0"
        >
          <div class="block-head">
            <p class="block-label">Appreciated</p>
            <h3>Liked Images</h3>
          </div>
          <div class="liked-grid">
            <div
              v-for="imgId in profile.likedImageIds"
              :key="imgId"
              class="liked-thumb"
              @click="goToGallery"
            >
              <img
                :src="getImagePath(imgId)"
                :alt="`Image ${imgId}`"
                loading="lazy"
              />
              <div class="thumb-id">#{{ String(imgId).padStart(3, "0") }}</div>
            </div>
          </div>
        </div>

        <!-- Comments -->
        <div class="activity-block">
          <div class="block-head">
            <p class="block-label">Published</p>
            <h3>Comments</h3>
          </div>

          <div v-if="isLoadingProfile" class="loading-state">
            <div class="loading-figure">
              <MonkeyFigure pose="walk" :size="40" color="var(--ink-4)" />
            </div>
            Loading…
          </div>

          <template v-else-if="profile">
            <ul v-if="profile.comments?.length > 0" class="comments-list">
              <li
                v-for="c in profile.comments"
                :key="c.id"
                class="comment-item"
              >
                <div class="comment-meta">
                  <span class="comment-ref">Image #{{ c.imageId }}</span>
                  <span class="comment-date">{{
                    c.createdAt?.slice(0, 10)
                  }}</span>
                </div>
                <p class="comment-body">{{ c.content }}</p>
              </li>
            </ul>
            <p v-else class="empty-note">No comments published yet.</p>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.profile-page {
  animation: emerge 0.3s ease;
}

/* Header */
.page-label {
  font-size: 0.68rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-4);
  margin-bottom: 6px;
}

h1 {
  font-size: clamp(2rem, 5vw, 3rem);
  font-weight: 700;
  letter-spacing: -0.03em;
  color: var(--ink);
}

.header-rule {
  height: 2px;
  background: var(--ink);
  margin: 20px 0 28px;
}

/* Grid */
.profile-grid {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 28px;
  align-items: start;
}

/* Identity */
.identity-card {
  background: var(--white);
  border: 1px solid var(--rule);
  border-radius: var(--r-xl);
  padding: 22px;
  margin-bottom: 14px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.avatar-block {
  display: flex;
  align-items: center;
  gap: 14px;
}

.avatar-figure {
  flex-shrink: 0;
}

.avatar-letter {
  width: 52px;
  height: 52px;
  background: var(--amber);
  color: var(--ink);
  font-size: 1.4rem;
  font-weight: 700;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.identity-fields {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.i-field {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.i-label {
  font-size: 0.62rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-4);
}

.i-val {
  font-size: 0.86rem;
  font-weight: 500;
  color: var(--ink);
}
.i-mono {
  font-family: "Courier New", monospace;
  font-size: 0.82rem;
}
.i-loading {
  color: var(--ink-4);
}

/* Stats row */
.stats-row {
  background: var(--white);
  border: 1px solid var(--rule);
  border-radius: var(--r-xl);
  padding: 16px 18px;
  display: flex;
  align-items: center;
  gap: 0;
  margin-bottom: 14px;
}

.stat {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  text-align: center;
}

.stat-num {
  font-size: 1.6rem;
  font-weight: 700;
  letter-spacing: -0.03em;
  color: var(--ink);
  font-family: "Helvetica Neue", Helvetica, Arial, sans-serif;
}

.stat-label {
  font-size: 0.64rem;
  font-weight: 600;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--ink-4);
}

.stat-divider {
  width: 1px;
  height: 32px;
  background: var(--rule);
}

/* Actions */
.actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.btn-action {
  width: 100%;
  padding: 11px;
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
.btn-action:hover {
  transform: translateY(-1px);
}

.btn-primary {
  background: var(--ink);
  color: var(--paper);
  border: none;
}
.btn-primary:hover {
  opacity: 0.82;
}

.btn-ghost {
  background: transparent;
  color: var(--ink-2);
  border: 1px solid var(--rule-2);
}
.btn-ghost:hover {
  color: var(--ink);
  border-color: var(--rule-3);
}

.btn-out {
  background: transparent;
  color: var(--danger);
  border: 1px solid rgba(168, 50, 40, 0.3);
}
.btn-out:hover {
  background: var(--danger-2);
}

.error-msg {
  font-size: 0.82rem;
  color: var(--danger);
  background: var(--danger-2);
  border: 1px solid rgba(168, 50, 40, 0.15);
  border-radius: var(--r-sm);
  padding: 9px 12px;
}

/* Activity column */
.col-activity {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.activity-block {
  background: var(--white);
  border: 1px solid var(--rule);
  border-radius: var(--r-xl);
  padding: 20px 22px;
}

.block-head {
  margin-bottom: 14px;
}

.block-label {
  font-size: 0.62rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-4);
  margin-bottom: 4px;
}

h3 {
  font-size: 1rem;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--ink);
  margin: 0;
}

/* Liked grid */
.liked-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(80px, 1fr));
  gap: 8px;
}

.liked-thumb {
  aspect-ratio: 1;
  border-radius: var(--r-sm);
  overflow: hidden;
  border: 1px solid var(--rule);
  cursor: pointer;
  position: relative;
  transition: transform 0.18s;
}
.liked-thumb:hover {
  transform: scale(1.04);
}
.liked-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.thumb-id {
  position: absolute;
  bottom: 0;
  width: 100%;
  background: rgba(240, 235, 224, 0.9);
  backdrop-filter: blur(3px);
  font-family: "Courier New", monospace;
  font-size: 0.62rem;
  color: var(--ink-3);
  text-align: center;
  padding: 2px;
  border-top: 1px solid var(--rule);
}

/* Loading state */
.loading-state {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 0.84rem;
  color: var(--ink-4);
}

.loading-figure {
  animation: monkey-float 3s ease-in-out infinite;
}

/* Comments */
.comments-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  list-style: none;
}

.comment-item {
  background: var(--paper);
  border: 1px solid var(--rule);
  border-radius: var(--r-lg);
  padding: 12px 14px;
}

.comment-meta {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
}

.comment-ref {
  font-family: "Courier New", monospace;
  font-size: 0.7rem;
  color: var(--amber);
}

.comment-date {
  font-size: 0.7rem;
  color: var(--ink-4);
}

.comment-body {
  font-size: 0.86rem;
  color: var(--ink-2);
  line-height: 1.4;
}

.empty-note {
  font-size: 0.86rem;
  color: var(--ink-4);
}

/* Responsive */
@media (max-width: 900px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
}
</style>
