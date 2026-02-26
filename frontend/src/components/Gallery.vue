<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { getAllImages, deleteImage, getImagePath, type Image } from '../http-api';

const images = ref<Image[]>([]);
const isLoading = ref(true);
const errorMessage = ref('');
const selectedImage = ref<Image | null>(null);

/**
 * Charge les images au montage du composant
 */
const loadImages = async () => {
  isLoading.value = true;
  errorMessage.value = '';
  try {
    images.value = await getAllImages();
  } catch (error) {
    errorMessage.value = 'Erreur lors du chargement des images';
    console.error(error);
  } finally {
    isLoading.value = false;
  }
};

/**
 * Supprime une image
 */
const removeImage = async (imageId: number) => {
  if (!confirm('Êtes-vous sûr de vouloir supprimer cette image ?')) {
    return;
  }

  try {
    await deleteImage(imageId);
    console.log(`Image ${imageId} supprimée avec succès`);

    // Supprimer l'image de la liste immédiatement
    images.value = images.value.filter(img => img.id !== imageId);

    // Fermer la modal si c'est l'image affichée
    if (selectedImage.value?.id === imageId) {
      selectedImage.value = null;
    }
  } catch (error: any) {
    console.error('Erreur complète:', error);
    errorMessage.value = `Erreur lors de la suppression: ${error.response?.data || error.message}`;
    // Rafraîchir en cas d'erreur
    await loadImages();
  }
};

/**
 * Ouvre une image en grand
 */
const openImage = (image: Image) => {
  selectedImage.value = image;
};

/**
 * Ferme l'aperçu en grand
 */
const closeImage = () => {
  selectedImage.value = null;
};

onMounted(() => {
  loadImages();
});
</script>

<template>
  <div class="gallery-container">
    <h2>Galerie d'images</h2>

    <!-- Message de chargement -->
    <div v-if="isLoading" class="loading">
      <p>Chargement des images...</p>
    </div>

    <!-- Message d'erreur -->
    <div v-else-if="errorMessage" class="error-message">
      <p>{{ errorMessage }}</p>
      <button @click="loadImages">Réessayer</button>
    </div>

    <!-- Galerie vide -->
    <div v-else-if="images.length === 0" class="empty-gallery">
      <p>Aucune image disponible</p>
    </div>

    <!-- Galerie -->
    <div v-else class="gallery">
      <div v-for="image in images" :key="image.id" class="gallery-item">
        <div class="image-wrapper" @click="openImage(image)">
          <img :src="getImagePath(image.id)" :alt="image.name" />
        </div>
        <div class="image-info">
          <p class="image-name">{{ image.name }}</p>
          <div class="image-actions">
            <button class="btn-delete" @click="removeImage(image.id)">
              Supprimer
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Modal pour afficher l'image en grand -->
    <div v-if="selectedImage" class="modal" @click="closeImage">
      <div class="modal-content" @click.stop>
        <button class="close-btn" @click="closeImage">&times;</button>
        <img :src="getImagePath(selectedImage.id)" :alt="selectedImage.name" />
        <p>{{ selectedImage.name }}</p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.gallery-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

h2 {
  color: #333;
  margin-bottom: 30px;
  text-align: center;
}

.loading,
.error-message,
.empty-gallery {
  text-align: center;
  padding: 40px 20px;
  font-size: 18px;
  color: #666;
}

.error-message {
  background-color: #f8d7da;
  color: #721c24;
  border: 1px solid #f5c6cb;
  border-radius: 4px;
  padding: 20px;
}

.error-message button {
  margin-top: 15px;
  padding: 8px 16px;
  background-color: #721c24;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}

.error-message button:hover {
  background-color: #5a1619;
}

.gallery {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
}

.gallery-item {
  background: white;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transition: transform 0.3s, box-shadow 0.3s;
}

.gallery-item:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.2);
}

.image-wrapper {
  position: relative;
  width: 100%;
  padding-bottom: 100%;
  overflow: hidden;
  cursor: pointer;
  background-color: #f0f0f0;
}

.image-wrapper img {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s;
}

.gallery-item:hover .image-wrapper img {
  transform: scale(1.05);
}

.image-info {
  padding: 15px;
}

.image-name {
  margin: 0 0 10px 0;
  font-weight: bold;
  color: #333;
  word-break: break-word;
  font-size: 14px;
}

.image-actions {
  display: flex;
  gap: 10px;
}

.btn-delete {
  flex: 1;
  padding: 8px 12px;
  background-color: #dc3545;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
  transition: background-color 0.3s;
}

.btn-delete:hover {
  background-color: #c82333;
}

/* Modal */
.modal {
  display: flex;
  position: fixed;
  z-index: 1000;
  left: 0;
  top: 0;
  width: 100%;
  height: 100%;
  background-color: rgba(0, 0, 0, 0.9);
  animation: fadeIn 0.3s ease-in;
  justify-content: center;
  align-items: center;
}

@keyframes fadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

.modal-content {
  position: relative;
  max-width: 90%;
  max-height: 90%;
  background: white;
  border-radius: 8px;
  padding: 20px;
  text-align: center;
  animation: slideIn 0.3s ease-in;
}

@keyframes slideIn {
  from {
    transform: translateY(-50px);
    opacity: 0;
  }
  to {
    transform: translateY(0);
    opacity: 1;
  }
}

.modal-content img {
  max-width: 100%;
  max-height: 70vh;
  object-fit: contain;
  margin-bottom: 15px;
}

.modal-content p {
  margin: 0;
  color: #333;
  font-weight: bold;
}

.close-btn {
  position: absolute;
  top: 10px;
  right: 15px;
  font-size: 28px;
  font-weight: bold;
  color: #333;
  background: none;
  border: none;
  cursor: pointer;
}

.close-btn:hover {
  color: #666;
}

/* Responsive */
@media (max-width: 768px) {
  .gallery {
    grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
    gap: 15px;
  }

  .gallery-container {
    padding: 10px;
  }
}
</style>