<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { RouterLink, RouterView } from "vue-router";
import { currentUser, isAuthenticated, logoutCurrentUser, restoreSessionUser } from "./auth";

const isMenuOpen = ref(false);
const router = useRouter();

/**
 * Toggles the mobile navigation menu open state.
 */
const toggleMenu = () => {
  isMenuOpen.value = !isMenuOpen.value;
};

/**
 * Closes the mobile navigation menu.
 */
const closeMenu = () => {
  isMenuOpen.value = false;
};

/**
 * Signs the current user out and redirects them to the login page.
 */
const handleLogout = async () => {
  await logoutCurrentUser();
  closeMenu();
  await router.push("/login");
};

/**
 * Restores the current backend session when the root application mounts.
 */
const restoreCurrentSession = () => {
  void restoreSessionUser();
};

onMounted(restoreCurrentSession);
</script>

<template>
  <div class="layout">
    <header class="navbar">
      <div class="nav-container">
        <RouterLink to="/" class="logo">
          <span class="logo-icon">📸</span> L1E Manager
        </RouterLink>
        <button class="menu-toggle" @click="toggleMenu" :aria-expanded="isMenuOpen" aria-label="Toggle menu">
          {{ isMenuOpen ? '✕' : '☰' }}
        </button>
        <nav class="nav-links" :class="{ 'is-open': isMenuOpen }">
          <RouterLink to="/" class="nav-item" @click="closeMenu">🏠 Home</RouterLink>
          <RouterLink to="/gallery" class="nav-item" @click="closeMenu">🖼 Gallery</RouterLink>
          <RouterLink
            v-if="isAuthenticated"
            to="/upload"
            class="nav-item"
            @click="closeMenu"
          >
            ⬆ Upload
          </RouterLink>
          <RouterLink
            v-if="isAuthenticated"
            to="/profile"
            class="nav-item"
            @click="closeMenu"
          >
            👤 {{ currentUser?.username }}
          </RouterLink>
          <RouterLink v-else to="/login" class="nav-item" @click="closeMenu">👤 Login</RouterLink>
          <button
            v-if="isAuthenticated"
            type="button"
            class="nav-item nav-button"
            @click="handleLogout"
          >
            Sign Out
          </button>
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

/* --- Navbar --- */
.navbar {
  background-color: var(--card-bg);
  border-bottom: 1px solid var(--border-color);
  position: sticky;
  top: 0;
  z-index: 1000;
  padding: 0.5rem 1rem;
  backdrop-filter: blur(8px);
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

.nav-button {
  background: none;
  border: none;
  font: inherit;
}

.nav-item:hover {
  opacity: 1;
  background-color: rgba(100, 108, 255, 0.1);
}

.router-link-active.nav-item {
  opacity: 1;
  color: var(--primary-color);
  background-color: rgba(100, 108, 255, 0.15);
  font-weight: 600;
}

/* --- Main content --- */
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

/* --- Page transitions --- */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

/* --- Hamburger toggle button (desktop: hidden) --- */
.menu-toggle {
  display: none;
  background: #6366f1;
  border: none;
  color: #ffffff;
  font-size: 1.25rem;
  width: 40px;
  height: 40px;
  border-radius: 8px;
  cursor: pointer;
  transition: background-color 0.2s ease, transform 0.15s ease;
  line-height: 1;
}

.menu-toggle:hover {
  background-color: #4f46e5;
}

.menu-toggle:active {
  transform: scale(0.95);
}

/* --- Mobile styles --- */
@media (max-width: 768px) {
  .menu-toggle {
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .nav-links {
    display: none;
    flex-direction: column;
    position: absolute;
    top: 61px; /* flush under the sticky navbar border */
    left: 0;
    width: 100%;
    /* Deep navy background — high contrast, not harsh */
    background-color: #0f172a;
    border-bottom: 2px solid #6366f1;
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.45);
    padding: 0;
    gap: 0;
  }

  .nav-links.is-open {
    display: flex;
  }

  .nav-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 15px 20px;
    border-radius: 0;
    color: #94a3b8; /* slate-400: readable, not glaring */
    opacity: 1;
    font-size: 0.95rem;
    border-bottom: 1px solid rgba(255, 255, 255, 0.06);
    transition: background-color 0.15s ease, color 0.15s ease;
  }

  .nav-item:last-child {
    border-bottom: none;
  }

  .nav-item:hover {
    background-color: rgba(99, 102, 241, 0.12);
    color: #c7d2fe; /* indigo-200: soft highlight */
  }

  /* Active link: left accent bar + tinted background */
  .router-link-active.nav-item {
    background-color: rgba(99, 102, 241, 0.18);
    color: #a5b4fc; /* indigo-300 */
    border-left: 3px solid #6366f1;
    padding-left: 17px; /* compensate for border width */
    font-weight: 600;
  }
}
</style>
