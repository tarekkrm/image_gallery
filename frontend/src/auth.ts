import axios from "axios";
import { computed, ref } from "vue";
import {
  getCurrentSessionUser,
  logoutUser,
  type AuthenticatedUser,
} from "./http-api";

/**
 * Reactive reference containing the currently authenticated user, when any.
 */
export const currentUser = ref<AuthenticatedUser | null>(null);

/**
 * Reactive boolean indicating whether a user session is currently active in the UI.
 */
export const isAuthenticated = computed(() => currentUser.value !== null);

let sessionRestorePromise: Promise<AuthenticatedUser | null> | null = null;

/**
 * Replaces the current authenticated user stored in the frontend state.
 *
 * @param user authenticated user to store, or {@code null} when signed out
 */
export function setCurrentUser(user: AuthenticatedUser | null) {
  currentUser.value = user;
}

/**
 * Restores the current user from the backend session, deduplicating concurrent calls.
 *
 * @returns authenticated user restored from the server, or {@code null} when no session exists
 */
export async function restoreSessionUser(): Promise<AuthenticatedUser | null> {
  if (sessionRestorePromise) {
    return sessionRestorePromise;
  }

  sessionRestorePromise = (async () => {
    try {
      const user = await getCurrentSessionUser();
      currentUser.value = user;
      return user;
    } catch (error: unknown) {
      if (!axios.isAxiosError(error) || error.response?.status !== 401) {
        console.error("Error restoring the current session:", error);
      }
      currentUser.value = null;
      return null;
    } finally {
      sessionRestorePromise = null;
    }
  })();

  return sessionRestorePromise;
}

/**
 * Logs out the current user and clears the local authentication state.
 *
 * @returns promise resolved once logout cleanup has completed
 */
export async function logoutCurrentUser(): Promise<void> {
  try {
    await logoutUser();
  } finally {
    currentUser.value = null;
  }
}
