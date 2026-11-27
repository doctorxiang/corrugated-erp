<template>
  <div class="page-container">
    <div class="page-header"><h2>产品规格</h2><el-button type="primary" @click="openAdd">新增产品</el-button></div>
    <el-table :data="list" v-loading="loading" border>
      <el-table-column prop="productCode" label="编码" width="110" />
      <el-table-column prop="productName" label="名称" min-width="160" />
      <el-table-column prop="category" label="类别" width="90">
        <template #default="{ row }"><el-tag :type="row.category === 'sheet' ? 'info' : 'success'">{{ row.category === 'sheet' ? '纸板' : '纸箱' }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="flute" label="楞型" width="80" />
      <el-table-column prop="ply" label="层数" width="70" />
      <el-table-column label="面/芯/里克重" width="150">
        <template #default="{ row }">{{ row.faceGrammage }}/{{ row.coreGrammage }}/{{ row.linerGrammage }}</template>
      </el-table-column>
      <el-table-column prop="printColors" label="印刷色数" width="90" />
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editId ? '编辑产品' : '新增产品'" width="600px">
      <el-form :model="form" label-width="110px">
        <el-row>
          <el-col :span="12"><el-form-item label="编码"><el-input v-model="form.productCode" :disabled="!!editId" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="名称"><el-input v-model="form.productName" /></el-form-item></el-col>
        </el-row>
        <el-row>
          <el-col :span="12"><el-form-item label="类别"><el-select v-model="form.category" style="width:100%"><el-option label="纸板" value="sheet" /><el-option label="纸箱" value="carton" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="楞型"><el-select v-model="form.flute" style="width:100%"><el-option v-for="f in ['A','B','C','E','BC','AB']" :key="f" :label="f" :value="f" /></el-select></el-form-item></el-col>
        </el-row>
        <el-form-item label="层数"><el-radio-group v-model="form.ply"><el-radio-button :value="3">3层</el-radio-button><el-radio-button :value="5">5层</el-radio-button><el-radio-button :value="7">7层</el-radio-button></el-radio-group></el-form-item>
        <el-row>
          <el-col :span="8"><el-form-item label="面纸克重"><el-input-number v-model="form.faceGrammage" :min="0" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="芯纸克重"><el-input-number v-model="form.coreGrammage" :min="0" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="里纸克重"><el-input-number v-model="form.linerGrammage" :min="0" /></el-form-item></el-col>
        </el-row>
        <el-row v-if="form.category === 'carton'">
          <el-col :span="8"><el-form-item label="长(mm)"><el-input-number v-model="form.lengthMm" :min="0" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="宽(mm)"><el-input-number v-model="form.widthMm" :min="0" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="高(mm)"><el-input-number v-model="form.heightMm" :min="0" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="印刷色数"><el-input-number v-model="form.printColors" :min="0" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" @click="handleSave">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { baseApi } from '../../api'

const list = ref([]); const loading = ref(false)
const dialogVisible = ref(false); const editId = ref(null)
const empty = () => ({ productCode: '', productName: '', category: 'sheet', flute: 'B', ply: 3, faceGrammage: 180, coreGrammage: 110, linerGrammage: 140, lengthMm: null, widthMm: null, heightMm: null, printColors: 0 })
const form = reactive(empty())
const load = async () => { loading.value = true; try { const r = await baseApi.products({ size: 100 }); list.value = r.records || [] } finally { loading.value = false } }
const openAdd = () => { editId.value = null; Object.assign(form, empty()); dialogVisible.value = true }
const openEdit = row => { editId.value = row.id; Object.assign(form, row); dialogVisible.value = true }
const handleSave = async () => {
  const data = { ...form }
  if (editId.value) { data.id = editId.value; await baseApi.updateProduct(data) } else await baseApi.saveProduct(data)
  ElMessage.success('保存成功'); dialogVisible.value = false; load()
}
const handleDelete = row => ElMessageBox.confirm(`确认删除 ${row.productName}?`, '提示', { type: 'warning' }).then(async () => {
  await baseApi.deleteProduct(row.id); ElMessage.success('删除成功'); load()
}).catch(() => {})
onMounted(load)
</script>
