import { createWebHistory, createRouter } from "vue-router";
import type { RouteLocationNormalized, RouteRecordRaw } from "vue-router";
import { isAuthenticated, restoreSessionUser } from "./auth";

// Centralized route table for main application pages.
const routes: Array<RouteRecordRaw> = [
  {
    path: "/",
    name: "home",
    component: () => import("./components/Home.vue"),
    props: true,
  },
  {
    path: "/upload",
    name: "uploadimage",
    component: () => import("./components/Imageupload.vue"),
    props: true,
    meta: { requiresAuth: true },
  },
  {
    path: "/gallery",
    name: "galerie",
    component: () => import("./components/Gallery.vue"),
    props: true,
  },
  {
    path: "/login",
    name: "login",
    component: () => import("./components/Login.vue"),
    props: true,
    meta: { guestOnly: true },
  },
  {
    path: "/register",
    name: "register",
    component: () => import("./components/Register.vue"),
    props: true,
  },
  {
    path: "/profile",
    name: "profile",
    component: () => import("./components/Profile.vue"),
    props: true,
    meta: { requiresAuth: true },
  },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

/**
 * Applies the authentication redirects required by protected and guest-only routes.
 *
 * @param to route the user is trying to access
 * @returns navigation target or {@code true} when navigation can continue
 */
const handleAuthNavigation = async (to: RouteLocationNormalized) => {
  if (to.meta.requiresAuth || to.meta.guestOnly) {
    await restoreSessionUser();
  }

  if (to.meta.requiresAuth && !isAuthenticated.value) {
    return {
      name: "login",
      query: { redirect: to.fullPath },
    };
  }

  if (to.meta.guestOnly && isAuthenticated.value) {
    return { name: "profile" };
  }

  return true;
};

router.beforeEach(handleAuthNavigation);

export default router;
