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
          {{ isSubmitting ? "Posting..." : "Post Comment" }}
        </button>
      </div>
    </form>
  </div>
</template>

<style scoped>
.comment-form {
  margin-top: 10px;
}

.comment-form h4 {
  font-size: 0.64rem;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-4);
  margin-bottom: 8px;
}

textarea {
  width: 100%;
  min-height: 72px;
  padding: 9px 12px;
  background: var(--paper);
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
  color: var(--ink);
  font-family: inherit;
  font-size: 0.82rem;
  line-height: 1.45;
  resize: vertical;
  outline: none;
  transition: border-color 0.18s;
}

textarea::placeholder {
  color: var(--ink-4);
}
textarea:focus {
  border-color: var(--ink);
}
textarea:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-top: 6px;
}

button {
  padding: 7px 14px;
  background: var(--ink);
  color: var(--paper);
  border: none;
  border-radius: var(--r-sm);
  font-size: 0.76rem;
  font-weight: 700;
  letter-spacing: 0.03em;
  text-transform: uppercase;
  font-family: inherit;
  cursor: pointer;
  transition: opacity 0.18s;
}

button:hover:not(:disabled) {
  opacity: 0.8;
}
button:disabled {
  opacity: 0.35;
  cursor: not-allowed;
}

.status-msg {
  font-size: 0.76rem;
}
.success {
  color: var(--ok);
}
.error {
  color: var(--danger);
}
</style>
