<script setup lang="ts">
import axios from "axios";
import { ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { setCurrentUser } from "../auth";
import { loginUser } from "../http-api";
import { useMonkeyParty } from "./useMonkeyParty";
import MonkeyFigure from "./MonkeyFigure.vue";

const router = useRouter();
const route = useRoute();
const submitRef = ref<HTMLElement | null>(null);
const { spawnMonkeys } = useMonkeyParty();

const username = ref("");
const password = ref("");
const errorMessage = ref("");
const isSubmitting = ref(false);

const handleLogin = async () => {
  if (!username.value || !password.value) {
    errorMessage.value = "Please fill in all fields.";
    return;
  }
  errorMessage.value = "";
  isSubmitting.value = true;
  try {
    const user = await loginUser(username.value, password.value);
    setCurrentUser(user);
    if (submitRef.value) spawnMonkeys(submitRef.value, 7);
    const target =
      typeof route.query.redirect === "string"
        ? route.query.redirect
        : "/profile";
    setTimeout(() => router.push(target), 380);
  } catch (error: unknown) {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      errorMessage.value = "Invalid credentials. Please try again.";
    } else {
      errorMessage.value = "Unable to sign in right now.";
    }
  } finally {
    isSubmitting.value = false;
  }
};
</script>

<template>
  <div class="auth-page">
    <!-- Left illustration panel -->
    <div class="auth-illustration" aria-hidden="true">
      <div class="illus-inner">
        <div class="illus-label">MonkeyClat</div>
        <div class="illus-monkey">
          <MonkeyFigure
            pose="hang"
            :size="140"
            color="var(--ink)"
            :opacity="0.9"
          />
        </div>
        <div class="illus-tagline">Image Laboratory</div>
      </div>
    </div>

    <!-- Right form panel -->
    <div class="auth-form-panel">
      <div class="auth-form-inner">
        <div class="form-header">
          <h2>Sign In</h2>
          <p>Access the collection</p>
        </div>

        <form @submit.prevent="handleLogin" class="form">
          <div class="field">
            <label for="username">Username</label>
            <input
              id="username"
              v-model="username"
              type="text"
              placeholder="Enter your username"
              autocomplete="username"
              required
            />
          </div>

          <div class="field">
            <label for="password">Password</label>
            <input
              id="password"
              v-model="password"
              type="password"
              placeholder="Enter your password"
              autocomplete="current-password"
              required
            />
          </div>

          <p v-if="errorMessage" class="error-msg" role="alert">
            {{ errorMessage }}
          </p>

          <button
            ref="submitRef"
            type="submit"
            class="btn-submit"
            :disabled="isSubmitting"
          >
            <span v-if="isSubmitting" class="spinner"></span>
            {{ isSubmitting ? "Signing in…" : "Sign In" }}
          </button>
        </form>

        <div class="form-footer">
          <span>No account?</span>
          <router-link to="/register">Create one</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  display: grid;
  grid-template-columns: 1fr 1fr;
  min-height: calc(100vh - 200px);
  border: 1px solid var(--rule);
  border-radius: var(--r-xl);
  overflow: hidden;
  animation: emerge 0.3s ease;
  background: var(--white);
}

/* Illustration panel */
.auth-illustration {
  background: var(--ink);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px;
  position: relative;
  overflow: hidden;
}

.illus-inner {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 20px;
  text-align: center;
}

.illus-label {
  font-size: 0.7rem;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: rgba(240, 235, 224, 0.5);
}

.illus-monkey {
  animation: monkey-float 6s ease-in-out infinite;
}

.illus-tagline {
  font-size: 0.7rem;
  font-weight: 600;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: rgba(240, 235, 224, 0.35);
}

/* Form panel */
.auth-form-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px;
}

.auth-form-inner {
  width: 100%;
  max-width: 340px;
}

.form-header {
  margin-bottom: 32px;
}

h2 {
  font-size: 1.8rem;
  font-weight: 700;
  letter-spacing: -0.03em;
  color: var(--ink);
  margin-bottom: 6px;
}

p {
  font-size: 0.88rem;
  color: var(--ink-3);
}

/* Form */
.form {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

label {
  font-size: 0.76rem;
  font-weight: 700;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: var(--ink-2);
}

input {
  width: 100%;
  padding: 11px 14px;
  background: var(--paper);
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
  color: var(--ink);
  font-size: 0.9rem;
  transition:
    border-color 0.18s,
    box-shadow 0.18s;
  outline: none;
}

input::placeholder {
  color: var(--ink-4);
}
input:focus {
  border-color: var(--ink);
  box-shadow: 0 0 0 3px var(--amber-3);
}

.error-msg {
  font-size: 0.82rem;
  color: var(--danger);
  background: var(--danger-2);
  border: 1px solid rgba(168, 50, 40, 0.18);
  border-radius: var(--r-sm);
  padding: 10px 13px;
}

.btn-submit {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  padding: 13px;
  background: var(--ink);
  color: var(--paper);
  border: none;
  border-radius: var(--r-sm);
  font-size: 0.88rem;
  font-weight: 700;
  letter-spacing: 0.03em;
  text-transform: uppercase;
  cursor: pointer;
  transition:
    opacity 0.18s,
    transform 0.15s;
  margin-top: 4px;
}
.btn-submit:hover:not(:disabled) {
  opacity: 0.82;
  transform: translateY(-1px);
}
.btn-submit:disabled {
  opacity: 0.4;
  cursor: not-allowed;
  transform: none;
}

.spinner {
  width: 13px;
  height: 13px;
  border: 2px solid rgba(240, 235, 224, 0.3);
  border-top-color: var(--paper);
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
  flex-shrink: 0;
}

.form-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  margin-top: 24px;
  font-size: 0.84rem;
  color: var(--ink-3);
}
.form-footer a {
  color: var(--amber);
  font-weight: 600;
}
.form-footer a:hover {
  opacity: 0.7;
}

@media (max-width: 720px) {
  .auth-page {
    grid-template-columns: 1fr;
  }
  .auth-illustration {
    display: none;
  }
  .auth-form-panel {
    padding: 32px 20px;
  }
}
</style>
