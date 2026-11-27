<template>
  <div class="page-container">
    <div class="page-header"><h2>智能排产</h2><el-tag type="warning">换单优化引擎</el-tag></div>
    <el-row :gutter="16">
      <el-col :span="9">
        <el-card>
          <template #header><span>待排产任务</span></template>
          <el-button size="small" type="primary" @click="addTask">添加任务</el-button>
          <div v-for="(t, i) in tasks" :key="i" class="task-row">
            <el-select v-model="t.productId" filterable placeholder="产品" size="small">
              <el-option v-for="p in products" :key="p.id" :label="p.productName" :value="p.id" />
            </el-select>
            <el-input-number v-model="t.quantity" :min="0" size="small" :controls="false" />
            <el-date-picker v-model="t.deliveryDate" type="date" value-format="YYYY-MM-DD" size="small" style="width:130px" />
            <el-button size="small" type="danger" @click="tasks.splice(i,1)">删</el-button>
          </div>
          <el-button type="primary" style="margin-top:16px;width:100%" :loading="loading" @click="preview">预览优化结果</el-button>
        </el-card>
      </el-col>
      <el-col :span="15">
        <el-card v-if="result">
          <template #header><span>优化对比</span></template>
          <el-row :gutter="12">
            <el-col :span="8"><el-card class="stat-card"><div class="label">换单次数</div><div class="value">{{ result.originalChangeovers }} → {{ result.totalChangeovers }}</div></el-card></el-col>
            <el-col :span="8"><el-card class="stat-card"><div class="label">损耗(米)</div><div class="value">{{ result.originalWasteM }} → {{ result.totalWasteM }}</div></el-card></el-col>
            <el-col :span="8"><el-card class="stat-card"><div class="label">节省损耗</div><div class="value" style="color:#16a34a">{{ result.savedWasteM }}m</div></el-card></el-col>
          </el-row>
          <el-alert type="success" :closable="false" style="margin:16px 0" :title="`优化后节省 ${result.savedWasteM} 米原纸，降幅 ${result.savedPercent}%`" />
          <el-table :data="result.tasks" border size="small" max-height="360">
            <el-table-column prop="seq" label="序" width="50" />
            <el-table-column prop="flute" label="楞型" width="70" />
            <el-table-column prop="ply" label="层" width="50" />
            <el-table-column prop="quantity" label="数量(m²)" width="110" />
            <el-table-column label="换单" width="80"><template #default="{ row }"><el-tag v-if="row.changeover" type="danger" size="small">换单</el-tag><el-tag v-else type="success" size="small">连续</el-tag></template></el-table-column>
            <el-table-column prop="estimateWasteM" label="损耗(m)" />
          </el-table>
          <el-button type="primary" style="margin-top:16px" @click="generate">生成正式排程</el-button>
        </el-card>
        <el-empty v-else description="添加任务并预览优化结果" />
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { productionApi, baseApi } from '../../api'

const products = ref([])
const tasks = ref([])
const result = ref(null)
const loading = ref(false)

const addTask = () => tasks.value.push({ productId: products.value[0]?.id || null, quantity: 1000, deliveryDate: null })
const buildPayload = () => ({ inputs: tasks.value, planDate: new Date().toISOString().slice(0,10), machine: '瓦楞机1线' })
const preview = async () => {
  loading.value = true
  try { result.value = await productionApi.preview(buildPayload()) }
  finally { loading.value = false }
}
const generate = async () => {
  await productionApi.generate(buildPayload())
  ElMessage.success('排程已生成')
}
onMounted(async () => { products.value = await baseApi.productsAll(); addTask() })
</script>
