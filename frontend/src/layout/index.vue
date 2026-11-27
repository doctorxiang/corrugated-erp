<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">
        <div class="logo-icon">瓦</div>
        <div>
          <div class="logo-title">瓦楞纸ERP</div>
          <div class="logo-sub">Corrugated ERP</div>
        </div>
      </div>
      <el-menu
        :default-active="$route.path"
        router
        background-color="#1e293b"
        text-color="#cbd5e1"
        active-text-color="#ffffff"
        class="menu"
      >
        <el-menu-item index="/dashboard">
          <el-icon><DataBoard /></el-icon><span>工作台</span>
        </el-menu-item>
        <el-sub-menu index="base">
          <template #title><el-icon><Files /></el-icon><span>基础资料</span></template>
          <el-menu-item index="/base/partners">客户与供应商</el-menu-item>
          <el-menu-item index="/base/papers">原纸管理</el-menu-item>
          <el-menu-item index="/base/products">产品规格</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="sales">
          <template #title><el-icon><ShoppingCart /></el-icon><span>销售管理</span></template>
          <el-menu-item index="/sales/quote">规格计价</el-menu-item>
          <el-menu-item index="/sales/orders">销售订单</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/purchase/orders">
          <el-icon><Goods /></el-icon><span>采购管理</span>
        </el-menu-item>
        <el-menu-item index="/production/schedule">
          <el-icon><Calendar /></el-icon><span>智能排产</span>
        </el-menu-item>
        <el-menu-item index="/stock/rolls">
          <el-icon><Box /></el-icon><span>原纸卷与余料</span>
        </el-menu-item>
        <el-sub-menu index="finance">
          <template #title><el-icon><Money /></el-icon><span>财务管理</span></template>
          <el-menu-item index="/finance/overview">财务概览</el-menu-item>
          <el-menu-item index="/finance/receivables">应收账款</el-menu-item>
          <el-menu-item index="/finance/payables">应付账款</el-menu-item>
          <el-menu-item index="/finance/expenses">费用管理</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div class="breadcrumb">{{ $route.meta.title }}</div>
        <div class="header-right">
          <span class="user-name">{{ userStore.userInfo.realName || '管理员' }}</span>
          <el-button type="danger" size="small" @click="handleLogout">退出</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { authApi } from '../api'
import { ElMessageBox } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()

const handleLogout = () => {
  ElMessageBox.confirm('确认退出登录?', '提示', { type: 'warning' }).then(async () => {
    try { await authApi.logout() } catch (e) {}
    userStore.logout()
    router.push('/login')
  }).catch(() => {})
}
</script>

<style scoped>
.layout { height: 100%; }
.aside { background: #1e293b; overflow: hidden; }
.logo { height: 64px; display: flex; align-items: center; gap: 12px; padding: 0 20px; border-bottom: 1px solid #334155; }
.logo-icon { width: 36px; height: 36px; background: #2563eb; border-radius: 8px; display: flex; align-items: center; justify-content: center; color: #fff; font-weight: 700; font-size: 18px; }
.logo-title { color: #fff; font-size: 15px; font-weight: 600; }
.logo-sub { color: #94a3b8; font-size: 10px; margin-top: 2px; }
.menu { border: none; }
.header { background: #fff; display: flex; align-items: center; justify-content: space-between; border-bottom: 1px solid #e5e7eb; }
.breadcrumb { font-size: 16px; font-weight: 600; color: #1f2937; }
.header-right { display: flex; align-items: center; gap: 12px; }
.user-name { font-size: 14px; color: #374151; }
.main { background: #f1f5f9; overflow-y: auto; }
</style>
