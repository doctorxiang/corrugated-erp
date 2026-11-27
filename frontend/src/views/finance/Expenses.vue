<template>
  <div class="page-container">
    <div class="page-header">
      <h2>费用管理</h2>
      <div>
        <el-select v-model="filterCategory" placeholder="全部类别" clearable style="width:140px;margin-right:8px" @change="load">
          <el-option v-for="(name, key) in categoryMap" :key="key" :label="name" :value="key" />
        </el-select>
        <el-button type="primary" @click="openAdd">新增费用</el-button>
      </div>
    </div>

    <el-table :data="list" v-loading="loading" border>
      <el-table-column prop="expenseNo" label="费用单号" width="150" />
      <el-table-column label="类别" width="110">
        <template #default="{ row }"><el-tag size="small">{{ categoryMap[row.category] || row.category }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="amount" label="金额" width="130" align="right">
        <template #default="{ row }">¥{{ money(row.amount) }}</template>
      </el-table-column>
      <el-table-column prop="expenseDate" label="日期" width="120" />
      <el-table-column prop="department" label="部门" width="120" />
      <el-table-column prop="remark" label="说明" min-width="160" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 'approved' ? 'success' : 'warning'" size="small">
            {{ row.status === 'approved' ? '已审批' : '待审批' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="success" :disabled="row.status === 'approved'" @click="approve(row)">审批</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination style="margin-top:16px;justify-content:flex-end" background layout="total, prev, pager, next"
      :total="total" :page-size="size" :current-page="page" @current-change="p => { page = p; load() }" />

    <el-dialog v-model="dialogVisible" title="新增费用" width="480px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="类别">
          <el-select v-model="form.category" style="width:100%">
            <el-option v-for="(name, key) in categoryMap" :key="key" :label="name" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item label="金额"><el-input-number v-model="form.amount" :min="0" :precision="2" style="width:100%" /></el-form-item>
        <el-form-item label="日期"><el-date-picker v-model="form.expenseDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="部门"><el-input v-model="form.department" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { financeApi } from '../../api'

const categoryMap = { office: '办公费', travel: '差旅费', transport: '运输费', repair: '维修费', other: '其他' }
const list = ref([]); const total = ref(0); const page = ref(1); const size = 20
const loading = ref(false); const filterCategory = ref('')
const dialogVisible = ref(false); const saving = ref(false)
const form = reactive({ category: 'office', amount: 0, expenseDate: new Date().toISOString().slice(0, 10), department: '', remark: '' })

const money = v => Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })

const load = async () => {
  loading.value = true
  try {
    const r = await financeApi.expenses({ page: page.value, size, category: filterCategory.value || undefined })
    list.value = r.records || []; total.value = r.total || 0
  } finally { loading.value = false }
}
const openAdd = () => {
  Object.assign(form, { category: 'office', amount: 0, expenseDate: new Date().toISOString().slice(0, 10), department: '', remark: '' })
  dialogVisible.value = true
}
const save = async () => {
  if (!form.amount || form.amount <= 0) { ElMessage.warning('请输入金额'); return }
  saving.value = true
  try {
    await financeApi.saveExpense({ ...form })
    ElMessage.success('保存成功'); dialogVisible.value = false; load()
  } finally { saving.value = false }
}
const approve = async row => { await financeApi.approveExpense(row.id); ElMessage.success('已审批'); load() }
const remove = row => ElMessageBox.confirm(`确认删除费用单 ${row.expenseNo}?`, '提示', { type: 'warning' }).then(async () => {
  await financeApi.deleteExpense(row.id); ElMessage.success('已删除'); load()
}).catch(() => {})
onMounted(load)
</script>
