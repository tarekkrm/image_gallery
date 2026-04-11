<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { RouterLink, RouterView } from "vue-router";
import {
  currentUser,
  isAuthenticated,
  logoutCurrentUser,
  restoreSessionUser,
} from "./auth";
import MonkeyBackground from "./components/MonkeyBackground.vue";
import MonkeyFigure from "./components/MonkeyFigure.vue";
import { useMonkeyParty } from "./components/useMonkeyParty";

const isMenuOpen = ref(false);
const mascotRef = ref<HTMLElement | null>(null);
const isMascotActive = ref(false);
const router = useRouter();
const { spawnMonkeys } = useMonkeyParty();

const toggleMenu = () => {
  isMenuOpen.value = !isMenuOpen.value;
};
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
 * Triggers the mascot animation and monkey party.
 */
const activateMascot = () => {
  if (isMascotActive.value || !mascotRef.value) return;
  isMascotActive.value = true;
  spawnMonkeys(mascotRef.value, 6);
  setTimeout(() => {
    isMascotActive.value = false;
  }, 1000);
};

onMounted(() => {
  void restoreSessionUser();
});
</script>

<template>
  <div class="app-shell">
    <!-- Atmospheric background layer -->
    <MonkeyBackground />

    <header class="navbar">
      <div class="nav-inner">
        <!-- Logo -->
        <RouterLink to="/" class="logo" @click="closeMenu">
          <MonkeyFigure pose="sit" :size="28" color="var(--ink)" />
          <span class="logo-name">MonkeyClat</span>
        </RouterLink>

        <!-- Mobile toggle -->
        <button
          class="menu-toggle"
          @click="toggleMenu"
          :aria-expanded="isMenuOpen"
        >
          <span :class="['bar', { open: isMenuOpen }]"></span>
          <span :class="['bar', { open: isMenuOpen }]"></span>
          <span :class="['bar', { open: isMenuOpen }]"></span>
        </button>

        <!-- Links -->
        <nav class="nav-links" :class="{ 'is-open': isMenuOpen }">
          <RouterLink to="/" class="nav-item" @click="closeMenu"
            >Home</RouterLink
          >
          <RouterLink to="/gallery" class="nav-item" @click="closeMenu"
            >Gallery</RouterLink
          >
          <RouterLink
            v-if="isAuthenticated"
            to="/upload"
            class="nav-item"
            @click="closeMenu"
            >Upload</RouterLink
          >

          <div class="nav-flex" />

          <RouterLink
            v-if="isAuthenticated"
            to="/profile"
            class="nav-item nav-user"
            @click="closeMenu"
          >
            <span class="user-initial">{{
              currentUser?.username?.charAt(0).toUpperCase()
            }}</span>
            {{ currentUser?.username }}
          </RouterLink>
          <RouterLink v-else to="/login" class="nav-item" @click="closeMenu"
            >Sign In</RouterLink
          >

          <button
            v-if="isAuthenticated"
            class="nav-item nav-out"
            @click="handleLogout"
          >
            Sign Out
          </button>
        </nav>
      </div>
    </header>

    <!-- Page marker line -->
    <div class="page-rule"></div>

    <main class="main-content">
      <RouterView :key="$route.fullPath" v-slot="{ Component }">
        <transition name="page" mode="out-in">
          <component :is="Component" />
        </transition>
      </RouterView>
    </main>

    <!-- Floating mascot -->
    <button
      ref="mascotRef"
      class="mascot"
      :class="{ active: isMascotActive }"
      @click="activateMascot"
      title="MonkeyClat mascot"
      aria-label="MonkeyClat mascot — click me"
    >
      <MonkeyFigure pose="wave" :size="30" color="var(--white)" />
    </button>

    <footer class="footer">
      <span class="footer-mark">
        <MonkeyFigure pose="sit" :size="14" color="var(--ink-4)" />
      </span>
      <span>MonkeyClat Image Laboratory</span>
    </footer>
  </div>
</template>

<style scoped>
.app-shell {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  position: relative;
  z-index: 1;
}

/* ── Navbar ── */
.navbar {
  position: sticky;
  top: 0;
  z-index: 100;
  background: var(--paper);
  border-bottom: 1px solid var(--rule);
}

