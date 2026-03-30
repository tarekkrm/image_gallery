<script setup lang="ts">
import { computed } from "vue";
import { useRouter } from "vue-router";
import { currentUser, logoutCurrentUser } from "../auth";

const router = useRouter();

const user = computed(() => currentUser.value);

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
</script>

<template>
  <div v-if="user" class="profile-wrapper">
    <div class="profile-card">
      <div class="profile-header">
        <div class="avatar-circle">
          {{ user.username.charAt(0).toUpperCase() }}
        </div>
        <h2>Authenticated Session</h2>
        <p class="session-state">You are currently signed in.</p>
      </div>

      <div class="info-section">
        <div class="info-item">
          <label>Username</label>
          <div class="value">{{ user.username }}</div>
        </div>

        <div class="info-item">
          <label>Email Address</label>
          <div class="value">{{ user.email }}</div>
        </div>
      </div>

      <div class="status-box">
        Protected features such as upload now use your active HTTP session.
      </div>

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
  align-items: center;
  min-height: 80vh;
  padding: 20px;
}

.profile-card {
  background: rgba(255, 255, 255, 0.05);
  padding: 40px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  width: 100%;
  max-width: 450px;
  box-shadow: 0 10px 25px rgba(0, 0, 0, 0.2);
}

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

.status-box {
  background: rgba(34, 197, 94, 0.12);
  border: 1px solid rgba(34, 197, 94, 0.35);
  color: #dcfce7;
  padding: 14px 16px;
  border-radius: 8px;
  margin-bottom: 24px;
  line-height: 1.5;
}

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
