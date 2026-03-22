import { createApp } from "vue";
import "./style.css";
import App from "./App.vue";
import router from "./router";

// Bootstrap the Vue application and attach the router before mounting.
createApp(App).use(router).mount("#app");
