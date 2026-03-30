<script setup lang="ts">
import { ref, computed } from 'vue';
import { useRouter } from 'vue-router';
import axios from 'axios';

const router = useRouter();

// --- Form fields ---
const username = ref('');
const email = ref('');
const password = ref('');
const confirmPassword = ref('');

interface StrengthLevel {
  label: string;
  color: string;
  width: string;
}
// --- UI state ---
const errorMessage = ref('');
const isSubmitting = ref(false);

/**
 * Individual criteria status.
 */
const passwordRequirements = computed(() => {
  const p = password.value;
  return [
    { label: '12+ characters', met: p.length >= 12 },
    { label: 'Uppercase letter', met: /[A-Z]/.test(p) },
    { label: 'Number', met: /[0-9]/.test(p) },
    { label: 'Special character', met: /[^A-Za-z0-9]/.test(p) }
  ];
});

/**
 * Calculates a strength score from 0 to 4 based on security criteria.
 */

 const passwordStrength = computed(() => {return passwordRequirements.value.filter(req => req.met).length;
});
// --- UI state for password visibility ---
const showPassword = ref(false);
const showConfirmPassword = ref(false);

const togglePassword = () => {
  showPassword.value = !showPassword.value;
};

const toggleConfirmPassword = () => {
  showConfirmPassword.value = !showConfirmPassword.value;
};
/**
 * Returns a label and color class based on the score.
 */
const strengthMeta = computed<StrengthLevel>(() => {
  const defaultLevel: StrengthLevel = { label: 'Too short', color: 'bg-danger', width: '20%' };

  const scores: StrengthLevel[] = [
    defaultLevel,                                               // Score 0
    { label: 'Weak', color: 'bg-danger', width: '25%' },        // Score 1
    { label: 'Fair', color: 'bg-warning', width: '50%' },       // Score 2
    { label: 'Good', color: 'bg-warning', width: '75%' },       // Score 3
    { label: 'Strong', color: 'bg-success', width: '100%' }     // Score 4
  ];

  // Use nullish coalescing to ensure a StrengthLevel is ALWAYS returned
  return scores[passwordStrength.value] ?? defaultLevel;
});


/**
 * Validates the registration form locally before sending it to the backend.
 *
 * @returns {@code true} when the form can be submitted
 */
const validate = (): boolean => {
  if (!username.value || !email.value || !password.value || !confirmPassword.value) {
    errorMessage.value = 'All fields are required.';
    return false;
  }

  if (password.value !== confirmPassword.value) {
    errorMessage.value = 'Passwords do not match.';
    return false;
  }

  // Basic email format sanity check
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  if (!emailRegex.test(email.value)) {
    errorMessage.value = 'Please enter a valid email address.';
    return false;
  }
  if (passwordStrength.value < 3) {
    errorMessage.value = 'Your password is too weak. Please follow the security guidelines.';
    return false;
  }

  return true;
};

/**
 * Submits the registration form and redirects the user to the login page on success.
 */
