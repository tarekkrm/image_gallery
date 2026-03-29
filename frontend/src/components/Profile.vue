<script setup lang="ts">
import { ref } from 'vue';
import { useRouter } from 'vue-router';

const router = useRouter();

// Mock user data (Should be fetched from your API later)
const user = ref({
  username: 'Monkey_User',
  email: 'monkey.dev@example.com',
  joinDate: 'March 2026',
  uploadsCount: 12,
  keywordsCount: 45
});

const handleLogout = () => {
  // Logic to clear tokens/session
  console.log("Logging out...");
  router.push('/login');
};

const handleEdit = () => {
  console.log("Navigating to edit profile...");
};
</script>

<template>
  <div class="profile-wrapper">
    <div class="profile-card">
      <div class="profile-header">
        <div class="avatar-circle">
          {{ user.username.charAt(0).toUpperCase() }}
        </div>
        <h2>User Profile</h2>
        <p class="join-date">Member since {{ user.joinDate }}</p>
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

      <div class="stats-grid">
        <div class="stat-box">
          <span class="stat-number">{{ user.uploadsCount }}</span>
          <span class="stat-label">Uploads</span>
        </div>
        <div class="stat-box">
          <span class="stat-number">{{ user.keywordsCount }}</span>
          <span class="stat-label">Keywords</span>
        </div>
      </div>

      <div class="actions-section">
        <button @click="handleEdit" class="edit-btn">Edit Profile</button>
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

.join-date {
  color: #9ca3af;
  font-size: 0.85em;
  margin-top: 5px;
}

.info-section {
  margin-bottom: 30px;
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

.stats-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 15px;
  margin-bottom: 30px;
}

.stat-box {
  background: rgba(255, 255, 255, 0.03);
  padding: 15px;
  border-radius: 8px;
  text-align: center;
  border: 1px solid rgba(255, 255, 255, 0.05);
}

.stat-number {
  display: block;
  font-size: 1.5rem;
  font-weight: bold;
  color: #fff;
}

.stat-label {
  font-size: 0.8em;
  color: #9ca3af;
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

.edit-btn {
  background: #374151;
  color: white;
}

.edit-btn:hover {
  background: #4b5563;
}

.logout-btn {
  background: transparent;
  color: #ef4444;
  border: 1px solid #ef4444;
}

.logout-btn:hover {
  background: #ef4444;
}

@media (max-width: 480px) {
  .profile-card {
    padding: 20px; /* Reduce inner spacing */
  }

  .stats-grid {
    grid-template-columns: 1fr; /* Stack statistics vertically */
  }
}
</style>