<script setup lang="ts">
import axios from "axios";
import { ref } from "vue";
import { useRouter } from "vue-router";
import { uploadImage } from "../http-api";

const router = useRouter();

const file = ref<File | null>(null);
const uploadMessage = ref("");
const isLoading = ref(false);

/**
 * Stores the file selected by the user in the upload form state.
 *
 * @param event file input change event emitted by the browser
 */
const handleFileUpload = (event: Event) => {
  const target = event.target as HTMLInputElement;
  if (target.files && target.files.length > 0) {
    const selectedFile = target.files[0];
    if (selectedFile) {
      file.value = selectedFile;
    }
  }
};

/**
 * Uploads the currently selected file and resets the form state on success.
 */
const submitFile = async () => {
  if (!file.value) {
    console.log("Please select a file");
    return;
  }

  isLoading.value = true;
  uploadMessage.value = "";

  try {
    await uploadImage(file.value);
    uploadMessage.value = "✓ Upload successful!";
    file.value = null;
    const fileInput = document.querySelector(
      'input[type="file"]',
    ) as HTMLInputElement;
    if (fileInput) fileInput.value = "";
  } catch (error: unknown) {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      uploadMessage.value = "✗ Please sign in to upload images.";
      await router.push("/login?redirect=/upload");
    } else {
      uploadMessage.value = "✗ Erreur lors de l'upload";
      console.error("Error:", error);
    }
  } finally {
    isLoading.value = false;
  }
};
</script>

<template>
  <div class="container">
    <div>
      <h2>Upload une image</h2>
      <hr />
      <label
        >Fichier
        <input type="file" @change="handleFileUpload" />
      </label>
      <br />
      <button @click="submitFile()" :disabled="isLoading">
        {{ isLoading ? "Upload..." : "Submit" }}
      </button>
      <p
        v-if="uploadMessage"
        :class="uploadMessage.includes('✓') ? 'success' : 'error'"
      >
        {{ uploadMessage }}
      </p>
    </div>
  </div>
</template>

<style scoped>
.container {
  max-width: 500px;
  margin: 20px auto;
  padding: 20px;
}

h2 {
  color: #333;
}

label {
  display: block;
  margin: 15px 0;
  font-weight: bold;
}

input[type="file"] {
  padding: 8px;
}

button {
  padding: 10px 20px;
  background-color: #007bff;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}

button:hover:not(:disabled) {
  background-color: #0056b3;
}

button:disabled {
  background-color: #ccc;
  cursor: not-allowed;
}

.success {
  color: green;
  margin-top: 15px;
}

.error {
  color: red;
  margin-top: 15px;
}
</style>
