<template>
  <ul class="timeline-list">
    <li v-for="item in items" :key="item.alertCode">
      <div>
        <strong>{{ item.title }}</strong>
        <p>{{ item.priority }} · {{ item.status }}</p>
      </div>
      <span>{{ item.happenedAt }}</span>
    </li>
  </ul>
</template>

<script setup>
defineProps({
  items: {
    type: Array,
    default: () => []
  }
})
</script>
