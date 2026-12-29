<template>
  <el-container class="workbench">
    <el-aside width="220px" class="aside">
      <div class="aside-brand">
        <span class="dot" />
        <div>
          <strong>造口随访系统</strong>
          <small>医护工作台</small>
        </div>
      </div>
      <el-menu active-text-color="#0f7b6c" default-active="workbench" background-color="#ffffff" class="menu">
        <el-menu-item index="workbench">待办工作台</el-menu-item>
        <el-menu-item index="patient" disabled>患者管理（后续接入）</el-menu-item>
        <el-menu-item index="plan" disabled>随访计划（后续接入）</el-menu-item>
        <el-menu-item index="follow" disabled>随访执行（后续接入）</el-menu-item>
        <el-menu-item index="human" disabled>咨询工单（后续接入）</el-menu-item>
        <el-menu-item index="report" disabled>康复报告（后续接入）</el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div>
          <h1>医护工作台</h1>
          <span class="subtitle">重医附一院肠外科造口术后随访系统</span>
        </div>
        <div class="header-right">
          <span class="user">{{ auth.userName || '医护用户' }}</span>
          <el-button text type="primary" @click="handleLogout">退出登录</el-button>
        </div>
      </el-header>

      <el-main class="main">
        <el-alert
          title="前端工程骨架已启动"
          description="当前页面仅用于验证项目启动与路由，后续按骨架设计文档逐步接入患者管理、随访计划、随访执行、咨询工单、康复报告等模块。"
          type="success"
          :closable="false"
          show-icon
        />

        <div class="stat-grid">
          <div class="stat-card">
            <span class="stat-label">今日待随访</span>
            <strong>--</strong>
            <small>待接入随访计划数据</small>
          </div>
          <div class="stat-card">
            <span class="stat-label">超时工单</span>
            <strong>--</strong>
            <small>待接入人工咨询工单</small>
          </div>
          <div class="stat-card">
            <span class="stat-label">待审核计划</span>
            <strong>--</strong>
            <small>待接入随访计划审批流</small>
          </div>
        </div>

        <div class="panel">
          <h2>待办列表</h2>
          <el-empty description="暂无待办数据，接入后端接口后展示" />
        </div>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'

const router = useRouter()
const auth = useAuthStore()

function handleLogout() {
  auth.logout()
  router.replace('/login')
}
</script>

<style scoped>
.workbench {
  min-height: 100vh;
}

.aside {
  background: #ffffff;
  border-right: 1px solid #e5ecea;
}

.aside-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 64px;
  padding: 0 18px;
  border-bottom: 1px solid #eef2f1;
}

.aside-brand strong {
  display: block;
  font-size: 15px;
  color: #17252a;
}

.aside-brand small {
  display: block;
  margin-top: 2px;
  font-size: 12px;
  color: #7a8b8e;
}

.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #0f7b6c;
  box-shadow: 0 0 0 4px rgba(15, 123, 108, 0.12);
}

.menu {
  border-right: none;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 64px;
  background: #ffffff;
  border-bottom: 1px solid #e5ecea;
}

.header h1 {
  display: inline;
  margin: 0 12px 0 0;
  font-size: 18px;
  color: #17252a;
}

.subtitle {
  font-size: 12px;
  color: #7a8b8e;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user {
  font-size: 14px;
  color: #3c4c52;
}

.main {
  padding: 20px 24px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  margin: 20px 0;
}

.stat-card {
  padding: 18px 20px;
  background: #ffffff;
  border: 1px solid #e5ecea;
  border-radius: 10px;
}

.stat-label {
  display: block;
  font-size: 13px;
  color: #6b7a82;
}

.stat-card strong {
  display: block;
  margin: 8px 0 4px;
  font-size: 28px;
  color: #0f7b6c;
}

.stat-card small {
  font-size: 12px;
  color: #98a6aa;
}

.panel {
  padding: 18px 20px;
  background: #ffffff;
  border: 1px solid #e5ecea;
  border-radius: 10px;
}

.panel h2 {
  margin: 0;
  font-size: 16px;
}
</style>