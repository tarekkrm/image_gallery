<script setup lang="ts">
import { ref, onMounted, watch, computed } from 'vue';
import { 
  getAllImages, 
  deleteImage, 
  getImagePath, 
  getMetaData, 
  getSimilarImages, 
  getAllKeywords, 
  addKeyword,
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

// Search Settings
const similarityCount = ref(5);
const selectedDescriptor = ref('rgb'); 

// Keywords State
const allKeywords = ref<string[]>([]);
const newKeyword = ref('');
const keywordError = ref('');
const keywordSuccess = ref('');
const showSuggestions = ref(false);

// --- COMPUTED ---
// Filtre la liste globale des mots-clés pour l'autocomplétion
const filteredKeywords = computed(() => {
  if (!newKeyword.value.trim()) return allKeywords.value;
  return allKeywords.value.filter(kw =>
    kw.toLowerCase().includes(newKeyword.value.toLowerCase())
  );
});

// --- FUNCTIONS ---

const loadImages = async () => {
  isLoading.value = true;
  errorMessage.value = '';
  try {
    images.value = await getAllImages();
  } catch (error) {
    errorMessage.value = 'Failed to load images from server';
  } finally {
    isLoading.value = false;
  }
};

const loadKeywords = async () => {
  try {
    allKeywords.value = await getAllKeywords();
  } catch (error) {
    console.error('Error loading keywords:', error);
  }
};

const loadMetaData = async (id: number) => {
  try {
    metaData.value = await getMetaData(id);
  } catch (error) {
    console.error("Error loading metadata:", error);
  }
};

const loadSimilarImages = async (id: number) => {
  isSearchingSimilar.value = true;
  try {
    const results = await getSimilarImages(id, selectedDescriptor.value, similarityCount.value);
    similarImages.value = results;
  } catch (error) {
    similarImages.value = [];
  } finally {
    isSearchingSimilar.value = false;
  }
};

// --- ACTIONS ---

const openImage = (image: Image) => {
  selectedImage.value = image;
};

const closeDetail = () => {
  selectedImage.value = null;
};

const submitAddKeyword = async () => {
  if (!newKeyword.value.trim() || !selectedImage.value) return;
  
  keywordError.value = '';
  keywordSuccess.value = '';

  try {
    await addKeyword(selectedImage.value.id, newKeyword.value.trim());
    
    // Mise à jour locale immédiate pour l'UI
    if (metaData.value && !metaData.value.keywords.includes(newKeyword.value.trim())) {
      metaData.value.keywords.push(newKeyword.value.trim());
    }
    
    // Ajout à la liste globale si nouveau
    if (!allKeywords.value.includes(newKeyword.value.trim())) {
      allKeywords.value.push(newKeyword.value.trim());
    }

    keywordSuccess.value = `Added!`;
    newKeyword.value = '';
    setTimeout(() => { keywordSuccess.value = ''; }, 3000);
  } catch (error: any) {
    keywordError.value = "Error adding keyword";
  }
};

const selectKeyword = (kw: string) => {
  newKeyword.value = kw;
  showSuggestions.value = false;
};

const hideSuggestions = () => {
  setTimeout(() => { showSuggestions.value = false; }, 200);
};

const removeImage = async (imageId: number) => {
  if (!confirm('Are you sure?')) return;
  try {
    await deleteImage(imageId);
    images.value = images.value.filter(img => img.id !== imageId);
    if (selectedImage.value?.id === imageId) closeDetail();
  } catch (error) { console.error(error); }
};

const downloadImage = async (image: Image) => {
  const response = await fetch(getImagePath(image.id));
  const blob = await response.blob();
  const url = window.URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = `IMG_${image.name}.jpg`;
  link.click();
};

// --- WATCHERS ---
watch(() => selectedImage.value?.id, (newId) => {
  if (newId) {
    loadMetaData(newId);
    loadSimilarImages(newId);
  }
});

watch([similarityCount, selectedDescriptor], () => {
  if (selectedImage.value) loadSimilarImages(selectedImage.value.id);
});

onMounted(() => {
  loadImages();
  loadKeywords();
});
</script>

<template>
  <div class="gallery-container">
    <h2>Interactive Media Library</h2>

    <div v-if="isLoading" class="status-box">
      <p>Loading collection...</p>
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
      <p>No images in database.</p>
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
            <p><strong>Resolution:</strong> {{ metaData.size }}</p>
            
            <div class="tags-container">
              <span v-for="tag in metaData.keywords" :key="tag" class="keyword-tag">
                #{{ tag }}
              </span>
            </div>

            <div class="add-keyword-area">
              <div class="input-wrapper">
                <input
                  v-model="newKeyword"
                  type="text"
                  placeholder="Add keyword..."
                  @keyup.enter="submitAddKeyword"
                  @focus="showSuggestions = true"
                  @blur="hideSuggestions"
                />
                <ul v-if="showSuggestions && filteredKeywords.length > 0" class="suggestions-list">
                  <li v-for="kw in filteredKeywords" :key="kw" @mousedown="selectKeyword(kw)">
                    {{ kw }}
                  </li>
                </ul>
              </div>
              <button class="add-btn" @click="submitAddKeyword">Add</button>
            </div>
            <p v-if="keywordSuccess" class="kw-success">{{ keywordSuccess }}</p>
          </section>

          <hr class="separator" />

          <section class="settings">
            <h3>Similarity Search</h3>
            <div class="control-group">
              <label>Display: <strong>{{ similarityCount }}</strong> images</label>
              <input type="range" v-model="similarityCount" min="1" max="24" />
            </div>
            <div class="control-group">
              <label>Algorithm</label>
              <select v-model="selectedDescriptor">
                <option value="rgb">RGB Histogram</option>
                <option value="hsv">HSV Histogram</option>
                <option value="gradient">Gradient</option>
              </select>
            </div>
          </section>

          <button class="download-btn" @click="downloadImage(selectedImage)">
            ⬇️ Download Original
          </button>
        </aside>
      </div> 

      <section class="similar-section">
        <h3>Similar Results</h3>
        <div v-if="isSearchingSimilar" class="loading-similar">Finding matches...</div>
        <div v-else class="similar-grid">
          <div v-for="sim in similarImages" :key="sim.id" class="similar-card" @click="openImage({id: sim.id, name: 'Similar'} as Image)">
            <img :src="getImagePath(sim.id)" alt="Similar" />
            <div class="score-badge">Score: {{ sim.score.toFixed(4) }}</div>
          </div>
        </div>
      </section>
    </div> 
  </div> 
</template>

<style scoped>
.gallery-container { max-width: 1400px; margin: 0 auto; padding: 20px; font-family: 'Inter', sans-serif; }
.detail-view { display: flex; flex-direction: column; gap: 30px; animation: slideUp 0.4s ease-out; }
.main-detail-content { display: flex; gap: 30px; align-items: flex-start; }

/* Image Display */
.image-focus { flex: 2; background: #1a202c; padding: 15px; border-radius: 16px; display: flex; justify-content: center; }
.image-focus img { max-width: 100%; max-height: 70vh; object-fit: contain; border-radius: 8px; }

/* Side Panel */
.side-panel { flex: 1; background: white; padding: 25px; border-radius: 16px; border: 1px solid #e2e8f0; position: sticky; top: 20px; }
.separator { margin: 20px 0; border: none; border-top: 1px solid #edf2f7; }

/* Keywords UI */
.tags-container { display: flex; flex-wrap: wrap; gap: 6px; margin: 15px 0; }
.keyword-tag { background: #e0e7ff; color: #3730a3; padding: 4px 10px; border-radius: 12px; font-size: 13px; font-weight: 600; }
.add-keyword-area { display: flex; gap: 8px; margin-top: 10px; }
.input-wrapper { position: relative; flex: 1; }
.input-wrapper input { width: 100%; padding: 8px; border: 1px solid #cbd5e0; border-radius: 6px; }
.suggestions-list { position: absolute; bottom: 100%; left: 0; right: 0; background: white; border: 1px solid #cbd5e0; border-radius: 6px; z-index: 100; max-height: 120px; overflow-y: auto; box-shadow: 0 -4px 6px -1px rgba(0,0,0,0.1); }
.suggestions-list li { padding: 8px; cursor: pointer; }
.suggestions-list li:hover { background: #f0f4ff; }
.add-btn { background: #6366f1; color: white; border: none; padding: 8px 15px; border-radius: 6px; cursor: pointer; }

/* Similar Grid */
.similar-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(160px, 1fr)); gap: 20px; margin-top: 20px; }
.similar-card { cursor: pointer; border-radius: 8px; overflow: hidden; position: relative; transition: transform 0.2s; }
.similar-card img { width: 100%; height: 120px; object-fit: cover; }
.score-badge { position: absolute; bottom: 0; width: 100%; background: rgba(0,0,0,0.7); color: white; font-size: 10px; text-align: center; padding: 3px; }

/* Utils */
.back-btn { padding: 10px 18px; background: #f1f5f9; border: none; border-radius: 8px; cursor: pointer; font-weight: bold; }
.control-group { margin-bottom: 15px; display: flex; flex-direction: column; gap: 5px; }
.download-btn { width: 100%; margin-top: 15px; padding: 14px; background: #10b981; color: white; border: none; border-radius: 10px; font-weight: bold; cursor: pointer; }
.status-box { text-align: center; padding: 60px; background: #f8fafc; border-radius: 12px; }
.kw-success { color: #10b981; font-size: 12px; margin-top: 5px; }

@media (max-width: 1024px) { .main-detail-content { flex-direction: column; } }
</style>