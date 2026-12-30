<template>
  <template v-if="visibleChildren.length">
    <el-sub-menu :index="String(item.id)">
      <template #title><span class="dir-dot"></span><span>{{ item.menuName }}</span></template>
      <SidebarItem v-for="child in visibleChildren" :key="child.id" :item="child" />
    </el-sub-menu>
  </template>
  <el-menu-item v-else-if="item.menuType === 'MENU' && item.routePath" :index="item.routePath">
    <span>{{ item.menuName }}</span>
  </el-menu-item>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({ item: { type: Object, required: true } })
const visibleChildren = computed(() => {
  const c = props.item.children
  return Array.isArray(c) ? c.filter((x) => x && x.menuType) : []
})
</script>

<style scoped>
.dir-dot { width: 6px; height: 6px; border-radius: 50%; background: currentColor; opacity: .55; margin-right: 8px; display: inline-block; }
.el-menu-item span { margin-left: 0; }
</style>