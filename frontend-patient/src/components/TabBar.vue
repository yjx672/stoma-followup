<template>
  <nav class="tab-bar" aria-label="底部导航">
    <router-link to="/home" class="tab-item" active-class="active">
      <van-icon name="wap-home-o" size="24" />
      <span>首页</span>
    </router-link>
    <router-link to="/plan" class="tab-item" active-class="active">
      <van-icon name="todo-list-o" size="24" />
      <span>随访</span>
    </router-link>
    <router-link to="/consult" class="tab-item" active-class="active">
      <van-icon name="chat-o" size="24" />
      <span>咨询</span>
    </router-link>
    <router-link to="/mine" class="tab-item" active-class="active">
      <van-icon name="user-o" size="24" />
      <span>我的</span>
    </router-link>
  </nav>
</template>