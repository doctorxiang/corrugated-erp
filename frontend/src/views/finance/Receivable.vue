<template>
  <div class="page-container">
    <div class="page-header">
      <h2>应收账款</h2>
      <div>
        <el-select v-model="filterStatus" placeholder="全部状态" clearable size="default" style="width:140px;margin-right:8px" @change="load">
          <el-option label="未收款" value="unpaid" />
          <el-option label="部分收款" value="partial" />
          <el-option label="已收清" value="paid" />
        </el-select>
        <el-button @click="load">刷新</el-button>
      </div>
    </div>

    <el-table :data="list" v-loading="loading" border>
      <el-table-column prop="arNo" label="应收单号" width="150" />
      <el-table-column label="客户" min-width="150">
        <template #default="{ row }">{{ partnerName(row.customerId) }}</template>
      </el-table-column>
      <el-table-column label="来源" width="110">
        <template #default="{ row }">
          <el-tag size="small" :type="row.sourceType === 'sale' ? 'primary' : 'info'">
            {{ row.sourceType === 'sale' ? '销售订单' : '手工录入' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="amount" label="应收金额" width="120" align="right">
        <template #default="{ row }">¥{{ money(row.amount) }}</template>
      </el-table-column>
      <el-table-column prop="receivedAmount" label="已收" width="110" align="right">
        <template #default="{ row }">¥{{ money(row.receivedAmount) }}</template>
      </el-table-column>
      <el-table-column prop="balance" label="未收余额" width="120" align="right">
        <template #default="{ row }"><span style="color:#dc2626;font-weight:600">¥{{ money(row.balance) }}</span></template>
      </el-table-column>
      <el-table-column prop="dueDate" label="到期日" width="120" />
      <el-table-column label="逾期" width="110">
        <template #default="{ row }">
          <el-tag v-if="overdueDays(row) > 0" type="danger" size="small">逾期{{ overdueDays(row) }}天</el-tag>
          <span v-else style="color:#9ca3af">-</span>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ statusName(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="110" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="primary" :disabled="row.status === 'paid'" @click="openReceive(row)">收款</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination style="margin-top:16px;justify-content:flex-end" background layout="total, prev, pager, next"
      :total="total" :page-size="size" :current-page="page" @current-change="p => { page = p; load() }" />

    <el-dialog v-model="dialogVisible" title="登记收款" width="480px">
      <el-alert type="info" :closable="false" style="margin-bottom:16px"
        :title="`${current?.arNo}｜客户：${partnerName(current?.customerId)}｜未收：¥${money(current?.balance)}`" />
      <el-form :model="form" label-width="100px">
        <el-form-item label="收款金额"><el-input-number v-model="form.amount" :min="0.01" :max="Number(current?.balance || 0)" :precision="2" style="width:100%" /></el-form-item>
        <el-form-item label="收款方式">
          <el-select v-model="form.method" style="width:100%">
            <el-option label="银行转账" value="bank" /><el-option label="现金" value="cash" /><el-option label="承兑汇票" value="acceptance" />
          </el-select>
        </el-form-item>
        <el-form-item label="收款日期"><el-date-picker v-model="form.payDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="submitReceive">确认收款</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { financeApi, baseApi } from '../../api'

const list = ref([]); const total = ref(0); const page = ref(1); const size = 20
const loading = ref(false); const filterStatus = ref('')
const partners = ref([])
const dialogVisible = ref(false); const saving = ref(false)
const current = ref(null)
const form = reactive({ amount: 0, method: 'bank', payDate: new Date().toISOString().slice(0, 10), remark: '' })

const money = v => Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const partnerName = id => partners.value.find(p => p.id === id)?.name || ('客户#' + id)
const statusName = s => ({ unpaid: '未收款', partial: '部分收款', paid: '已收清' }[s] || s)
const statusType = s => ({ unpaid: 'danger', partial: 'warning', paid: 'success' }[s] || 'info')
const overdueDays = row => {
  if (!row.dueDate || Number(row.balance) <= 0) return 0
  const diff = Math.floor((Date.now() - new Date(row.dueDate).getTime()) / 86400000)
  return diff > 0 ? diff : 0
}

const load = async () => {
  loading.value = true
  try {
    const r = await financeApi.ar({ page: page.value, size, status: filterStatus.value || undefined })
    list.value = r.records || []; total.value = r.total || 0
  } finally { loading.value = false }
}
const openReceive = row => {
  current.value = row
  form.amount = Number(row.balance)
  form.method = 'bank'; form.payDate = new Date().toISOString().slice(0, 10); form.remark = ''
  dialogVisible.value = true
}
const submitReceive = async () => {
  saving.value = true
  try {
    await financeApi.receive({ arId: current.value.id, ...form })
    ElMessage.success('收款成功，已核销')
    dialogVisible.value = false
    load()
  } finally { saving.value = false }
}
onMounted(async () => {
  partners.value = await baseApi.partnersAll('customer')
  load()
})
</script>
