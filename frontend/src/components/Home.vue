<script setup lang="ts">
  import { ref,onMounted } from 'vue';
  import axios from 'axios';
  import {getImagePath} from '../http-api.ts'

  const msg = ref<any[]>([])
  const selectedId = ref<number>(0)
  onMounted(async () => {
    try {
      const response = await axios.get('/images');
      if (response.status === 200) {
        msg.value = response.data;
        if (msg.value.length > 0) {
          selectedId.value = msg.value[0].id;
        }
      }
    } catch (error) {
      console.error(error);
    }
  });

</script>

<template>
  <div id="app">
    <!-- Menu de navigation -->
    <nav class="menu">
      <router-link to="/" class="menu-link active">Accueil</router-link>
      <router-link to="/gallery" class="menu-link">Galerie</router-link>
      <router-link to="/upload" class="menu-link">Upload</router-link>
    </nav>
  </div>

    <h2>Available images :</h2>
    <div>
      <select v-model.number="selectedId">
        <option v-for="img in msg" :key="img.id" :value = "img.id">
          {{  img.name }}
        </option>
      </select>
      <div>
      <img :src="getImagePath(selectedId)" alt="Selected image">
      </div>

  </div>
</template>

<style scoped>
/* Menu de navigation */
.menu {
  background-color: #333;
  padding: 12px 20px;
  display: flex;
  gap: 15px;
  margin-bottom: 20px;
}

.menu-link {
  color: white;
  text-decoration: none;
  padding: 8px 15px;
  border-radius: 4px;
  transition: background-color 0.3s;
}

.menu-link:hover {
  background-color: #555;
}

.menu-link.active {
  background-color: #007bff;
}

/* Contenu principal */
#app {
  max-width: 800px;
  margin: 0 auto;
}

.container {
  padding: 20px;
}

h2 {
  color: #333;
  margin-bottom: 20px;
}

.loading {
  text-align: center;
  padding: 40px 20px;
  color: #666;
}

.content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

select {
  padding: 10px;
  border: 1px solid #ccc;
  border-radius: 4px;
  font-size: 16px;
  cursor: pointer;
}

.image-display {
  text-align: center;
}

.image-display img {
  max-width: 100%;
  max-height: 500px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}
</style>
