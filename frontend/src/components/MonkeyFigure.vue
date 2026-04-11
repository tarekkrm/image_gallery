<script setup lang="ts">
/**
 * Reusable monkey SVG illustration.
 * pose: 'sit' | 'hang' | 'jump' | 'walk' | 'wave'
 */
withDefaults(
  defineProps<{
    pose?: "sit" | "hang" | "jump" | "walk" | "wave";
    size?: number;
    color?: string;
    opacity?: number;
  }>(),
  {
    pose: "sit",
    size: 60,
    color: "currentColor",
    opacity: 1,
  },
);
</script>

<template>
  <!-- ── Sitting pose ── -->
  <svg
    v-if="pose === 'sit'"
    :width="size"
    :height="size * 1.25"
    viewBox="0 0 80 100"
    xmlns="http://www.w3.org/2000/svg"
    :fill="color"
    :opacity="opacity"
    aria-hidden="true"
    focusable="false"
  >
    <!-- Tail -->
    <path
      d="M54 82 C64 88 70 78 66 68 C63 61 56 63 59 70"
      fill="none"
      :stroke="color"
      stroke-width="4.5"
      stroke-linecap="round"
    />
    <!-- Body -->
    <ellipse cx="38" cy="78" rx="17" ry="19" />
    <!-- Left arm down -->
    <path
      d="M23 66 C16 74 12 85 14 93"
      fill="none"
      :stroke="color"
      stroke-width="6.5"
      stroke-linecap="round"
    />
    <!-- Right arm down -->
    <path
      d="M53 66 C60 74 64 85 62 93"
      fill="none"
      :stroke="color"
      stroke-width="6.5"
      stroke-linecap="round"
    />
    <!-- Left ear -->
    <circle cx="12" cy="30" r="9" />
    <!-- Right ear -->
    <circle cx="68" cy="30" r="9" />
    <!-- Head -->
    <circle cx="40" cy="30" r="23" />
    <!-- Muzzle -->
    <ellipse cx="40" cy="36" rx="13" ry="11" fill-opacity="0.13" fill="white" />
    <!-- Eyes -->
    <circle cx="32" cy="25" r="4" fill="white" />
    <circle cx="48" cy="25" r="4" fill="white" />
    <!-- Pupils -->
    <circle cx="33" cy="26" r="2.2" :fill="color" />
    <circle cx="49" cy="26" r="2.2" :fill="color" />
    <!-- Nostrils -->
    <circle cx="37" cy="33" r="1.2" fill-opacity="0.2" fill="white" />
    <circle cx="43" cy="33" r="1.2" fill-opacity="0.2" fill="white" />
  </svg>

  <!-- ── Hanging pose ── -->
  <svg
    v-else-if="pose === 'hang'"
    :width="size"
    :height="size * 1.6"
    viewBox="0 0 80 128"
    xmlns="http://www.w3.org/2000/svg"
    :fill="color"
    :opacity="opacity"
    aria-hidden="true"
    focusable="false"
  >
    <!-- Arms up, gripping -->
    <path
      d="M22 18 C14 10 8 4 10 0"
      fill="none"
      :stroke="color"
      stroke-width="6.5"
      stroke-linecap="round"
    />
    <path
      d="M58 18 C66 10 72 4 70 0"
      fill="none"
      :stroke="color"
      stroke-width="6.5"
      stroke-linecap="round"
    />
    <!-- Left ear -->
    <circle cx="14" cy="34" r="9" />
    <!-- Right ear -->
    <circle cx="66" cy="34" r="9" />
    <!-- Head -->
    <circle cx="40" cy="34" r="23" />
    <!-- Muzzle -->
    <ellipse cx="40" cy="40" rx="13" ry="11" fill-opacity="0.13" fill="white" />
    <!-- Eyes -->
    <circle cx="32" cy="29" r="4" fill="white" />
    <circle cx="48" cy="29" r="4" fill="white" />
    <circle cx="33" cy="30" r="2.2" :fill="color" />
    <circle cx="49" cy="30" r="2.2" :fill="color" />
    <!-- Body hanging -->
    <ellipse cx="40" cy="80" rx="16" ry="22" />
    <!-- Tail -->
    <path
      d="M53 88 C64 96 68 86 62 76 C60 70 54 72 56 78"
      fill="none"
      :stroke="color"
      stroke-width="4.5"
      stroke-linecap="round"
    />
    <!-- Legs -->
    <path
      d="M30 98 C24 110 22 120 26 126"
      fill="none"
      :stroke="color"
      stroke-width="6"
      stroke-linecap="round"
    />
    <path
      d="M50 98 C56 110 58 120 54 126"
      fill="none"
      :stroke="color"
      stroke-width="6"
      stroke-linecap="round"
    />
  </svg>

  <!-- ── Jumping pose ── -->
  <svg
    v-else-if="pose === 'jump'"
    :width="size"
    :height="size * 1.3"
    viewBox="0 0 90 117"
    xmlns="http://www.w3.org/2000/svg"
    :fill="color"
    :opacity="opacity"
    aria-hidden="true"
    focusable="false"
  >
    <!-- Left arm raised wide -->
    <path
      d="M22 56 C12 44 4 34 6 22"
      fill="none"
      :stroke="color"
      stroke-width="6.5"
      stroke-linecap="round"
    />
    <!-- Right arm raised wide -->
    <path
      d="M64 56 C74 44 82 34 80 22"
      fill="none"
      :stroke="color"
      stroke-width="6.5"
      stroke-linecap="round"
    />
    <!-- Left ear -->
    <circle cx="14" cy="32" r="9" />
    <!-- Right ear -->
    <circle cx="70" cy="32" r="9" />
    <!-- Head -->
    <circle cx="42" cy="32" r="23" />
    <!-- Muzzle -->
    <ellipse cx="42" cy="38" rx="13" ry="11" fill-opacity="0.13" fill="white" />
    <!-- Eyes (wide, excited) -->
    <circle cx="34" cy="27" r="4.5" fill="white" />
    <circle cx="50" cy="27" r="4.5" fill="white" />
    <circle cx="35" cy="28" r="2.5" :fill="color" />
    <circle cx="51" cy="28" r="2.5" :fill="color" />
    <!-- Body -->
    <ellipse cx="42" cy="80" rx="16" ry="20" />
    <!-- Tail -->
    <path
      d="M55 86 C68 94 72 82 64 72 C62 66 56 68 58 74"
      fill="none"
      :stroke="color"
      stroke-width="4.5"
      stroke-linecap="round"
    />
    <!-- Legs bent up (jumping) -->
    <path
      d="M32 96 C26 102 18 108 14 116"
      fill="none"
      :stroke="color"
      stroke-width="7"
      stroke-linecap="round"
    />
    <path
      d="M52 96 C58 102 66 108 70 116"
      fill="none"
      :stroke="color"
      stroke-width="7"
      stroke-linecap="round"
    />
  </svg>

  <!-- ── Walking pose ── -->
  <svg
    v-else-if="pose === 'walk'"
    :width="size * 1.1"
    :height="size"
    viewBox="0 0 99 80"
    xmlns="http://www.w3.org/2000/svg"
    :fill="color"
    :opacity="opacity"
    aria-hidden="true"
    focusable="false"
  >
    <!-- Tail back -->
    <path
      d="M76 54 C88 50 92 38 84 32 C78 28 74 34 80 38"
      fill="none"
      :stroke="color"
      stroke-width="4.5"
      stroke-linecap="round"
    />
    <!-- Body leaned forward -->
    <ellipse cx="54" cy="52" rx="18" ry="14" transform="rotate(-15 54 52)" />
    <!-- Head -->
    <circle cx="30" cy="28" r="22" />
    <!-- Left ear -->
    <circle cx="10" cy="28" r="9" />
    <!-- Right ear -->
    <circle cx="50" cy="26" r="9" />
    <!-- Muzzle -->
    <ellipse cx="30" cy="33" rx="12" ry="10" fill-opacity="0.13" fill="white" />
    <!-- Eyes -->
    <circle cx="23" cy="23" r="3.8" fill="white" />
    <circle cx="37" cy="22" r="3.8" fill="white" />
    <circle cx="24" cy="24" r="2" :fill="color" />
    <circle cx="38" cy="23" r="2" :fill="color" />
    <!-- Front arm forward -->
    <path
      d="M44 44 C52 52 60 60 66 68"
      fill="none"
      :stroke="color"
      stroke-width="6.5"
      stroke-linecap="round"
    />
    <!-- Back arm back -->
    <path
      d="M42 58 C36 66 32 74 30 80"
      fill="none"
      :stroke="color"
      stroke-width="6.5"
      stroke-linecap="round"
    />
    <!-- Front leg forward -->
    <path
      d="M62 60 C68 68 72 76 72 80"
      fill="none"
      :stroke="color"
      stroke-width="6.5"
      stroke-linecap="round"
    />
    <!-- Back leg back -->
    <path
      d="M46 64 C42 72 40 78 38 80"
      fill="none"
      :stroke="color"
      stroke-width="6.5"
      stroke-linecap="round"
    />
  </svg>

  <!-- ── Wave pose ── -->
  <svg
    v-else-if="pose === 'wave'"
    :width="size"
    :height="size * 1.25"
    viewBox="0 0 80 100"
    xmlns="http://www.w3.org/2000/svg"
    :fill="color"
    :opacity="opacity"
    aria-hidden="true"
    focusable="false"
  >
    <!-- Tail -->
    <path
      d="M54 82 C64 88 70 78 66 68 C63 61 56 63 59 70"
      fill="none"
      :stroke="color"
      stroke-width="4.5"
      stroke-linecap="round"
    />
    <!-- Body -->
    <ellipse cx="38" cy="78" rx="17" ry="19" />
    <!-- Left arm down -->
    <path
      d="M23 66 C16 74 12 85 14 93"
      fill="none"
      :stroke="color"
      stroke-width="6.5"
      stroke-linecap="round"
    />
    <!-- Right arm raised (waving) -->
    <path
      d="M53 62 C60 50 68 40 72 30"
      fill="none"
      :stroke="color"
      stroke-width="6.5"
      stroke-linecap="round"
    />
    <!-- Hand at tip of wave arm -->
    <circle cx="72" cy="26" r="5" />
    <!-- Left ear -->
    <circle cx="12" cy="30" r="9" />
    <!-- Right ear -->
    <circle cx="68" cy="30" r="9" />
    <!-- Head -->
    <circle cx="40" cy="30" r="23" />
    <!-- Muzzle -->
    <ellipse cx="40" cy="36" rx="13" ry="11" fill-opacity="0.13" fill="white" />
    <!-- Eyes -->
    <circle cx="32" cy="25" r="4" fill="white" />
    <circle cx="48" cy="25" r="4" fill="white" />
    <circle cx="33" cy="26" r="2.2" :fill="color" />
    <circle cx="49" cy="26" r="2.2" :fill="color" />
  </svg>
</template>
