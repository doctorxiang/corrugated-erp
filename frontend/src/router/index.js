import { createRouter, createWebHistory } from 'vue-router'
import Layout from '../layout/index.vue'

const routes = [
  { path: '/login', component: () => import('../views/login/index.vue') },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('../views/dashboard/index.vue'), meta: { title: '工作台' } },
      { path: 'base/partners', name: 'partners', component: () => import('../views/base/Partners.vue'), meta: { title: '客户与供应商' } },
      { path: 'base/papers', name: 'papers', component: () => import('../views/base/Papers.vue'), meta: { title: '原纸管理' } },
      { path: 'base/products', name: 'products', component: () => import('../views/base/Products.vue'), meta: { title: '产品规格' } },
      { path: 'sales/quote', name: 'quote', component: () => import('../views/sales/Quote.vue'), meta: { title: '规格计价' } },
      { path: 'sales/orders', name: 'orders', component: () => import('../views/sales/Orders.vue'), meta: { title: '销售订单' } },
      { path: 'purchase/orders', name: 'purchase', component: () => import('../views/purchase/Orders.vue'), meta: { title: '采购管理' } },
      { path: 'production/schedule', name: 'schedule', component: () => import('../views/production/Schedule.vue'), meta: { title: '智能排产' } },
      { path: 'stock/rolls', name: 'rolls', component: () => import('../views/stock/Rolls.vue'), meta: { title: '原纸卷与余料' } },
      { path: 'finance/overview', name: 'financeOverview', component: () => import('../views/finance/Overview.vue'), meta: { title: '财务概览' } },
      { path: 'finance/receivables', name: 'receivables', component: () => import('../views/finance/Receivable.vue'), meta: { title: '应收账款' } },
      { path: 'finance/payables', name: 'payables', component: () => import('../views/finance/Payable.vue'), meta: { title: '应付账款' } },
      { path: 'finance/expenses', name: 'expenses', component: () => import('../views/finance/Expenses.vue'), meta: { title: '费用管理' } }
    ]
  }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('erp_token')
  if (to.path !== '/login' && !token) {
    next('/login')
  } else {
    next()
  }
})

export default router
