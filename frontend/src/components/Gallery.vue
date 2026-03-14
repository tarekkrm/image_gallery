<script setup lang="ts">
import { ref, onMounted, computed  } from 'vue';
import { getAllImages, deleteImage, getImagePath, getAllKeywords, addKeyword, type Image } from '../http-api';
import ImageCarousel from './ImageCarousel.vue';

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
 * CLIENT-SIDE DOWNLOAD LOGIC
 * Fetches the image as a blob to force the browser's "Save As" behavior
 */
const downloadImage = async (image: Image) => {
  try {
    const imageUrl = getImagePath(image.id);
    
    // Fetch the image as a Blob
    const response = await fetch(imageUrl);
    if (!response.ok) throw new Error('Network response was not ok');
    const blob = await response.blob();
    
    // Create a temporary object URL
    const url = window.URL.createObjectURL(blob);
    
    // Create a hidden <a> element
    const link = document.createElement('a');
    link.style.display = 'none';
    link.href = url;
    
    // Format a nice filename (e.g., "IMG_cat.jpg")
    const extension = image.name.includes('.') ? '' : '.jpg'; // Fallback extension if missing
    link.download = `IMG_${image.name}${extension}`;
    
    // Trigger download and cleanup
    document.body.appendChild(link);
    link.click();
    
    // Small delay to ensure the download starts before revoking the URL
    setTimeout(() => {
      document.body.removeChild(link);
      window.URL.revokeObjectURL(url);
    }, 100);
    
  } catch (error) {
    console.error('Erreur lors du téléchargement de l\'image:', error);
    alert('Impossible de télécharger l\'image.');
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

// Keywords
const allKeywords = ref<string[]>([]);
const newKeyword = ref('');
const keywordError = ref('');
const keywordSuccess = ref('');
const showSuggestions = ref(false);

const filteredKeywords = computed(() => {
  if (!newKeyword.value.trim()) return allKeywords.value;
  return allKeywords.value.filter(kw =>
    kw.toLowerCase().includes(newKeyword.value.toLowerCase())
  );
});

const selectKeyword = (kw: string) => {
  newKeyword.value = kw;
  showSuggestions.value = false;
};

const loadKeywords = async () => {
  try {
    allKeywords.value = await getAllKeywords();
  } catch (error) {
    console.error('Error charging keywords:', error);
  }
};

const submitAddKeyword = async () => {
  keywordError.value = '';
  keywordSuccess.value = '';
  if (!newKeyword.value.trim()) {
    keywordError.value = 'Keyword cannot be empty';
    setTimeout(() => { keywordError.value = ''; }, 5000);
    return;
  }
  try {
    await addKeyword(selectedImage.value!.id, newKeyword.value.trim());
    if (!selectedImage.value!.keywords.includes(newKeyword.value.trim())) {
      selectedImage.value!.keywords.push(newKeyword.value.trim());
    }
    keywordSuccess.value = `Keyword "${newKeyword.value.trim()}" added successfully!`;
    newKeyword.value = '';
    setTimeout(() => { keywordError.value = ''; }, 5000);
  } catch (error: any) {
    keywordError.value = `Error: ${error.response?.data || error.message}`;
    setTimeout(() => { keywordError.value = ''; }, 5000);
  }
};

const hideSuggestions = () => {
  setTimeout(() => { showSuggestions.value = false; }, 200);
};

onMounted(() => {
  loadImages();
  loadKeywords();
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

    <ImageCarousel 
      v-else  
      :images="images"
      @select="openImage"
      @delete="removeImage" 
      @download="downloadImage"
    />

    <!-- Modal pour afficher l'image en grand -->
    <div v-if="selectedImage" class="modal" @click="closeImage">
      <div class="modal-content" @click.stop>
        <button class="close-btn" @click="closeImage">&times;</button>
        <img :src="getImagePath(selectedImage.id)" :alt="selectedImage.name" />
        <p>{{ selectedImage.name }}</p>
        <button class="modal-download-btn" @click="downloadImage(selectedImage)">
          ⬇️ Download image
        </button>

        <!-- Keywords section -->
        <div class="keywords-section">
          <h4>Keywords</h4>
          <div class="keywords-list">
            <span v-if="selectedImage.keywords.length === 0" class="no-keywords">
              No keywords
            </span>
            <span v-for="kw in selectedImage.keywords" :key="kw" class="keyword-tag">
              {{ kw }}
            </span>
          </div>
          <div class="add-keyword-form">
            <div class="input-wrapper">
              <input
                v-model="newKeyword"
                type="text"
                placeholder="Add a keyword..."
                @keyup.enter="submitAddKeyword"
                @focus="showSuggestions = true"
                @blur="hideSuggestions"              />
              <ul v-if="showSuggestions && filteredKeywords.length > 0" class="suggestions-list">
                <li v-for="kw in filteredKeywords" :key="kw" @mousedown="selectKeyword(kw)">
                  {{ kw }}
                </li>
              </ul>
            </div>
            <button @click="submitAddKeyword">Add</button>
          </div>
          <p v-if="keywordError" class="kw-error">{{ keywordError }}</p>
          <p v-if="keywordSuccess" class="kw-success">{{ keywordSuccess }}</p>
        </div>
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
  overflow-y: auto; /*scroll*/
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

.modal-download-btn {
  margin-top: 15px;
  padding: 10px 20px;
  background-color: var(--primary-color, #4CAF50);
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 16px;
  cursor: pointer;
  font-weight: bold;
  transition: transform 0.2s, background-color 0.2s;
}

.modal-download-btn:hover {
  background-color: #45a049;
  transform: translateY(-2px);
}

.keywords-section {
  margin-top: 15px;
  text-align: left;
  border-top: 1px solid #eee;
  padding-top: 15px;
}

.keywords-section h4 {
  margin: 0 0 10px 0;
  color: #333;
}

.keywords-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
  min-height: 30px;
}

.keyword-tag {
  background-color: #e0e7ff;
  color: #3730a3;
  padding: 4px 10px;
  border-radius: 12px;
  font-size: 13px;
}

.no-keywords {
  color: #999;
  font-size: 13px;
}

.add-keyword-form {
  display: flex;
  gap: 8px;
}

.input-wrapper {
  position: relative;
  flex: 1;
}

.input-wrapper input {
  width: 100%;
  padding: 8px;
  border: 1px solid #ccc;
  border-radius: 4px;
  font-size: 14px;
  box-sizing: border-box;
}

.suggestions-list {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  background: white;
  border: 1px solid #ccc;
  border-radius: 4px;
  list-style: none;
  margin: 0;
  padding: 0;
  z-index: 100;
  max-height: 150px;
  overflow-y: auto;
}

.suggestions-list li {
  padding: 8px 12px;
  cursor: pointer;
  color: #333;
  font-size: 14px;
}

.suggestions-list li:hover {
  background-color: #e0e7ff;
  color: #3730a3;
}

.add-keyword-form button {
  padding: 8px 16px;
  background-color: #646cff;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}

.add-keyword-form button:hover {
  background-color: #535bf2;
}

.kw-error {
  color: #dc3545;
  font-size: 13px;
  margin-top: 8px;
}

.kw-success {
  color: #28a745;
  font-size: 13px;
  margin-top: 8px;
}

.add-keyword-form input::-webkit-calendar-picker-indicator {
  display: none;
}
</style>