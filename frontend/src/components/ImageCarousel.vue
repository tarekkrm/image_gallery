<script setup lang="ts">
import { ref, watch } from 'vue';
import { getImagePath, type Image } from '../http-api';

const props = defineProps<{// parent (gallery component) send images
  images: Image[]
}>();

const emit = defineEmits<{
  (e: 'select', image: Image): void
  (e: 'delete', id: number): void
  (e: 'download', image: Image): void 
}>();//event that could be send to parent component 

const currentIndex = ref(0);

watch(() => props.images.length, (newLength) => {
  if (currentIndex.value >= newLength && newLength > 0) {
    currentIndex.value = newLength - 1;
  }
});

// Navigation
const next = () => {
  currentIndex.value = (currentIndex.value + 1) % props.images.length;
};

const prev = () => {
  currentIndex.value = (currentIndex.value - 1 + props.images.length) % props.images.length;
};

// Aller à une image spécifique via les points (dots)
const goTo = (index: number) => {
  currentIndex.value = index;
};
</script>

<template>
  <div class="carousel-container" v-if="images.length > 0">
    <div class="carousel-viewport">
      <div 
        class="carousel-track" 
        :style="{ transform: `translateX(-${currentIndex * 100}%)` }"
      >
        <div v-for="image in images" :key="image.id" class="carousel-slide" @click = "emit('select',image)">
          <img :src="getImagePath(image.id)" :alt="image.name" />
          <div class="carousel-caption">
            <h3>{{ image.name }}</h3>
            <p>{{ image.width }} x {{ image.height }}</p>
            <button class="btn-delete-mini" @click.stop="emit('delete', image.id)">
              Delete
            </button>
            <button class="btn-action btn-download" @click.stop="emit('download', image)">
                Download
              </button>
          </div>
        </div>
      </div>
    </div>

    <button class="nav-btn prev" @click="prev">‹</button>
    <button class="nav-btn next" @click="next">›</button>

    <div class="carousel-dots">
      <span 
        v-for="(_, index) in images" 
        :key="index"
        :class="['dot', { active: index === currentIndex }]"
        @click="goTo(index)"
      ></span>
    </div>
  </div>
</template>

<style scoped>
.carousel-container {
  position: relative;
  width: 100%;
  max-width: 900px;
  margin: 0 auto;
  border-radius: 16px;
  overflow: hidden;
  background: var(--card-bg);
  box-shadow: 0 10px 30px rgba(0,0,0,0.3);
}

.carousel-viewport {
  overflow: hidden; /* Cache les images qui ne sont pas actives */
  width: 100%;
}

.carousel-track {
  display: flex;
  transition: transform 0.5s cubic-bezier(0.4, 0, 0.2, 1); /* Animation fluide */
  will-change: transform;
}

.carousel-slide {
  min-width: 100%; /* Chaque image prend 100% de la largeur du viewport */
  position: relative;
  aspect-ratio: 16 / 9;
}

.carousel-slide img {
  width: 100%;
  height: 100%;
  object-fit: cover; /* Remplit l'espace sans déformer */
}

.carousel-caption {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 2rem;
  background: linear-gradient(transparent, rgba(0,0,0,0.8));
  color: white;
  text-align: left;
}

/* Boutons de navigation */
.nav-btn {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(4px);
  border: none;
  color: white;
  width: 50px;
  height: 50px;
  border-radius: 50%;
  font-size: 2rem;
  cursor: pointer;
  transition: background 0.3s;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 10;
}

.nav-btn:hover { background: var(--primary-color); }
.prev { left: 1rem; }
.next { right: 1rem; }

/* Dots indicateurs */
.carousel-dots {
  position: absolute;
  bottom: 1rem;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 8px;
}

.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: rgba(255,255,255,0.3);
  cursor: pointer;
  transition: all 0.3s;
}

.dot.active {
  background: var(--primary-color);
  transform: scale(1.3);
}

.carousel-actions {
  display: flex;
  gap: 10px;
  margin-top: 10px;
}

.btn-action {
  padding: 6px 12px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-weight: bold;
  transition: opacity 0.2s;
}

.btn-action:hover {
  opacity: 0.8;
}

.btn-download {
  background-color: #28a745;
  color: white;
}

.btn-delete-mini {
  background-color: #dc3545;
  color: white;
}
</style>