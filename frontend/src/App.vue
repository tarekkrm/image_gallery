<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
</script>

<template>
  <div class="layout">
    <header class="navbar">
      <div class="nav-container">
        <RouterLink to="/" class="logo">
          <span class="logo-icon">📸</span> L1E Manager
        </RouterLink>
        
        <nav class="nav-links">
          <RouterLink to="/" class="nav-item">
            Home
          </RouterLink>
          <RouterLink to="/gallery" class="nav-item">
            gallery
          </RouterLink>
          <RouterLink to="/upload" class="nav-item">
            Upload
          </RouterLink>
        </nav>
      </div>
    </header>

    <main class="main-content">
      <RouterView :key="$route.fullPath" v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </RouterView>
    </main>

    <footer class="footer">
      <p>L1E Image Manager • Made with Logic</p>
    </footer>
  </div>
</template>

<style scoped>
.layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

/* --- Navbar Style --- */
.navbar {
  background-color: var(--card-bg);
  border-bottom: 1px solid var(--border-color);
  position: sticky;
  top: 0;
  z-index: 1000;
  padding: 0.5rem 1rem;
  backdrop-filter: blur(8px); /* Petit effet de flou moderne */
}

.nav-container {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 60px;
}

.logo {
  font-size: 1.4rem;
  font-weight: 800;
  color: var(--text-color);
  display: flex;
  align-items: center;
  gap: 10px;
}

.logo-icon {
  font-size: 1.8rem;
}

.nav-links {
  display: flex;
  gap: 1.5rem;
}

.nav-item {
  color: var(--text-color);
  opacity: 0.7;
  padding: 0.5rem 1rem;
  border-radius: 8px;
  transition: all 0.3s ease;
}

.nav-item:hover {
  opacity: 1;
  background-color: rgba(100, 108, 255, 0.1);
}

/* --- L'état "Actif" pour ne pas se perdre --- */
.router-link-active.nav-item {
  opacity: 1;
  color: var(--primary-color);
  background-color: rgba(100, 108, 255, 0.15);
  font-weight: 600;
}

/* --- Contenu principal --- */
.main-content {
  flex: 1;
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 2rem 1rem;
}

.footer {
  text-align: center;
  padding: 2rem;
  font-size: 0.9rem;
  opacity: 0.5;
  border-top: 1px solid var(--border-color);
}

/* --- Animation de transition entre les pages --- */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>