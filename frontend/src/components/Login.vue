<script setup lang="ts">
import axios from "axios";
import { ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { setCurrentUser } from "../auth";
import { loginUser } from "../http-api";

const router = useRouter();
const route = useRoute();

const username = ref("");
const password = ref("");
const errorMessage = ref("");
const isSubmitting = ref(false);

/**
 * Submits the login form, persists the authenticated user locally, and redirects on success.
 */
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

    const redirectTarget =
      typeof route.query.redirect === "string" ? route.query.redirect : "/profile";
    await router.push(redirectTarget);
  } catch (error: unknown) {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      errorMessage.value = "Invalid credentials. Please try again.";
    } else {
      errorMessage.value = "Unable to sign in right now.";
      console.error("Login error:", error);
    }
  } finally {
    isSubmitting.value = false;
  }
};
</script>

<template>
  <div class="login-wrapper">
    <div class="login-card">
      <h2>Welcome Back</h2>
      <p class="subtitle">Please enter your details</p>

      <form @submit.prevent="handleLogin">
        <div class="form-group">
          <label for="username">Username</label>
          <input 
            id="username"
            v-model="username" 
            type="text" 
            placeholder="Enter your username"
            required
          />
        </div>

        <div class="form-group">
          <label for="password">Password</label>
          <input 
            id="password"
            v-model="password" 
            type="password" 
            placeholder="••••••••"
            required
          />
        </div>

        <p v-if="errorMessage" class="error-text">{{ errorMessage }}</p>

        <button type="submit" class="login-btn" :disabled="isSubmitting">
          {{ isSubmitting ? "Signing in..." : "Sign In" }}
        </button>
      </form>

      <div class="register-section">
        <span>Don't have an account?</span>
        <router-link to="/register" class="register-link">Create one now</router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 80vh;
  padding: 20px;
}

.login-card {
  background: rgba(255, 255, 255, 0.05);
  padding: 40px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  width: 100%;
  max-width: 400px;
  box-shadow: 0 10px 25px rgba(0, 0, 0, 0.2);
}

h2 {
  margin: 0 0 8px;
  text-align: center;
  color: #fff;
}

.subtitle {
  text-align: center;
  color: #9ca3af;
  margin-bottom: 30px;
  font-size: 0.9em;
}

.form-group {
  margin-bottom: 20px;
  text-align: left;
}

label {
  display: block;
  margin-bottom: 8px;
  font-size: 0.85em;
  color: #d1d5db;
}

input {
  width: 100%;
  padding: 12px;
  border-radius: 6px;
  border: 1px solid #4b5563;
  background: #1f2937;
  color: white;
  box-sizing: border-box;
}

input:focus {
  outline: none;
  border-color: #646cff;
  ring: 2px solid #646cff;
}

.error-text {
  color: #ef4444;
  font-size: 0.8em;
  margin-bottom: 15px;
  text-align: center;
}

.login-btn {
  width: 100%;
  padding: 12px;
  background-color: #646cff;
  color: white;
  border: none;
  border-radius: 6px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
}

.login-btn:hover {
  background-color: #535bf2;
}

.login-btn:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.register-section {
  margin-top: 25px;
  text-align: center;
  font-size: 0.85em;
}

.register-section span {
  color: #9ca3af;
  margin-right: 5px;
}

.register-link {
  color: #646cff;
  text-decoration: none;
  font-weight: 600;
}

.register-link:hover {
  text-decoration: underline;
}
</style>
