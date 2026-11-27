<template>
  <div class="page-container">
    <div class="page-header"><h2>原纸管理</h2><el-button type="primary" @click="openAdd">新增原纸</el-button></div>
    <el-table :data="list" v-loading="loading" border>
      <el-table-column prop="paperCode" label="编码" width="110" />
      <el-table-column prop="paperName" label="名称" min-width="180" />
      <el-table-column prop="paperType" label="类型" width="100">
        <template #default="{ row }">
          <el-tag :type="typeTag(row.paperType)">{{ typeName(row.paperType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="grammage" label="克重(g/m²)" width="120" />
      <el-table-column prop="widthMm" label="幅宽(mm)" width="110" />
      <el-table-column prop="unitPriceTon" label="吨价(元)" width="120" />
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editId ? '编辑原纸' : '新增原纸'" width="500px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="编码"><el-input v-model="form.paperCode" :disabled="!!editId" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="form.paperName" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.paperType" style="width:100%">
            <el-option label="面纸" value="face" /><el-option label="里纸" value="liner" /><el-option label="芯纸" value="core" />
          </el-select>
        </el-form-item>
        <el-form-item label="克重"><el-input-number v-model="form.grammage" :min="0" /></el-form-item>
        <el-form-item label="幅宽"><el-input-number v-model="form.widthMm" :min="0" /></el-form-item>
        <el-form-item label="吨价"><el-input-number v-model="form.unitPriceTon" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { baseApi } from '../../api'

const list = ref([]); const loading = ref(false)
const dialogVisible = ref(false); const editId = ref(null)
const form = reactive({ paperCode: '', paperName: '', paperType: 'face', grammage: 0, widthMm: 2500, unitPriceTon: 0 })

const typeName = t => ({ face: '面纸', liner: '里纸', core: '芯纸' }[t] || t)
const typeTag = t => ({ face: 'primary', liner: 'info', core: 'success' }[t] || '')
const load = async () => { loading.value = true; try { const r = await baseApi.papers({ size: 100 }); list.value = r.records || [] } finally { loading.value = false } }
const openAdd = () => { editId.value = null; Object.assign(form, { paperCode: '', paperName: '', paperType: 'face', grammage: 0, widthMm: 2500, unitPriceTon: 0 }); dialogVisible.value = true }
const openEdit = row => { editId.value = row.id; Object.assign(form, row); dialogVisible.value = true }
const handleSave = async () => {
  const data = { ...form }
  if (editId.value) { data.id = editId.value; await baseApi.updatePaper(data) } else await baseApi.savePaper(data)
  ElMessage.success('保存成功'); dialogVisible.value = false; load()
}
const handleDelete = row => ElMessageBox.confirm(`确认删除 ${row.paperName}?`, '提示', { type: 'warning' }).then(async () => {
  await baseApi.deletePaper(row.id); ElMessage.success('删除成功'); load()
}).catch(() => {})
onMounted(load)
</script>
