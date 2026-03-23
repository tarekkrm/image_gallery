import { createWebHistory, createRouter } from "vue-router";
import type { RouteRecordRaw } from "vue-router";

// Centralized route table for the three main application pages.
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
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

export default router;