const handleRegister = async () => {
  errorMessage.value = '';

  // Abort early if client-side validation fails (avoids an unnecessary request)
  if (!validate()) return;

  isSubmitting.value = true;

  try {
    // POST /register — the server expects username, email and password.
    // A 201 Created response means the account was successfully created.
    await axios.post('/register', {
      username: username.value,
      email: email.value,
      password: password.value,
    });

    // Account created — redirect the user to the login page.
    router.push('/login');

  } catch (error: any) {
    // Map HTTP status codes returned by the server to user-friendly messages.
    const status = error.response?.status;

    if (status === 400) {
      // The server rejected the payload (missing or malformed fields).
      errorMessage.value = 'Invalid or incomplete information. Please check your inputs.';
    } else if (status === 409) {
      // A user already exists with the same username or email.
      errorMessage.value = 'An account already exists with this username or email.';
    } else {
      // Unexpected error (network issue, 5xx, etc.).
      errorMessage.value = 'An unexpected error occurred. Please try again later.';
    }
  } finally {
    isSubmitting.value = false;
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
            :disabled="isSubmitting"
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
            :disabled="isSubmitting"
            required
          />
        </div>

        <div class="form-group">
          <label for="password">Password</label>
          <div class="input-container">
            <input
              id="password"
              v-model="password"
              :type="showPassword ? 'text' : 'password'"
              placeholder="Create a strong password"
              :disabled="isSubmitting"
              required
            />
            <button type="button" class="toggle-btn" @click="togglePassword">
              {{ showPassword ? '👁️' : '🙈' }}
            </button>
          </div>
          
          <div v-if="password" class="strength-meter">
            <div class="meter-bar">
              <div 
                class="meter-progress" 
                :class="strengthMeta.color"
                :style="{ width: strengthMeta.width }"
              ></div>
            </div>
            <span class="meter-label">{{ strengthMeta.label }}</span>
              <div class="password-checklist">
                <div 
                  v-for="req in passwordRequirements" 
                  :key="req.label"
                  :class="['requirement', { 'is-met': req.met }]"
                >
                <span class="bullet">{{ req.met ? '●' : '○' }}</span>
                  {{ req.label }}
              </div>
            </div>
          </div>
        </div>

        <div class="form-group">
          <label for="confirmPassword">Confirm Password</label>
          <div class="input-container">
            <input
              id="confirmPassword"
              v-model="confirmPassword"
              :type="showConfirmPassword ? 'text' : 'password'"
              placeholder="Repeat your password"
              :disabled="isSubmitting"
              required
            />
            <button type="button" class="toggle-btn" @click="toggleConfirmPassword">
              {{ showConfirmPassword ? '👁️' : '🙈' }}
            </button>
          </div>
        </div>

        <p v-if="errorMessage" class="error-text" role="alert">{{ errorMessage }}</p>

        <button type="submit" class="register-btn" :disabled="isSubmitting">
          {{ isSubmitting ? 'Creating account…' : 'Create Account' }}
        </button>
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
  min-height: 90vh;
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
  transition: border-color 0.2s, opacity 0.2s;
}

input:focus {
  outline: none;
  border-color: #646cff;
}

/* Dim inputs while the request is in flight */
input:disabled {
  opacity: 0.5;
  cursor: not-allowed;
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
  transition: background 0.2s, opacity 0.2s;
  margin-top: 10px;
}

.register-btn:hover:not(:disabled) {
  background-color: #535bf2;
}

/* Visually indicate the button is busy */
.register-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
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
  .register-card {
    padding: 25px 20px;
  }

  .form-group {
    margin-bottom: 15px;
  }
}
.strength-meter {
  margin-top: 8px;
}

.meter-bar {
  height: 4px;
  background: #374151; /* Dark background for the empty bar */
  border-radius: 2px;
  overflow: hidden;
}

.meter-progress {
  height: 100%;
  transition: width 0.3s ease, background-color 0.3s ease;
}

.meter-label {
  display: block;
  font-size: 0.75em;
  margin-top: 4px;
  text-align: right;
  color: #9ca3af;
}

/* Color states */
.bg-danger { background-color: #ef4444; }  /* Red */
.bg-warning { background-color: #f59e0b; } /* Orange/Yellow */
.bg-success { background-color: #10b981; } /* Green */

.input-container {
  position: relative;
  display: flex;
  align-items: center;
}

.input-container input {
  padding-right: 45px; /* On laisse de la place pour l'icône à droite */
}

.toggle-btn {
  position: absolute;
  right: 12px;
  background: none;
  border: none;
  cursor: pointer;
  font-size: 1.2em;
  padding: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  transition: transform 0.1s ease;
}

.toggle-btn:hover {
  transform: scale(1.1);
}

.toggle-btn:focus {
  outline: none;
}

.password-checklist {
  margin-top: 12px;
  display: grid;
  grid-template-columns: 1fr 1fr; /* Affiche sur deux colonnes pour gagner de la place */
  gap: 8px;
}

.requirement {
  font-size: 0.7em;
  color: #9ca3af; /* Gris si non rempli */
  transition: color 0.3s ease;
}

.requirement.is-met {
  color: #10b981; /* Vert quand c'est OK */
}

.bullet {
  margin-right: 4px;
}
</style>