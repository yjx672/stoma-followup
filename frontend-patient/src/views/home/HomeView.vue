<template>
  <div class="page home-page">
    <van-nav-bar title="首页" :border="false" />

    <div class="hero-card">
      <span class="hello">您好，{{ auth.patientName }}</span>
      <h1>今天也要好好照顾自己</h1>
      <div class="next-visit">
        <span>下次随访</span>
        <strong>待接入随访计划</strong>
      </div>
    </div>

    <div class="card">
      <h2 class="section-title">常用服务</h2>
      <div class="quick-grid">
        <van-button class="quick-button" plain type="primary" @click="showTodo('我的随访')">
          我的随访
        </van-button>
        <van-button class="quick-button" plain type="primary" @click="showTodo('居家咨询')">
          居家咨询
        </van-button>
        <van-button class="quick-button" plain type="primary" @click="showTodo('健康宣教')">
          健康宣教
        </van-button>
        <van-button class="quick-button" plain type="primary" @click="showTodo('康复报告')">
          康复报告
        </van-button>
      </div>
    </div>

    <div class="card">
      <h2 class="section-title">工程骨架状态</h2>
      <p class="status-text">
        患者端 H5 骨架已启动。当前页面用于验证路由与基础样式，后续接入绑定、随访计划、随访问卷、AI 问答、公益活动、满意度调查和康复报告等页面。
      </p>
    </div>

    <p class="disclaimer">
      本系统仅用于术后健康管理辅助，不能替代医生面诊和诊断。如出现剧烈腹痛、大量出血、造口严重异常等紧急情况，请立即前往医院或拨打 120。
    </p>

    <van-tabbar v-model="active" fixed active-color="#0f7b6c" @change="handleTabChange">
      <van-tabbar-item name="home">首页</van-tabbar-item>
      <van-tabbar-item name="plan">随访</van-tabbar-item>
      <van-tabbar-item name="consult">咨询</van-tabbar-item>
      <van-tabbar-item name="mine">我的</van-tabbar-item>
    </van-tabbar>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { NavBar, Button, Tabbar, TabbarItem, showToast } from 'vant'
import { usePatientAuthStore } from '../../stores/patientAuth'

const auth = usePatientAuthStore()
const active = ref('home')

function showTodo(name) {
  showToast(`${name}将在后续阶段接入`)
}

function handleTabChange(name) {
  if (name !== 'home') {
    showTodo(name === 'plan' ? '我的随访' : name === 'consult' ? '居家咨询' : '个人中心')
    active.value = 'home'
  }
}
</script>

<style scoped>
.hero-card {
  padding: 20px 18px;
  margin-bottom: 14px;
  color: #ffffff;
  background: linear-gradient(135deg, #0f7b6c 0%, #2f9b85 100%);
  border-radius: 14px;
}

.hello {
  font-size: 14px;
  opacity: 0.9;
}

.hero-card h1 {
  margin: 8px 0 18px;
  font-size: 21px;
  line-height: 1.4;
}

.next-visit {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  background: rgba(255, 255, 255, 0.14);
  border-radius: 10px;
}

.next-visit span {
  font-size: 14px;
}

.next-visit strong {
  font-size: 16px;
}

.section-title {
  margin: 0 0 12px;
  font-size: 17px;
  color: #17252a;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.quick-button {
  width: 100%;
  margin: 0;
}

.status-text {
  margin: 0;
  font-size: 15px;
  line-height: 1.75;
  color: #63747b;
}
</style>