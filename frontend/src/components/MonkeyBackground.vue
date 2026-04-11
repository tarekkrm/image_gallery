<script setup lang="ts">
/**
 * Atmospheric background layer.
 * Renders slow-moving monkey silhouettes at very low opacity —
 * like watermarks on quality paper. Fixed position, pointer-events: none.
 */
import MonkeyFigure from "./MonkeyFigure.vue";
</script>

<template>
  <div class="bg-layer" aria-hidden="true">
    <!-- Hanging from top-left — slow swing -->
    <div class="bg-monkey hang-1">
      <MonkeyFigure
        pose="hang"
        :size="72"
        color="var(--ink)"
        :opacity="0.055"
      />
    </div>

    <!-- Hanging from top-right — swing offset -->
    <div class="bg-monkey hang-2">
      <MonkeyFigure pose="hang" :size="54" color="var(--ink)" :opacity="0.04" />
    </div>

    <!-- Floating mid-left -->
    <div class="bg-monkey float-1">
      <MonkeyFigure pose="sit" :size="88" color="var(--ink)" :opacity="0.045" />
    </div>

    <!-- Floating mid-right -->
    <div class="bg-monkey float-2">
      <MonkeyFigure
        pose="wave"
        :size="64"
        color="var(--ink)"
        :opacity="0.038"
      />
    </div>

    <!-- Walker — drifts slowly across the bottom -->
    <div class="bg-monkey walker-1">
      <MonkeyFigure
        pose="walk"
        :size="58"
        color="var(--ink)"
        :opacity="0.048"
      />
    </div>

    <!-- Jumper — mid-screen, slow bounce -->
    <div class="bg-monkey jumper-1">
      <MonkeyFigure
        pose="jump"
        :size="52"
        color="var(--amber)"
        :opacity="0.06"
      />
    </div>

    <!-- Small sit — bottom left -->
    <div class="bg-monkey small-sit">
      <MonkeyFigure pose="sit" :size="44" color="var(--ink)" :opacity="0.035" />
    </div>
  </div>
</template>

<style scoped>
.bg-layer {
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  overflow: hidden;
  user-select: none;
}

/* Shared */
.bg-monkey {
  position: absolute;
}

/* ── Hanging monkeys (top) ── */
.hang-1 {
  top: -8px;
  left: 8%;
  animation: monkey-hang 8s ease-in-out infinite;
  transform-origin: top center;
}

.hang-2 {
  top: -6px;
  right: 12%;
  animation: monkey-hang 11s ease-in-out infinite 3s;
  transform-origin: top center;
}

/* ── Floating mid-screen ── */
.float-1 {
  top: 30%;
  left: 2%;
  animation: monkey-float 9s ease-in-out infinite 1.5s;
}

.float-2 {
  top: 45%;
  right: 3%;
  animation: monkey-float 12s ease-in-out infinite 4s;
}

/* ── Walker ── */
.walker-1 {
  bottom: 6%;
  left: 0;
  animation: monkey-drift-right 40s linear infinite 2s;
}

/* ── Bouncer ── */
.jumper-1 {
  bottom: 12%;
  left: 55%;
  animation: monkey-bounce 5s cubic-bezier(0.36, 0.07, 0.19, 0.97) infinite 6s;
}

/* ── Static small sit ── */
.small-sit {
  bottom: 4%;
  left: 72%;
  animation: monkey-float 14s ease-in-out infinite 8s;
}
</style>
