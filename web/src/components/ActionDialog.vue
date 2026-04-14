<template>
  <teleport to="body">
    <div v-if="open" class="dialog-backdrop" @click.self="$emit('close')">
      <section class="dialog-card" role="dialog" aria-modal="true" :aria-label="title">
        <header class="dialog-header">
          <div>
            <h3>{{ title }}</h3>
            <p v-if="description">{{ description }}</p>
          </div>
          <button class="dialog-close" type="button" aria-label="关闭" @click="$emit('close')">×</button>
        </header>
        <div class="dialog-body">
          <slot />
        </div>
      </section>
    </div>
  </teleport>
</template>

<script setup>
defineProps({
  open: Boolean,
  title: String,
  description: String
})

defineEmits(['close'])
</script>

<style scoped>
.dialog-backdrop {
  position: fixed;
  inset: 0;
  z-index: 20;
  display: grid;
  place-items: center;
  padding: 24px;
  background: rgba(3, 10, 15, 0.64);
  backdrop-filter: blur(10px);
}

.dialog-card {
  width: min(760px, 100%);
  max-height: min(84vh, 920px);
  overflow: auto;
  padding: 22px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 24px;
  background: rgba(7, 21, 29, 0.96);
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.28);
}

.dialog-header {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  margin-bottom: 18px;
}

.dialog-header h3 {
  margin: 0;
  font-size: 22px;
}

.dialog-header p {
  margin: 8px 0 0;
  color: rgba(246, 244, 239, 0.7);
}

.dialog-close {
  width: 34px;
  height: 34px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.04);
  color: #f6f4ef;
  font-size: 20px;
  line-height: 1;
  cursor: pointer;
}

.dialog-body {
  display: grid;
  gap: 14px;
}

@media (max-width: 640px) {
  .dialog-backdrop {
    padding: 16px;
  }

  .dialog-card {
    padding: 18px;
    border-radius: 20px;
  }
}
</style>
