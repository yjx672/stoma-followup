<template>
  <div class="layout">
    <aside class="sidebar" :class="{ collapsed }">
      <div class="brand" @click="go('/workbench')">
        <div class="brand-mark">愈</div>
        <div v-show="!collapsed" class="brand-text">
          <strong>造口随访管理端</strong>
          <span>重医附一院 · 胃肠外科</span>
        </div>
      </div>
      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="route.path"
          :collapse="collapsed"
          :collapse-transition="false"
          router
          background-color="transparent"
          text-color="#c9d6e8"
          active-text-color="#ffffff"
        >
          <SidebarItem v-for="m in menus" :key="m.id" :item="m" />
        </el-menu>
      </el-scrollbar>
      <div class="sidebar-foot" v-show="!collapsed">造口术后随访系统 · v1.0</div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="topbar-left">
          <button class="fold-btn" @click="collapsed = !collapsed">{{ collapsed ? '☰' : '⇤' }}</button>
          <div>
            <div class="crumb">{{ currentTitle }}</div>
            <div class="sub">{{ todayText }}</div>
          </div>
        </div>
        <div class="topbar-right">
          <el-tag effect="plain" round>{{ auth.roleLabel }}</el-tag>
          <el-dropdown @command="onMenu">
            <span class="user-chip">
              <span class="avatar">{{ avatarText }}</span>
              <span class="uname">{{ auth.user?.displayName || auth.user?.realName || auth.user?.username || '用户' }}</span>
              <span class="caret">▾</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="pwd">修改密码</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>
      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" :key="route.fullPath" />
          </transition>
        </router-view>
      </main>
    </div>

    <el-dialog v-model="pwdVisible" title="修改密码" width="460px">
      <el-form :model="pwdForm" label-width="96px">
        <el-form-item label="原密码"><el-input v-model="pwdForm.oldPassword" type="password" show-password /></el-form-item>
        <el-form-item label="新密码"><el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="至少8位，含字母和数字" /></el-form-item>
        <el-form-item label="确认新密码"><el-input v-model="pwdForm.confirm" type="password" show-password /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdVisible = false">取消</el-button>
        <el-button type="primary" :loading="pwdLoading" @click="changePwd">确认修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import { menuRoutes } from '../router'
import SidebarItem from './SidebarItem.vue'
import request from '../utils/request'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const collapsed = ref(false)

