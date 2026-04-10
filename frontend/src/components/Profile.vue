<script setup lang="ts">
import { ref, computed, onMounted } from "vue";
import { useRouter } from "vue-router";
import { currentUser, logoutCurrentUser } from "../auth";
import { getMyProfile, getImagePath, type UserProfile } from "../http-api";

const router = useRouter();

const user = computed(() => currentUser.value);

// Profile dashboard data loaded from the backend.
const profile = ref<UserProfile | null>(null);
const isLoadingProfile = ref(false);
const profileError = ref("");

/**
 * Loads the authenticated user's profile dashboard from the backend.
 * Called once on mount; displays an error message on failure so the rest
 * of the page still renders with session data.
 */
const loadProfile = async () => {
  isLoadingProfile.value = true;
  profileError.value = "";
  try {
    profile.value = await getMyProfile();
  } catch (error) {
    profileError.value = "Could not load profile statistics.";
  } finally {
    isLoadingProfile.value = false;
  }
};

/**
 * Signs the current user out and redirects them to the login page.
 */
const handleLogout = async () => {
  await logoutCurrentUser();
  await router.push("/login");
};

/**
 * Redirects the authenticated user to the image upload page.
 */
const goToUpload = async () => {
  await router.push("/upload");
};

/**
 * Redirects to the gallery page.
 */
const goToGallery = async () => {
  await router.push("/gallery");
};

onMounted(() => {
  loadProfile();
});
</script>

<template>
  <div v-if="user" class="profile-wrapper">
    <div class="profile-card">

      <!-- Header -->
      <div class="profile-header">
        <div class="avatar-circle">
          {{ user.username.charAt(0).toUpperCase() }}
        </div>
        <h2>{{ user.username }}</h2>
        <p class="session-state">You are currently signed in.</p>
      </div>

      <!-- Base info -->
      <div class="info-section">
        <div class="info-item">
          <label>Username</label>
          <div class="value">{{ user.username }}</div>
        </div>

        <div class="info-item">
          <label>Email Address</label>
          <div class="value">{{ user.email }}</div>
        </div>

        <!-- Stats loaded asynchronously from /profile -->
        <div v-if="isLoadingProfile" class="loading-placeholder">
          Loading statistics…
        </div>

        <template v-else-if="profile">
          <div class="info-item">
            <label>Member Since</label>
            <div class="value">{{ profile.joinDate ?? "—" }}</div>
          </div>

          <div class="info-item">
            <label>Bananas Given 🍌</label>
            <div class="value stat-value">{{ profile.bananaCount }}</div>
          </div>
        </template>

        <p v-if="profileError" class="profile-error">{{ profileError }}</p>
      </div>

      <!-- Liked images grid — only shown when the user has liked at least one image -->
      <template v-if="profile && profile.likedImageIds?.length > 0">
        <h3 class="section-title">Liked Images</h3>
        <div class="liked-grid">
          <div
            v-for="imgId in profile.likedImageIds"
            :key="imgId"
            class="liked-thumb"
            @click="goToGallery"
            title="Go to gallery"
          >
            <img :src="getImagePath(imgId)" :alt="`Image ${imgId}`" />
          </div>
        </div>
      </template>

      <!-- Published comments — shown even when empty -->
      <h3 class="section-title">Published Comments</h3>
      <div v-if="isLoadingProfile" class="loading-placeholder">Loading…</div>
      <template v-else-if="profile">
        <ul v-if="profile.comments?.length > 0" class="comments-list">
          <li
            v-for="comment in profile.comments"
            :key="comment.id"
            class="comment-item"
          >
            <span class="comment-image-ref">Image #{{ comment.imageId }}</span>
            <p class="comment-content">{{ comment.content }}</p>
            <span class="comment-date">{{ comment.createdAt?.slice(0, 10) }}</span>
          </li>
        </ul>
        <p v-else class="empty-hint">No comments published yet.</p>
      </template>

      <!-- Status box -->
      <div class="status-box">
        Protected features such as upload use your active HTTP session.
      </div>

      <!-- Actions -->
      <div class="actions-section">
        <button @click="goToUpload" class="primary-btn">Upload an Image</button>
        <button @click="handleLogout" class="logout-btn">Sign Out</button>
      </div>

    </div>
  </div>
