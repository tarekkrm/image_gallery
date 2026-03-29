<script setup lang="ts">
import { ref } from 'vue';




// Form data
const username = ref('');
const email = ref('');
const password = ref('');
const confirmPassword = ref('');
const errorMessage = ref('');

const handleRegister = async () => {
  // Basic validation
  if (!username.value || !email.value || !password.value || !confirmPassword.value) {
    errorMessage.value = "All fields are required.";
    return;
  }

  if (password.value !== confirmPassword.value) {
    errorMessage.value = "Passwords do not match.";
    return;
  }

  try {
    // Logic to call your backend API (POST /register or similar)
    console.log("Registering user:", username.value);
    
    // On success, redirect to login
    // router.push('/login');
  } catch (error) {
    errorMessage.value = "An error occurred during registration. Try again.";
  }
};
</script>

<template>
  <div class="register-wrapper">
    <div class="register-card">
      <h2>Create Account</h2>
      <p class="subtitle">Join us to manage your gallery</p>

      <form @submit.prevent="handleRegister">
        <div class="form-group">
          <label for="username">Username</label>
          <input 
            id="username"
            v-model="username" 
            type="text" 
            placeholder="Choose a username"
            required
          />
        </div>

        <div class="form-group">
          <label for="email">Email Address</label>
          <input 
            id="email"
            v-model="email" 
            type="email" 
            placeholder="your@email.com"
            required
          />
        </div>

        <div class="form-group">
          <label for="password">Password</label>
          <input 
            id="password"
            v-model="password" 
            type="password" 
            placeholder="Create a strong password"
            required
          />
        </div>

        <div class="form-group">
          <label for="confirmPassword">Confirm Password</label>
          <input 
            id="confirmPassword"
            v-model="confirmPassword" 
            type="password" 
            placeholder="Repeat your password"
            required
          />
        </div>

        <p v-if="errorMessage" class="error-text">{{ errorMessage }}</p>

        <button type="submit" class="register-btn">Create Account</button>
      </form>

      <div class="login-section">
        <span>Already have an account?</span>
        <router-link to="/login" class="login-link">Sign In</router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.register-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 90vh; /* Slightly taller to accommodate more fields */
  padding: 20px;
}

.register-card {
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
  margin-bottom: 18px;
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
}

.error-text {
  color: #ef4444;
  font-size: 0.8em;
  margin-bottom: 15px;
  text-align: center;
}

.register-btn {
  width: 100%;
  padding: 12px;
  background-color: #646cff;
  color: white;
  border: none;
  border-radius: 6px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
  margin-top: 10px;
}

.register-btn:hover {
  background-color: #535bf2;
}

.login-section {
  margin-top: 25px;
  text-align: center;
  font-size: 0.85em;
}

.login-section span {
  color: #9ca3af;
  margin-right: 5px;
}

.login-link {
  color: #646cff;
  text-decoration: none;
  font-weight: 600;
}

.login-link:hover {
  text-decoration: underline;
}

@media (max-width: 480px) {
  .login-card, .register-card {
    padding: 25px 20px; /* Reduce inner spacing */
  }
  
  .form-group {
    margin-bottom: 15px;
  }
}
</style>