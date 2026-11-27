<template>
  <div class="page-container">
    <div class="page-header"><h2>工作台</h2><el-tag type="success">系统运行正常</el-tag></div>
    <el-row :gutter="16">
      <el-col :span="6"><el-card class="stat-card"><div class="label">销售订单</div><div class="value">{{ stats.saleOrders || 0 }}</div></el-card></el-col>
      <el-col :span="6"><el-card class="stat-card"><div class="label">生产排程</div><div class="value">{{ stats.productionPlans || 0 }}</div></el-card></el-col>
      <el-col :span="6"><el-card class="stat-card"><div class="label">产品规格</div><div class="value">{{ stats.products || 0 }}</div></el-card></el-col>
      <el-col :span="6"><el-card class="stat-card"><div class="label">余卷数量</div><div class="value" style="color:#16a34a">{{ stats.remnantRolls || 0 }}</div></el-card></el-col>
    </el-row>
    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12">
        <el-card>
          <template #header><span>原纸库存概览</span></template>
          <div ref="pieChart" style="height:300px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header><span>余料利用情况</span></template>
          <div class="utilization">
            <div class="util-item"><span>余卷数量</span><strong>{{ stats.remnantRolls || 0 }} 卷</strong></div>
            <div class="util-item"><span>余料总长度</span><strong>{{ stats.remnantLengthM || 0 }} m</strong></div>
            <div class="util-item"><span>库存总剩余</span><strong>{{ stats.totalRemainLengthM || 0 }} m</strong></div>
            <div class="util-item"><span>余料占比</span><strong style="color:#16a34a">{{ utilPercent }}%</strong></div>
          </div>
          <el-progress :percentage="utilPercent" :stroke-width="18" style="margin-top:20px" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { dashboardApi, stockApi } from '../../api'

const stats = reactive({})
const pieChart = ref()
const utilPercent = computed(() => {
  const r = stats.remnantRatio || 0
  return Math.round(r * 100)
})

const loadData = async () => {
  const [s] = await Promise.all([dashboardApi.stats()])
  Object.assign(stats, s)
  await nextTick()
  initChart()
}

const initChart = () => {
  if (!pieChart.value) return
  const chart = echarts.init(pieChart.value)
  chart.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      data: [
        { value: stats.paperRolls || 0, name: '原纸卷总数' },
        { value: stats.remnantRolls || 0, name: '余卷' },
        { value: stats.paperTypes || 0, name: '原纸品类' }
      ]
    }]
  })
}

onMounted(loadData)
</script>

<style scoped>
.util-item { display: flex; justify-content: space-between; padding: 10px 0; border-bottom: 1px solid #f0f0f0; font-size: 14px; }
.util-item span { color: #6b7280; }
</style>
