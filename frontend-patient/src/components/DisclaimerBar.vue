<template>
  <div class="disclaimer-bar" :class="{ 'above-tab': aboveTab }" role="note" aria-label="免责声明">
    <span class="disclaimer-icon">!</span>
    <p>本系统仅用于造口术后健康管理与随访，不替代医生诊疗。如出现剧烈腹痛、大出血、晕厥等急症，请立即就医或拨打 120。</p>
  </div>
</template>

<script setup>
defineProps({ aboveTab: { type: Boolean, default: false } })
</script>