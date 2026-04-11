<script setup lang="ts">
import { ref } from "vue";
import { addImageComment } from "../http-api";

const props = defineProps<{
  imageId: number | string;
}>();

const emit = defineEmits<{
  (e: "comment-added"): void;
}>();

const content = ref("");
const isSubmitting = ref(false);
const message = ref({ text: "", type: "" });

const submitComment = async () => {
  if (!content.value.trim()) return;

  isSubmitting.value = true;
  message.value = { text: "", type: "" };

  try {
    await addImageComment(Number(props.imageId), content.value.trim());

    message.value = { text: "Comment posted!", type: "success" };
    content.value = "";
    emit("comment-added");

  } catch (error: any) {
    if (error.response?.status === 401) {
      message.value = { text: "Please log in to comment.", type: "error" };
    } else if (error.response?.status === 400) {
      message.value = {
        text: error.response?.data || "Your comment could not be posted.",
        type: "error",
      };
    } else {
      message.value = { text: "Failed to post comment.", type: "error" };
    }
  } finally {
    isSubmitting.value = false;
  }
};
</script>

<template>
  <div class="comment-form">
    <h4>Add a comment</h4>
    <form @submit.prevent="submitComment">
      <textarea
        v-model="content"
        placeholder="Write your comment here..."
        :disabled="isSubmitting"
        required
      ></textarea>
      
      <div class="footer">
        <span :class="['status-msg', message.type]" v-if="message.text">
          {{ message.text }}
        </span>
        <button type="submit" :disabled="isSubmitting || !content.trim()">
          {{ isSubmitting ? 'Posting...' : 'Post Comment' }}
        </button>
      </div>
    </form>
  </div>
</template>

<style scoped>
.comment-form {
  margin-top: 20px;
  padding: 15px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 8px;
}

textarea {
  width: 100%;
  min-height: 80px;
  padding: 10px;
  background: #1f2937;
  border: 1px solid #4b5563;
  color: white;
  border-radius: 6px;
  resize: vertical;
  margin-bottom: 10px;
}

.footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

button {
  padding: 8px 16px;
  background: #646cff;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-weight: 600;
}

button:disabled {
  opacity: 0.5;
}

.status-msg { font-size: 0.85em; }
.success { color: #10b981; }
.error { color: #ef4444; }
</style>
