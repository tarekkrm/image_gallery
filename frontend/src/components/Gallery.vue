<script setup lang="ts">
import { ref, onMounted, watch } from 'vue';
import { 
  getAllImages, 
  deleteImage, 
  getImagePath, 
  getMetaData, 
  getSimilarImages, // Assuming this is added to your http-api.ts
  type Image, 
  type ImageMetadata 
} from '../http-api';
import ImageCarousel from './ImageCarousel.vue';

// --- TYPES ---
interface SimilarImage {
  id: number;
  score: number;
}

// --- STATE ---
const images = ref<Image[]>([]);
const isLoading = ref(true);
const errorMessage = ref('');
const selectedImage = ref<Image | null>(null);

// Metadata & Similarity Results
const metaData = ref<ImageMetadata | null>(null);
const similarImages = ref<SimilarImage[]>([]);
const isSearchingSimilar = ref(false);

// Settings
const similarityCount = ref(5);
const minScore = ref(0.8); // Note: In Euclidean distance, lower is usually better, adjust logic as needed
const selectedDescriptor = ref('rgb'); // Matching your colleague's Java switch: rgb, hsv, gradient

// --- FUNCTIONS ---

const loadImages = async () => {
  isLoading.value = true;
  errorMessage.value = '';
  try {
    images.value = await getAllImages();
  } catch (error) {
    errorMessage.value = 'Failed to load images from server';
    console.error(error);
  } finally {
    isLoading.value = false;
  }
};

const loadMetaData = async (id: number) => {
  try {
    const data = await getMetaData(id);
    metaData.value = data;
  } catch (error) {
    console.error("Error loading metadata:", error);
  }
};

const loadSimilarImages = async (id: number) => {
  isSearchingSimilar.value = true;
  try {
    // Calling the endpoint 
    const results = await getSimilarImages(id, selectedDescriptor.value, 2);
    similarImages.value = results;
  } catch (error) {
    console.error("Error loading similar images:", error);
    similarImages.value = [];
  } finally {
    isSearchingSimilar.value = false;
  }
};

// --- WATCHERS ---

// Triggered when user selects a new image
watch(() => selectedImage.value?.id, (newId) => {
  if (newId) {
    loadMetaData(newId);
    loadSimilarImages(newId);
  } else {
    metaData.value = null;
    similarImages.value = [];
  }
});

// Auto-refresh similar images when settings change
watch([similarityCount, selectedDescriptor], () => {
  if (selectedImage.value) {
    loadSimilarImages(selectedImage.value.id);
  }
});

// --- ACTIONS ---

const openImage = (image: Image) => {
  selectedImage.value = image;
};

const closeDetail = () => {
  selectedImage.value = null;
};

const removeImage = async (imageId: number) => {
  if (!confirm('Are you sure you want to delete this image?')) return;
  try {
    await deleteImage(imageId);
    images.value = images.value.filter(img => img.id !== imageId);
    if (selectedImage.value?.id === imageId) closeDetail();
  } catch (error: any) {
    errorMessage.value = `Delete error: ${error.message}`;
  }
};

const downloadImage = async (image: Image) => {
  try {
    const response = await fetch(getImagePath(image.id));
    const blob = await response.blob();
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `IMG_${image.name}.jpg`;
    link.click();
    window.URL.revokeObjectURL(url);
  } catch (error) {
    alert('Download failed');
  }
};

onMounted(loadImages);
</script>

<template>
  <div class="gallery-container">
    <h2>Interactive Media Library</h2>

    <div v-if="isLoading" class="status-box">
      <p>Loading images...</p>
    </div>

    <div v-else-if="errorMessage" class="status-box error">
      <p>{{ errorMessage }}</p>
      <button @click="loadImages">Retry</button>
    </div>

    <ImageCarousel 
      v-else-if="!selectedImage && images.length > 0"  
      :images="images"
      @select="openImage"
      @delete="removeImage" 
      @download="downloadImage"
    ></ImageCarousel>

    <div v-else-if="images.length === 0" class="status-box">
      <p>No images found in database.</p>
    </div>

    <div v-else-if="selectedImage" class="detail-view"> 
      
      <div class="header-actions">
        <button @click="closeDetail" class="back-btn">← Back to gallery</button>
      </div>

      <div class="main-detail-content">
        <div class="image-focus">
          <img :src="getImagePath(selectedImage.id)" :alt="selectedImage.name" />
        </div>

        <aside class="side-panel">
          <section class="metadata-info" v-if="metaData">
            <h3>Information</h3>
            <p><strong>Name:</strong> {{ metaData.name }}</p>
            <p><strong>Type:</strong> {{ metaData.type }}</p>
            <p><strong>Resolution:</strong> {{ metaData.size }}</p>
            
            <div class="tags-container" v-if="metaData.keywords && metaData.keywords.length > 0">
              <span v-for="tag in metaData.keywords" :key="tag" class="keyword-tag">
                #{{ tag }}
              </span>
            </div>
          </section>

          <section class="settings">
            <h3>Similarity Search</h3>
            
            <div class="control-group">
              <label>Images to display: <strong>{{ similarityCount }}</strong></label>
              <input type="range" v-model="similarityCount" min="1" max="24" />
            </div>

            <div class="control-group">
              <label>Descriptor Type</label>
              <select v-model="selectedDescriptor">
                <option value="rgb">RGB Histogram</option>
                <option value="hsv">HSV Histogram</option>
                <option value="gradient">Gradient Histogram</option>
              </select>
            </div>
          </section>

          <button class="download-btn" @click="downloadImage(selectedImage)">
            ⬇️ Download Image
          </button>
        </aside>
      </div> 

      <section class="similar-section">
        <h3>Similar Images</h3>
        
        <div v-if="isSearchingSimilar" class="loading-similar">
          Searching for matches...
        </div>

        <div v-else-if="similarImages.length > 0" class="similar-grid">
          <div v-for="sim in similarImages" :key="sim.id" class="similar-card" @click="openImage({id: sim.id, name: 'Similar Image'} as Image)">
            <img :src="getImagePath(sim.id)" alt="Similar" />
            <div class="score-badge">Score: {{ sim.score.toFixed(4) }}</div>
          </div>
        </div>

        <div v-else class="placeholder-box">
          <p>No similar images found with current settings.</p>
        </div>
      </section>

    </div> 
  </div> 