.nav-inner {
  max-width: 1320px;
  margin: 0 auto;
  padding: 0 28px;
  height: 58px;
  display: flex;
  align-items: center;
  gap: 6px;
}

/* Logo */
.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  margin-right: 24px;
  flex-shrink: 0;
}

.logo-name {
  font-size: 0.95rem;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--ink);
  text-transform: uppercase;
}

/* Nav */
.nav-links {
  display: flex;
  align-items: center;
  gap: 0;
  flex: 1;
}

.nav-flex {
  flex: 1;
}

.nav-item {
  padding: 6px 12px;
  font-size: 0.82rem;
  font-weight: 500;
  letter-spacing: 0.01em;
  color: var(--ink-3);
  text-decoration: none;
  background: none;
  border: none;
  cursor: pointer;
  transition: color 0.18s;
  white-space: nowrap;
  font-family: inherit;
}

.nav-item:hover {
  color: var(--ink);
  opacity: 1;
}

.router-link-active.nav-item {
  color: var(--ink);
  font-weight: 700;
}

.nav-user {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-initial {
  width: 24px;
  height: 24px;
  background: var(--amber);
  color: var(--white);
  font-size: 0.72rem;
  font-weight: 700;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.nav-out {
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
}

.nav-out:hover {
  color: var(--danger);
  border-color: var(--danger);
  background: var(--danger-2);
  opacity: 1;
}

/* Mobile toggle */
.menu-toggle {
  display: none;
  flex-direction: column;
  justify-content: center;
  gap: 4px;
  width: 34px;
  height: 34px;
  padding: 7px;
  background: none;
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
  cursor: pointer;
  margin-left: auto;
}

.bar {
  display: block;
  height: 1.5px;
  background: var(--ink-2);
  border-radius: 1px;
  transition: all 0.22s;
  transform-origin: center;
}

.bar.open:nth-child(1) {
  transform: translateY(5.5px) rotate(45deg);
}
.bar.open:nth-child(2) {
  opacity: 0;
  transform: scaleX(0);
}
.bar.open:nth-child(3) {
  transform: translateY(-5.5px) rotate(-45deg);
}

/* Page rule */
.page-rule {
  height: 2px;
  background: var(--ink);
  flex-shrink: 0;
}

/* Main */
.main-content {
  flex: 1;
  max-width: 1320px;
  width: 100%;
  margin: 0 auto;
  padding: 40px 28px;
  position: relative;
  z-index: 1;
}

/* Mascot */
.mascot {
  position: fixed;
  bottom: 24px;
  right: 24px;
  width: 48px;
  height: 48px;
  background: var(--ink);
  border: none;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 900;
  box-shadow: var(--shadow);
  transition:
    transform 0.2s,
    box-shadow 0.2s;
}

.mascot:hover {
  transform: scale(1.1);
  box-shadow: var(--shadow-lg);
}

.mascot.active {
  animation: wiggle 0.8s ease;
}

/* Footer */
.footer {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 18px 28px;
  font-size: 0.78rem;
  color: var(--ink-4);
  letter-spacing: 0.05em;
  text-transform: uppercase;
  border-top: 1px solid var(--rule);
  position: relative;
  z-index: 1;
}

.footer-mark {
  display: flex;
  align-items: center;
}

/* Transitions */
.page-enter-active,
.page-leave-active {
  transition:
    opacity 0.2s ease,
    transform 0.2s ease;
}
.page-enter-from {
  opacity: 0;
  transform: translateY(6px);
}
.page-leave-to {
  opacity: 0;
}

/* Mobile */
@media (max-width: 768px) {
  .menu-toggle {
    display: flex;
  }
  .nav-flex {
    display: none;
  }

  .nav-links {
    display: none;
    position: absolute;
    top: 59px;
    left: 0;
    right: 0;
    flex-direction: column;
    align-items: stretch;
    background: var(--paper);
    border-bottom: 1px solid var(--rule);
    padding: 8px 12px;
    gap: 0;
    box-shadow: var(--shadow);
  }

  .nav-links.is-open {
    display: flex;
    animation: emerge 0.18s ease;
  }

  .nav-item {
    padding: 11px 14px;
    font-size: 0.88rem;
  }
}
</style>
