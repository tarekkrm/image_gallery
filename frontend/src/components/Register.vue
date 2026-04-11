<script setup lang="ts">
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import axios from 'axios';
import { useMonkeyParty } from './useMonkeyParty';
import MonkeyFigure from './MonkeyFigure.vue';

const router = useRouter();
const submitRef = ref<HTMLElement | null>(null);
const { spawnCelebration } = useMonkeyParty();

const username       = ref('');
const email          = ref('');
const password       = ref('');
const confirmPassword = ref('');
const errorMessage   = ref('');
const isSubmitting   = ref(false);

const validate = (): boolean => {
  if (!username.value || !email.value || !password.value || !confirmPassword.value) {
    errorMessage.value = 'All fields are required.'; return false;
  }
  if (password.value !== confirmPassword.value) {
    errorMessage.value = 'Passwords do not match.'; return false;
  }
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.value)) {
    errorMessage.value = 'Please enter a valid email address.'; return false;
  }
  return true;
};

const handleRegister = async () => {
  errorMessage.value = '';
  if (!validate()) return;
  isSubmitting.value = true;
  try {
    await axios.post('/register', { username: username.value, email: email.value, password: password.value });
    spawnCelebration(12);
    setTimeout(() => router.push('/login'), 500);
  } catch (error: any) {
    const s = error.response?.status;
    if (s === 400) errorMessage.value = 'Invalid or incomplete information.';
    else if (s === 409) errorMessage.value = 'Username or email already exists.';
    else errorMessage.value = 'An unexpected error occurred.';
  } finally {
    isSubmitting.value = false;
  }
};
</script>

<template>
  <div class="auth-page">

    <div class="auth-illustration" aria-hidden="true">
      <div class="illus-inner">
        <div class="illus-label">MonkeyClat</div>
        <div class="illus-monkey">
          <MonkeyFigure pose="jump" :size="140" color="var(--ink)" :opacity="0.9" />
        </div>
        <div class="illus-tagline">Join the Collection</div>
      </div>
    </div>

    <div class="auth-form-panel">
      <div class="auth-form-inner">

        <div class="form-header">
          <h2>Create Account</h2>
          <p>Join the MonkeyClat laboratory</p>
        </div>

        <form @submit.prevent="handleRegister" class="form">

          <div class="field">
            <label for="username">Username</label>
            <input id="username" v-model="username" type="text"
              placeholder="Choose a username" :disabled="isSubmitting" required />
          </div>

          <div class="field">
            <label for="email">Email</label>
            <input id="email" v-model="email" type="email"
              placeholder="your@email.com" :disabled="isSubmitting" required />
          </div>

          <div class="fields-row">
            <div class="field">
              <label for="password">Password</label>
              <input id="password" v-model="password" type="password"
                placeholder="••••••••" :disabled="isSubmitting" required />
            </div>
            <div class="field">
              <label for="confirm">Confirm</label>
              <input id="confirm" v-model="confirmPassword" type="password"
                placeholder="••••••••" :disabled="isSubmitting" required />
            </div>
          </div>

          <p v-if="errorMessage" class="error-msg" role="alert">{{ errorMessage }}</p>

          <button ref="submitRef" type="submit" class="btn-submit" :disabled="isSubmitting">
            <span v-if="isSubmitting" class="spinner"></span>
            {{ isSubmitting ? 'Creating account…' : 'Create Account' }}
          </button>

        </form>

        <div class="form-footer">
          <span>Have an account?</span>
          <router-link to="/login">Sign In</router-link>
        </div>

      </div>
    </div>

  </div>
</template>

<style scoped>
.auth-page {
  display: grid; grid-template-columns: 1fr 1fr;
  min-height: calc(100vh - 200px);
  border: 1px solid var(--rule);
  border-radius: var(--r-xl);
  overflow: hidden;
  animation: emerge 0.3s ease;
  background: var(--white);
}

.auth-illustration {
  background: var(--amber);
  display: flex; align-items: center; justify-content: center;
  padding: 48px; position: relative; overflow: hidden;
}

.illus-inner { display: flex; flex-direction: column; align-items: center; gap: 20px; text-align: center; }

.illus-label {
  font-size: 0.7rem; font-weight: 700; letter-spacing: 0.14em;
  text-transform: uppercase; color: rgba(26, 23, 20, 0.5);
}

.illus-monkey { animation: monkey-bounce 4s ease-in-out infinite; }

.illus-tagline {
  font-size: 0.7rem; font-weight: 600; letter-spacing: 0.08em;
  text-transform: uppercase; color: rgba(26, 23, 20, 0.4);
}

.auth-form-panel {
  display: flex; align-items: center; justify-content: center; padding: 48px;
}

.auth-form-inner { width: 100%; max-width: 360px; }

.form-header { margin-bottom: 28px; }

h2 {
  font-size: 1.8rem; font-weight: 700; letter-spacing: -0.03em;
  color: var(--ink); margin-bottom: 6px;
}

p { font-size: 0.88rem; color: var(--ink-3); }

.form { display: flex; flex-direction: column; gap: 16px; }

.fields-row { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }

.field { display: flex; flex-direction: column; gap: 7px; }

label {
  font-size: 0.76rem; font-weight: 700;
  letter-spacing: 0.04em; text-transform: uppercase; color: var(--ink-2);
}

input {
  width: 100%; padding: 11px 14px;
  background: var(--paper);
  border: 1px solid var(--rule-2);
  border-radius: var(--r-sm);
  color: var(--ink); font-size: 0.88rem;
  transition: border-color 0.18s, box-shadow 0.18s; outline: none;
}
input::placeholder { color: var(--ink-4); }
input:focus { border-color: var(--ink); box-shadow: 0 0 0 3px var(--amber-3); }
input:disabled { opacity: 0.5; cursor: not-allowed; }

.error-msg {
  font-size: 0.82rem; color: var(--danger);
  background: var(--danger-2);
  border: 1px solid rgba(168, 50, 40, 0.18);
  border-radius: var(--r-sm); padding: 10px 13px;
}

.btn-submit {
  display: flex; align-items: center; justify-content: center; gap: 8px;
  width: 100%; padding: 13px;
  background: var(--ink); color: var(--paper);
  border: none; border-radius: var(--r-sm);
  font-size: 0.88rem; font-weight: 700;
  letter-spacing: 0.03em; text-transform: uppercase;
  cursor: pointer; transition: opacity 0.18s, transform 0.15s; margin-top: 4px;
}
.btn-submit:hover:not(:disabled) { opacity: 0.82; transform: translateY(-1px); }
.btn-submit:disabled { opacity: 0.4; cursor: not-allowed; transform: none; }

.spinner {
  width: 13px; height: 13px;
  border: 2px solid rgba(240,235,224,0.3); border-top-color: var(--paper);
  border-radius: 50%; animation: spin 0.7s linear infinite; flex-shrink: 0;
}

.form-footer {
  display: flex; align-items: center; justify-content: center; gap: 6px;
  margin-top: 22px; font-size: 0.84rem; color: var(--ink-3);
}
.form-footer a { color: var(--amber); font-weight: 600; }

@media (max-width: 720px) {
  .auth-page { grid-template-columns: 1fr; }
  .auth-illustration { display: none; }
  .auth-form-panel { padding: 32px 20px; }
  .fields-row { grid-template-columns: 1fr; }
}
</style>