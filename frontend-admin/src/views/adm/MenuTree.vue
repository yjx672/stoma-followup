<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h2 class="page-title">菜单与权限</h2>
        <p class="page-desc">系统菜单树按登录角色动态返回；菜单类型为目录（DIR）或页面（MENU），页面节点绑定前端组件路径与权限编码。</p>
      </div>
      <el-button @click="load">刷新</el-button>
    </div>
    <div class="page-card block">
      <el-input v-model.trim="keyword" placeholder="搜索菜单名称 / 权限编码" clearable style="width:260px;margin-bottom:12px" />
      <el-table :data="filtered" v-loading="loading" row-key="id" border default-expand-all :tree-props="{ children: 'children' }" :indent="18">
        <el-table-column prop="menuName" label="菜单名称" min-width="200"><template #default="{ row }"><span :class="{ 'dir-node': row.menuType === 'DIR' }">{{ row.menuName }}</span></template></el-table-column>
        <el-table-column prop="menuType" label="类型" width="85"><template #default="{ row }"><el-tag :type="row.menuType === 'DIR' ? 'warning' : 'primary'" size="small">{{ row.menuType === 'DIR' ? '目录' : '页面' }}</el-tag></template></el-table-column>
        <el-table-column prop="routePath" label="路由" width="170" />
        <el-table-column prop="component" label="组件路径" min-width="200" />
        <el-table-column prop="permCode" label="权限编码" min-width="170" />
        <el-table-column prop="sortOrder" label="排序" width="70" />
        <el-table-column prop="visible" label="可见" width="70"><template #default="{ row }">{{ row.visible === 0 ? '隐藏' : '显示' }}</template></el-table-column>
        <template #empty><div class="empty-hint">暂无菜单数据</div></template>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import request from '../../utils/request'

const loading = ref(false), tree = ref([]), keyword = ref('')
function filterTree(nodes, kw) {
  if (!kw) return nodes
  const lower = kw.toLowerCase()
  const walk = (list) => list.map((n) => {
    const children = Array.isArray(n.children) ? walk(n.children) : []
    const hit = [n.menuName, n.permCode, n.routePath, n.component].some((v) => v && String(v).toLowerCase().includes(lower))
    return hit || children.length ? { ...n, children } : null
  }).filter(Boolean)
  return walk(nodes)
}
const filtered = computed(() => filterTree(tree.value, keyword.value.trim()))
async function load() {
  loading.value = true
  try {
    const data = await request.get('/adm/menus/tree')
    tree.value = Array.isArray(data) ? data : data?.records || []
  } catch { /* ignore */ } finally { loading.value = false }
}
onMounted(load)
</script>

<style scoped>
.block { padding: 18px 20px; }
.dir-node { font-weight: 700; color: #111827; }
</style>