<template>
  <div class="page-container">
    <div class="page-header"><h2>销售订单</h2><el-button type="primary" @click="openAdd">新建订单</el-button></div>
    <el-table :data="list" v-loading="loading" border>
      <el-table-column prop="orderNo" label="订单号" width="150" />
      <el-table-column prop="customerId" label="客户" width="100" />
      <el-table-column prop="orderDate" label="订单日期" width="120" />
      <el-table-column prop="deliveryDate" label="交期" width="120" />
      <el-table-column prop="totalAmount" label="金额" width="130" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }"><el-tag :type="statusType(row.status)">{{ statusName(row.status) }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="viewDetail(row)">明细</el-button>
          <el-button size="small" type="success" v-if="row.status === 'pending'" @click="changeStatus(row, 'producing')">投产</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" title="新建销售订单" width="700px">
      <el-form :model="order" label-width="90px">
        <el-row>
          <el-col :span="12"><el-form-item label="客户"><el-select v-model="order.customerId" style="width:100%"><el-option v-for="c in customers" :key="c.id" :label="c.name" :value="c.id" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="交期"><el-date-picker v-model="order.deliveryDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <el-divider content-position="left">订单明细</el-divider>
      <el-button size="small" type="primary" @click="addItem">添加明细</el-button>
      <el-table :data="items" style="margin-top:12px" border size="small">
        <el-table-column label="产品" min-width="180">
          <template #default="{ row }"><el-select v-model="row.productId" filterable><el-option v-for="p in products" :key="p.id" :label="p.productName" :value="p.id" /></el-select></template>
        </el-table-column>
        <el-table-column label="数量" width="120"><template #default="{ row }"><el-input-number v-model="row.quantity" :min="0" :controls="false" /></template></el-table-column>
        <el-table-column label="单位" width="80"><template #default="{ row }"><el-select v-model="row.unit"><el-option label="m²" value="m2" /><el-option label="个" value="pcs" /></el-select></template></el-table-column>
        <el-table-column label="单价" width="120"><template #default="{ row }"><el-input-number v-model="row.unitPrice" :min="0" :controls="false" /></template></el-table-column>
        <el-table-column label="操作" width="60"><template #default="{ $index }"><el-button size="small" type="danger" @click="items.splice($index,1)">删</el-button></template></el-table-column>
      </el-table>
      <template #footer><el-button @click="dialogVisible=false">取消</el-button><el-button type="primary" @click="handleSave">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="订单明细" width="600px">
      <el-table :data="detailItems" border>
        <el-table-column prop="productId" label="产品ID" />
        <el-table-column prop="quantity" label="数量" />
        <el-table-column prop="unit" label="单位" />
        <el-table-column prop="unitPrice" label="单价" />
        <el-table-column prop="amount" label="金额" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { salesApi, baseApi } from '../../api'

const list = ref([]); const loading = ref(false)
const customers = ref([]); const products = ref([])
const dialogVisible = ref(false); const detailVisible = ref(false)
const detailItems = ref([])
const order = reactive({ customerId: null, deliveryDate: null })
const items = ref([])

const statusName = s => ({ pending: '待处理', ordered: '已下单', producing: '生产中', done: '已完成' }[s] || s)
const statusType = s => ({ pending: 'warning', ordered: 'info', producing: 'primary', done: 'success' }[s] || '')
const load = async () => { loading.value = true; try { const r = await salesApi.orders({ size: 100 }); list.value = r.records || [] } finally { loading.value = false } }
const openAdd = () => { Object.assign(order, { customerId: null, deliveryDate: null }); items.value = []; dialogVisible.value = true }
const addItem = () => items.value.push({ productId: null, quantity: 1, unit: 'm2', unitPrice: 0 })
const handleSave = async () => {
  await salesApi.create({ order: { ...order }, items: items.value })
  ElMessage.success('创建成功'); dialogVisible.value = false; load()
}
const viewDetail = async row => { const d = await salesApi.detail(row.id); detailItems.value = d.items || []; detailVisible.value = true }
const changeStatus = async (row, status) => { await salesApi.updateStatus(row.id, status); ElMessage.success('状态已更新'); load() }
onMounted(async () => { load(); customers.value = await baseApi.partnersAll('customer'); products.value = await baseApi.productsAll() })
</script>
