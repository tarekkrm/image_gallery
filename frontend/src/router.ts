import { createWebHistory, createRouter } from "vue-router";
import type { RouteRecordRaw } from "vue-router";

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
    component:() => import("./components/Profile.vue"),
    props: true,
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

export default router;