const fallbackMenus = computed(() => {
  const dirs = []
  const map = {}
  menuRoutes.forEach((r) => {
    const parts = r.path.split('/')
    if (parts.length === 1) dirs.push({ id: r.name, menuType: 'MENU', menuName: r.title, routePath: '/' + r.path, children: [] })
    else {
      const key = parts[0]
      if (!map[key]) {
        map[key] = { id: 'dir-' + key, menuType: 'DIR', menuName: key, children: [] }
        dirs.push(map[key])
      }
      map[key].children.push({ id: r.name, menuType: 'MENU', menuName: r.title, routePath: '/' + r.path })
    }
  })
  return dirs
})
const menus = computed(() => (Array.isArray(auth.menus) && auth.menus.length ? auth.menus : fallbackMenus.value))
const currentTitle = computed(() => route.meta?.title || '工作台')
const avatarText = computed(() => {
  const n = auth.user?.displayName || auth.user?.realName || auth.user?.username || '管'
  return n.slice(0, 1)
})
const todayText = computed(() => {
  const d = new Date()
  const week = ['日', '一', '二', '三', '四', '五', '六'][d.getDay()]
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 星期${week} · 规范化随访与健康管理`
})

function go(path) { router.push(path) }

const pwdVisible = ref(false)
const pwdLoading = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })
async function changePwd() {
  if (!pwdForm.oldPassword || !pwdForm.newPassword) return ElMessage.warning('请填写原密码和新密码')
  if (pwdForm.newPassword.length < 8) return ElMessage.warning('新密码至少 8 位')
  if (pwdForm.newPassword !== pwdForm.confirm) return ElMessage.warning('两次输入的新密码不一致')
  pwdLoading.value = true
  try {
    await request.put('/auth/staff/password', { oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功，请重新登录')
    pwdVisible.value = false
    await auth.logout()
    router.replace('/login')
  } finally {
    pwdLoading.value = false
  }
}

async function onMenu(cmd) {
  if (cmd === 'pwd') {
    Object.assign(pwdForm, { oldPassword: '', newPassword: '', confirm: '' })
    pwdVisible.value = true
  } else if (cmd === 'logout') {
    await ElMessageBox.confirm('确认退出当前账号？', '退出登录', { type: 'warning' })
    await auth.logout()
    router.replace('/login')
  }
}
</script>

<style scoped>
.layout { display: flex; height: 100vh; overflow: hidden; }
.sidebar {
  width: 228px; background: linear-gradient(180deg, #0b2b57 0%, #0f3a72 55%, #0c2f5f 100%);
  color: #dbe7f7; display: flex; flex-direction: column; transition: width .2s ease; flex-shrink: 0;
}
.sidebar.collapsed { width: 64px; }
.brand { display: flex; align-items: center; gap: 10px; padding: 18px 14px 16px; cursor: pointer; border-bottom: 1px solid rgba(255,255,255,.08); }
.brand-mark { width: 34px; height: 34px; border-radius: 10px; background: linear-gradient(135deg, #4cc9b0, #2f8fff); display: flex; align-items: center; justify-content: center; color: white; font-weight: 700; font-size: 17px; flex-shrink: 0; }
.brand-text { display: flex; flex-direction: column; line-height: 1.25; white-space: nowrap; }
.brand-text strong { font-size: 15px; color: #fff; letter-spacing: .5px; }
.brand-text span { font-size: 11px; color: #9fb6d6; margin-top: 3px; }
.menu-scroll { flex: 1; overflow: hidden; }
.menu-scroll :deep(.el-menu) { border-right: none; }
.menu-scroll :deep(.el-menu-item), .menu-scroll :deep(.el-sub-menu__title) { height: 42px; line-height: 42px; margin: 2px 8px; border-radius: 8px; font-size: 13.5px; }
.menu-scroll :deep(.el-menu-item:hover), .menu-scroll :deep(.el-sub-menu__title:hover) { background: rgba(255,255,255,.08) !important; }
.menu-scroll :deep(.el-menu-item.is-active) { background: linear-gradient(90deg, #1677ff, #2f8fff) !important; box-shadow: 0 4px 12px rgba(22,119,255,.35); font-weight: 600; }
.menu-scroll :deep(.el-sub-menu .el-menu-item) { padding-left: 42px !important; min-width: 0; }
.sidebar-foot { padding: 12px 14px; font-size: 11px; color: #7f9bc0; border-top: 1px solid rgba(255,255,255,.08); white-space: nowrap; }
.main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.topbar { height: 64px; background: #fff; border-bottom: 1px solid #e9eef5; display: flex; align-items: center; justify-content: space-between; padding: 0 22px; flex-shrink: 0; }
.topbar-left { display: flex; align-items: center; gap: 12px; }
.fold-btn { border: 1px solid #e5e7eb; background: #fff; border-radius: 8px; width: 34px; height: 34px; cursor: pointer; color: #4b5563; font-size: 15px; }
.fold-btn:hover { border-color: #1677ff; color: #1677ff; }
.crumb { font-weight: 700; font-size: 16px; color: #111827; line-height: 1.2; }
.sub { font-size: 12px; color: #8a94a6; margin-top: 3px; }
.topbar-right { display: flex; align-items: center; gap: 14px; }
.user-chip { display: flex; align-items: center; gap: 8px; cursor: pointer; padding: 4px 8px; border-radius: 10px; }
.user-chip:hover { background: #f5f8fc; }
.avatar { width: 30px; height: 30px; border-radius: 50%; background: #e8f1ff; color: #1677ff; display: flex; align-items: center; justify-content: center; font-weight: 700; }
.uname { font-size: 14px; color: #1f2937; }
.caret { color: #9ca3af; font-size: 12px; }
.content { flex: 1; overflow-y: auto; }
@media (max-width: 900px) {
  .sidebar { width: 64px; }
  .brand-text, .sidebar-foot { display: none; }
  .page { padding: 14px; }
}
</style>