</template>

<style scoped>
.gallery-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
  font-family: 'Inter', system-ui, -apple-system, sans-serif;
}

h2 {
  color: #2d3748;
  text-align: center;
  margin-bottom: 2rem;
}

.status-box {
  text-align: center;
  padding: 60px;
  background: #f7fafc;
  border-radius: 12px;
  color: #718096;
}

.status-box.error {
  background: #fff5f5;
  color: #c53030;
  border: 1px solid #feb2b2;
}

.header-actions {
  margin-bottom: 20px;
}

.back-btn {
  padding: 10px 18px;
  background: #edf2f7;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 600;
  transition: all 0.2s;
}

.back-btn:hover {
  background: #cbd5e0;
  transform: translateX(-4px);
}

.detail-view {
  display: flex;
  flex-direction: column;
  gap: 30px;
  animation: slideUp 0.4s ease-out;
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

.main-detail-content {
  display: flex;
  gap: 30px;
  align-items: flex-start;
}

.image-focus {
  flex: 2;
  background: #1a202c;
  padding: 15px;
  border-radius: 16px;
  display: flex;
  justify-content: center;
  box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1);
}

.image-focus img {
  max-width: 100%;
  max-height: 70vh;
  object-fit: contain;
  border-radius: 8px;
}

.side-panel {
  flex: 1;
  background: white;
  padding: 25px;
  border-radius: 16px;
  border: 1px solid #e2e8f0;
  position: sticky;
  top: 20px;
}

.side-panel h3 {
  margin-bottom: 1rem;
  font-size: 1.25rem;
  border-bottom: 2px solid #edf2f7;
  padding-bottom: 10px;
}

.metadata-info p {
  margin: 10px 0;
  font-size: 0.95rem;
}

.keyword-tag {
  display: inline-block;
  background: #e2e8f0;
  color: #4a5568;
  padding: 2px 8px;
  border-radius: 4px;
  margin-right: 5px;
  margin-top: 5px;
  font-size: 0.85rem;
}

.control-group {
  margin-bottom: 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.control-group label {
  font-size: 0.9rem;
  color: #4a5568;
}

.control-group select {
  padding: 10px;
  border-radius: 8px;
  border: 1px solid #cbd5e0;
}

.download-btn {
  width: 100%;
  padding: 14px;
  background: #38a169;
  color: white;
  border: none;
  border-radius: 10px;
  font-weight: bold;
  cursor: pointer;
  transition: background 0.2s;
}

.download-btn:hover { background: #2f855a; }

.similar-section {
  padding-top: 20px;
  border-top: 2px solid #edf2f7;
}

.similar-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  gap: 20px;
  margin-top: 20px;
}

.similar-card {
  position: relative;
  cursor: pointer;
  border-radius: 8px;
  overflow: hidden;
  transition: transform 0.2s;
}

.similar-card:hover {
  transform: scale(1.05);
}

.similar-card img {
  width: 100%;
  height: 120px;
  object-fit: cover;
}

.score-badge {
  background: rgba(0,0,0,0.7);
  color: white;
  font-size: 0.75rem;
  padding: 2px 5px;
  text-align: center;
}

.placeholder-box, .loading-similar {
  background: #edf2f7;
  padding: 40px;
  border-radius: 12px;
  text-align: center;
  color: #718096;
}

@media (max-width: 1024px) {
  .main-detail-content {
    flex-direction: column;
  }
  .side-panel {
    width: 100%;
    position: static;
  }
}
</style>