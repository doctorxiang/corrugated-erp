<template>
  <div class="page-container">
    <div class="page-header">
      <h2>客户与供应商</h2>
      <el-button type="primary" @click="openAdd">新增</el-button>
    </div>
    <el-tabs v-model="activeType" @tab-change="load">
      <el-tab-pane label="客户" name="customer" />
      <el-tab-pane label="供应商" name="supplier" />
    </el-tabs>
    <el-table :data="list" v-loading="loading" border>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="名称" min-width="180" />
      <el-table-column prop="contact" label="联系人" width="120" />
      <el-table-column prop="phone" label="电话" width="140" />
      <el-table-column prop="address" label="地址" min-width="200" />
      <el-table-column prop="creditLimit" label="信用额度" width="130" />
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editId ? '编辑' : '新增'" width="500px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="联系人"><el-input v-model="form.contact" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="地址"><el-input v-model="form.address" /></el-form-item>
        <el-form-item label="信用额度"><el-input-number v-model="form.creditLimit" :min="0" /></el-form-item>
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

const activeType = ref('customer')
const list = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const editId = ref(null)
const form = reactive({ name: '', contact: '', phone: '', address: '', creditLimit: 0 })

const load = async () => {
  loading.value = true
  try {
    const res = await baseApi.partners({ type: activeType.value, size: 100 })
    list.value = res.records || []
  } finally { loading.value = false }
}
const openAdd = () => { editId.value = null; Object.assign(form, { name: '', contact: '', phone: '', address: '', creditLimit: 0 }); dialogVisible.value = true }
const openEdit = row => { editId.value = row.id; Object.assign(form, row); dialogVisible.value = true }
const handleSave = async () => {
  const data = { ...form, type: activeType.value }
  if (editId.value) { data.id = editId.value; await baseApi.updatePartner(data) }
  else await baseApi.savePartner(data)
  ElMessage.success('保存成功'); dialogVisible.value = false; load()
}
const handleDelete = row => {
  ElMessageBox.confirm(`确认删除 ${row.name}?`, '提示', { type: 'warning' }).then(async () => {
    await baseApi.deletePartner(row.id); ElMessage.success('删除成功'); load()
  }).catch(() => {})
}
onMounted(load)
</script>
