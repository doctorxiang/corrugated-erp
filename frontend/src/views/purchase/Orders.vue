<template>
  <div class="page-container">
    <div class="page-header"><h2>采购管理</h2><el-button type="primary" @click="openAdd">新建采购单</el-button></div>
    <el-table :data="list" v-loading="loading" border>
      <el-table-column prop="orderNo" label="采购单号" width="150" />
      <el-table-column prop="supplierId" label="供应商ID" width="100" />
      <el-table-column prop="paperId" label="原纸ID" width="100" />
      <el-table-column prop="quantityTon" label="数量(吨)" width="120" />
      <el-table-column prop="unitPriceTon" label="吨价" width="110" />
      <el-table-column prop="amount" label="金额" width="130" />
      <el-table-column prop="orderDate" label="日期" width="120" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }"><el-tag :type="row.status === 'done' ? 'success' : 'warning'">{{ row.status === 'done' ? '已入库' : '待入库' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }"><el-button size="small" type="success" v-if="row.status !== 'done'" @click="changeStatus(row)">入库</el-button></template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" title="新建采购单" width="550px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="供应商"><el-select v-model="form.supplierId" style="width:100%"><el-option v-for="s in suppliers" :key="s.id" :label="s.name" :value="s.id" /></el-select></el-form-item>
        <el-form-item label="原纸"><el-select v-model="form.paperId" style="width:100%"><el-option v-for="p in papers" :key="p.id" :label="p.paperName" :value="p.id" /></el-select></el-form-item>
        <el-form-item label="数量(吨)"><el-input-number v-model="form.quantityTon" :min="0" :precision="3" /></el-form-item>
        <el-form-item label="吨价"><el-input-number v-model="form.unitPriceTon" :min="0" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible=false">取消</el-button><el-button type="primary" @click="handleSave">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { purchaseApi, baseApi } from '../../api'

const list = ref([]); const loading = ref(false)
const suppliers = ref([]); const papers = ref([])
const dialogVisible = ref(false)
const form = reactive({ supplierId: null, paperId: null, quantityTon: 1, unitPriceTon: 0 })
const load = async () => { loading.value = true; try { const r = await purchaseApi.orders({ size: 100 }); list.value = r.records || [] } finally { loading.value = false } }
const openAdd = () => { Object.assign(form, { supplierId: null, paperId: null, quantityTon: 1, unitPriceTon: 0 }); dialogVisible.value = true }
const handleSave = async () => { await purchaseApi.save({ ...form }); ElMessage.success('创建成功'); dialogVisible.value = false; load() }
const changeStatus = async row => { await purchaseApi.updateStatus(row.id, 'done'); ElMessage.success('已入库'); load() }
onMounted(async () => { load(); suppliers.value = await baseApi.partnersAll('supplier'); papers.value = await baseApi.papersAll() })
</script>
