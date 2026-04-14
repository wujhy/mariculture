<template>
  <article class="stat-card">
    <p class="stat-label">{{ label }}</p>
    <strong class="stat-value">{{ value }}</strong>
    <span class="stat-note">{{ note }}</span>
  </article>
</template>

<script setup>
defineProps({
  label: String,
  value: [String, Number],
  note: String
})
</script>
