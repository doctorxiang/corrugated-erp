<template>
  <div class="page-container">
    <div class="page-header"><h2>原纸卷与余料</h2><el-button type="primary" @click="receiveVisible=true">原纸入库</el-button></div>
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="6"><el-card class="stat-card"><div class="label">原纸卷总数</div><div class="value">{{ util.totalRolls || 0 }}</div></el-card></el-col>
      <el-col :span="6"><el-card class="stat-card"><div class="label">余卷数量</div><div class="value" style="color:#16a34a">{{ util.remnantRolls || 0 }}</div></el-card></el-col>
      <el-col :span="6"><el-card class="stat-card"><div class="label">余料长度</div><div class="value" style="color:#ea580c">{{ util.remnantLengthM || 0 }}m</div></el-card></el-col>
      <el-col :span="6"><el-card class="stat-card"><div class="label">余料占比</div><div class="value">{{ Math.round((util.remnantRatio||0)*100) }}%</div></el-card></el-col>
    </el-row>

    <el-tabs v-model="filterTab">
      <el-tab-pane label="全部原卷" name="all" />
      <el-tab-pane label="余卷" name="remnant" />
    </el-tabs>
    <el-table :data="filteredRolls" v-loading="loading" border>
      <el-table-column prop="rollNo" label="卷号" width="130" />
      <el-table-column prop="paperId" label="原纸ID" width="90" />
      <el-table-column prop="widthMm" label="幅宽" width="90" />
      <el-table-column prop="fullLengthM" label="原长(m)" width="100" />
      <el-table-column prop="remainLengthM" label="剩余(m)" width="100" />
      <el-table-column label="剩余比例" width="140"><template #default="{ row }"><el-progress :percentage="Math.round(remainRatio(row)*100)" :stroke-width="12" /></template></el-table-column>
      <el-table-column label="余卷" width="80"><template #default="{ row }"><el-tag v-if="row.isRemnant===1" type="warning" size="small">余料</el-tag><el-tag v-else type="info" size="small">整卷</el-tag></template></el-table-column>
      <el-table-column prop="location" label="库位" width="110" />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openReturn(row)">领用回转</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="receiveVisible" title="原纸入库" width="500px">
      <el-form :model="receiveForm" label-width="100px">
        <el-form-item label="原纸"><el-select v-model="receiveForm.paperId" style="width:100%"><el-option v-for="p in papers" :key="p.id" :label="p.paperName" :value="p.id" /></el-select></el-form-item>
        <el-form-item label="卷号"><el-input v-model="receiveForm.rollNo" /></el-form-item>
        <el-form-item label="幅宽"><el-input-number v-model="receiveForm.widthMm" /></el-form-item>
        <el-form-item label="长度(m)"><el-input-number v-model="receiveForm.lengthM" :min="0" /></el-form-item>
        <el-form-item label="卷重(kg)"><el-input-number v-model="receiveForm.weightKg" :min="0" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="receiveVisible=false">取消</el-button><el-button type="primary" @click="handleReceive">入库</el-button></template>
    </el-dialog>

    <el-dialog v-model="returnVisible" title="领用并回转余卷" width="500px">
      <el-alert type="info" :closable="false" :title="`当前卷 ${currentRoll?.rollNo}，剩余 ${currentRoll?.remainLengthM}m`" style="margin-bottom:16px" />
      <el-form label-width="110px">
        <el-form-item label="消耗长度(m)"><el-input-number v-model="usedLength" :min="0" :max="currentRoll?.remainLengthM || 0" /></el-form-item>
      </el-form>
      <div v-if="recommendations.length" style="margin-bottom:12px">
        <div class="rec-title">可复用余卷推荐：</div>
        <el-tag v-for="r in recommendations" :key="r.rollId" style="margin:4px" :type="r.lengthSufficient?'success':'warning'">{{ r.rollNo }} 剩{{ r.remainLengthM }}m - {{ r.suggestion }}</el-tag>
      </div>
      <template #footer><el-button @click="returnVisible=false">取消</el-button><el-button type="primary" @click="handleReturn">确认领用</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { stockApi, baseApi } from '../../api'

const rolls = ref([]); const util = ref({}); const papers = ref([])
const loading = ref(false); const filterTab = ref('all')
const filteredRolls = computed(() => filterTab.value === 'remnant' ? rolls.value.filter(r => r.isRemnant === 1) : rolls.value)
const remainRatio = row => row.fullLengthM ? row.remainLengthM / row.fullLengthM : 0

const receiveVisible = ref(false)
const receiveForm = reactive({ paperId: null, rollNo: '', widthMm: 2500, lengthM: 3000, weightKg: 800 })
const returnVisible = ref(false); const currentRoll = ref(null); const usedLength = ref(0)
const recommendations = ref([])

const load = async () => {
  loading.value = true
  try {
    const [r, u] = await Promise.all([stockApi.rollsAll(), stockApi.utilization()])
    rolls.value = r; util.value = u
  } finally { loading.value = false }
}
const handleReceive = async () => {
  await stockApi.receive({ ...receiveForm, rollNo: receiveForm.rollNo || 'R' + Date.now() })
  ElMessage.success('入库成功'); receiveVisible.value = false; load()
}
const openReturn = async row => {
  currentRoll.value = row; usedLength.value = 0
  const recs = await stockApi.recommend({ paperId: row.paperId, widthMm: row.widthMm, needLengthM: row.remainLengthM })
  recommendations.value = recs || []
  returnVisible.value = true
}
const handleReturn = async () => {
  await stockApi.returnRemnant({ rollId: currentRoll.value.id, usedLengthM: usedLength.value })
  ElMessage.success('领用成功，余量已回转'); returnVisible.value = false; load()
}
onMounted(async () => { load(); papers.value = await baseApi.papersAll() })
</script>

<style scoped>
.rec-title { font-size: 13px; color: #6b7280; margin-bottom: 4px; }
</style>