</template>

<style scoped>
.profile-wrapper {
  display: flex;
  justify-content: center;
  align-items: flex-start;
  min-height: 80vh;
  padding: 20px;
}

.profile-card {
  background: rgba(255, 255, 255, 0.05);
  padding: 40px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  width: 100%;
  max-width: 520px;
  box-shadow: 0 10px 25px rgba(0, 0, 0, 0.2);
}

/* Header */
.profile-header {
  text-align: center;
  margin-bottom: 30px;
}

.avatar-circle {
  width: 80px;
  height: 80px;
  background: #646cff;
  color: white;
  font-size: 2rem;
  font-weight: bold;
  display: flex;
  justify-content: center;
  align-items: center;
  border-radius: 50%;
  margin: 0 auto 15px;
  box-shadow: 0 0 15px rgba(100, 108, 255, 0.4);
}

h2 {
  margin: 0;
  color: #fff;
}

.session-state {
  color: #9ca3af;
  font-size: 0.9em;
  margin-top: 8px;
}

/* Info items */
.info-section {
  margin-bottom: 24px;
}

.info-item {
  margin-bottom: 15px;
  background: rgba(0, 0, 0, 0.2);
  padding: 12px 15px;
  border-radius: 8px;
}

.info-item label {
  display: block;
  font-size: 0.75em;
  color: #646cff;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  margin-bottom: 4px;
}

.info-item .value {
  color: #e5e7eb;
  font-size: 1em;
}

.stat-value {
  font-size: 1.15em;
  font-weight: 700;
}

.loading-placeholder {
  color: #9ca3af;
  font-size: 0.9em;
  font-style: italic;
  padding: 8px 0;
}

.profile-error {
  color: #f87171;
  font-size: 0.85em;
  margin-top: 8px;
}

/* Section titles */
.section-title {
  font-size: 0.8em;
  color: #646cff;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  margin: 24px 0 12px;
  font-weight: 600;
}

/* Liked images grid */
.liked-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(72px, 1fr));
  gap: 8px;
  margin-bottom: 8px;
}

.liked-thumb {
  aspect-ratio: 1;
  border-radius: 8px;
  overflow: hidden;
  border: 2px solid rgba(255, 255, 255, 0.1);
  cursor: pointer;
  transition: border-color 0.2s;
}

.liked-thumb:hover {
  border-color: #f59e0b;
}

.liked-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* Comments list */
.comments-list {
  list-style: none;
  padding: 0;
  margin: 0 0 8px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.comment-item {
  background: rgba(0, 0, 0, 0.2);
  border-radius: 8px;
  padding: 12px 15px;
}

.comment-image-ref {
  font-size: 0.72em;
  color: #646cff;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  font-weight: 600;
}

.comment-content {
  color: #e5e7eb;
  font-size: 0.9em;
  margin: 6px 0 4px;
  line-height: 1.4;
}

.comment-date {
  font-size: 0.7em;
  color: #6b7280;
}

.empty-hint {
  color: #6b7280;
  font-size: 0.85em;
  font-style: italic;
  margin-bottom: 16px;
}

/* Bottom status box */
.status-box {
  background: rgba(34, 197, 94, 0.12);
  border: 1px solid rgba(34, 197, 94, 0.35);
  color: #dcfce7;
  padding: 14px 16px;
  border-radius: 8px;
  margin: 24px 0;
  line-height: 1.5;
  font-size: 0.9em;
}

/* Actions */
.actions-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

button {
  width: 100%;
  padding: 12px;
  border-radius: 6px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  border: none;
}

.primary-btn {
  background: #374151;
  color: white;
}

.primary-btn:hover {
  background: #4b5563;
}

.logout-btn {
  background: transparent;
  color: #ef4444;
  border: 1px solid #ef4444;
}

.logout-btn:hover {
  background: rgba(239, 68, 68, 0.12);
}

@media (max-width: 480px) {
  .profile-card {
    padding: 20px;
  }
}
</style>