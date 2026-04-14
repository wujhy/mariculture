<template>
  <section class="panel">
    <div v-if="title || subtitle" class="panel-header">
      <div class="panel-title-row">
        <h3>{{ title }}</h3>
        <span v-if="subtitle" class="info-tip" tabindex="0" :aria-label="subtitle">
          <span class="info-tip__icon">?</span>
          <span class="info-tip__bubble">{{ subtitle }}</span>
        </span>
      </div>
    </div>
    <slot />
  </section>
</template>

<script setup>
defineProps({
  title: String,
  subtitle: String
})
</script>

<style scoped>
.panel-title-row {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.info-tip {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  border-radius: 999px;
  border: 1px solid rgba(132, 217, 202, 0.28);
  background: rgba(132, 217, 202, 0.1);
  color: #c7f4ea;
  cursor: help;
}

.info-tip:focus-visible {
  outline: 2px solid rgba(132, 217, 202, 0.4);
  outline-offset: 2px;
}

.info-tip__icon {
  font-size: 12px;
  font-weight: 700;
  line-height: 1;
}

.info-tip__bubble {
  position: absolute;
  top: calc(100% + 10px);
  right: 0;
  z-index: 4;
  display: none;
  width: max-content;
  max-width: min(320px, 60vw);
  padding: 10px 12px;
  border: 1px solid rgba(132, 217, 202, 0.18);
  border-radius: 12px;
  background: rgba(7, 21, 29, 0.96);
  color: rgba(246, 244, 239, 0.82);
  font-size: 12px;
  line-height: 1.5;
  white-space: normal;
  box-shadow: 0 14px 28px rgba(0, 0, 0, 0.2);
}

.info-tip:hover .info-tip__bubble,
.info-tip:focus-visible .info-tip__bubble {
  display: block;
}
</style>
