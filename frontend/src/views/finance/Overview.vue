<template>
  <div class="page-container">
    <div class="page-header"><h2>财务概览</h2><el-tag type="success">数据实时</el-tag></div>

    <el-row :gutter="16">
      <el-col :span="6">
        <el-card class="fin-card">
          <div class="label">应收未收余额</div>
          <div class="value blue">¥{{ money(summary.arBalance) }}</div>
          <div class="sub">应收总额 ¥{{ money(summary.arTotal) }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="fin-card">
          <div class="label">应付未付余额</div>
          <div class="value orange">¥{{ money(summary.apBalance) }}</div>
          <div class="sub">应付总额 ¥{{ money(summary.apTotal) }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="fin-card">
          <div class="label">本月回款</div>
          <div class="value green">¥{{ money(summary.monthReceived) }}</div>
          <div class="sub">本月付款 ¥{{ money(summary.monthPaid) }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="fin-card">
          <div class="label">本月净现金流</div>
          <div class="value" :class="netClass">¥{{ money(summary.netCash) }}</div>
          <div class="sub">本月费用 ¥{{ money(summary.monthExpense) }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-alert v-if="summary.overdueAr > 0" type="error" :closable="false" style="margin-top:16px"
      :title="`逾期应收 ¥${money(summary.overdueAr)}，请及时催收`" show-icon />

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12">
        <el-card>
          <template #header><span>应收账款账龄分布</span></template>
          <div ref="agingChart" style="height:320px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header><span>近6个月收付款趋势</span></template>
          <div ref="cashChart" style="height:320px"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { financeApi } from '../../api'

const summary = reactive({})
const aging = reactive({ buckets: [] })
const agingChart = ref()
const cashChart = ref()

const money = v => Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const netClass = computed(() => Number(summary.netCash || 0) >= 0 ? 'green' : 'red')

const load = async () => {
  const [s, a] = await Promise.all([financeApi.summary(), financeApi.aging()])
  Object.assign(summary, s)
  Object.assign(aging, a)
  await nextTick()
  renderCharts()
}

const renderCharts = () => {
  const ac = echarts.init(agingChart.value)
  ac.setOption({
    tooltip: { trigger: 'axis', valueFormatter: v => '¥' + Number(v).toLocaleString() },
    grid: { left: 60, right: 20, top: 30, bottom: 40 },
    xAxis: { type: 'category', data: aging.buckets.map(b => b.name), axisLabel: { fontSize: 11 } },
    yAxis: { type: 'value' },
    series: [{
      type: 'bar',
      data: aging.buckets.map(b => Number(b.amount || 0)),
      itemStyle: { color: p => ['#22c55e', '#f59e0b', '#f97316', '#ef4444', '#991b1b'][p.dataIndex] || '#3b82f6' },
      barWidth: '50%',
      label: { show: true, position: 'top', fontSize: 10, formatter: p => '¥' + Number(p.value).toLocaleString() }
    }]
  })

  const cc = echarts.init(cashChart.value)
  const series = summary.cashflowSeries || []
  cc.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['收款', '付款'], bottom: 0 },
    grid: { left: 60, right: 20, top: 30, bottom: 40 },
    xAxis: { type: 'category', data: series.map(s => s.month) },
    yAxis: { type: 'value' },
    series: [
      { name: '收款', type: 'bar', data: series.map(s => Number(s.received || 0)), itemStyle: { color: '#22c55e' } },
      { name: '付款', type: 'bar', data: series.map(s => Number(s.paid || 0)), itemStyle: { color: '#f97316' } }
    ]
  })
}

onMounted(load)
</script>

<style scoped>
.fin-card { text-align: center; }
.fin-card .label { font-size: 13px; color: #6b7280; }
.fin-card .value { font-size: 26px; font-weight: 700; margin-top: 8px; }
.fin-card .value.blue { color: #2563eb; }
.fin-card .value.orange { color: #ea580c; }
.fin-card .value.green { color: #16a34a; }
.fin-card .value.red { color: #dc2626; }
.fin-card .sub { font-size: 12px; color: #9ca3af; margin-top: 6px; }
</style>
