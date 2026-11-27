<template>
  <div class="page-container">
    <div class="page-header"><h2>规格计价</h2><el-tag type="info">规格计价引擎</el-tag></div>
    <el-row :gutter="16">
      <el-col :span="10">
        <el-card>
          <template #header><span>选择产品规格</span></template>
          <el-form label-width="100px">
            <el-form-item label="产品">
              <el-select v-model="productId" filterable placeholder="请选择" style="width:100%" @change="calc">
                <el-option v-for="p in products" :key="p.id" :label="p.productName + ' (' + p.productCode + ')'" :value="p.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="计价方式">
              <el-radio-group v-model="priceType" @change="calc">
                <el-radio-button value="m2">平方米价</el-radio-button>
                <el-radio-button value="ton">吨价</el-radio-button>
                <el-radio-button value="pcs">单个价</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="印刷色数"><el-input-number v-model="printColors" :min="0" :max="6" @change="calc" /></el-form-item>
            <el-form-item label="毛利率"><el-slider v-model="profitPercent" :min="0" :max="50" show-input @change="calc" /></el-form-item>
            <el-form-item><el-button type="primary" @click="calc">计算报价</el-button></el-form-item>
          </el-form>
        </el-card>
      </el-col>
      <el-col :span="14">
        <el-card>
          <template #header><span>计价结果</span></template>
          <div v-if="result" class="result">
            <div class="price-main">
              <div class="price-label">最终报价（{{ priceTypeName }}）</div>
              <div class="price-value">{{ finalPrice }} <span>元</span></div>
            </div>
            <el-divider />
            <div class="detail-grid">
              <div class="detail-item"><span>楞型/层数</span><strong>{{ result.flute }} 楞 / {{ result.ply }}层</strong></div>
              <div class="detail-item"><span>平方米克重</span><strong>{{ result.grammagePerM2 }} g/m²</strong></div>
              <div class="detail-item"><span>原纸成本</span><strong>{{ result.paperCostM2 }} 元/m²</strong></div>
              <div class="detail-item"><span>损耗率</span><strong>{{ (result.wasteRate * 100).toFixed(1) }}%</strong></div>
              <div class="detail-item"><span>含损耗成本</span><strong>{{ result.costWithWasteM2 }} 元/m²</strong></div>
              <div class="detail-item"><span>加工费</span><strong>{{ result.processingFeeM2 }} 元/m²</strong></div>
              <div class="detail-item"><span>印刷费</span><strong>{{ result.printFeeM2 }} 元/m²</strong></div>
              <div class="detail-item"><span>平方米价</span><strong>{{ result.pricePerM2 }} 元/m²</strong></div>
              <div class="detail-item"><span>折算吨价</span><strong>{{ result.pricePerTon }} 元/吨</strong></div>
              <div class="detail-item" v-if="result.pricePerPcs"><span>单个价</span><strong>{{ result.pricePerPcs }} 元/个</strong></div>
            </div>
          </div>
          <el-empty v-else description="请选择产品并计算报价" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { baseApi, salesApi } from '../../api'

const products = ref([])
const productId = ref(null)
const priceType = ref('m2')
const printColors = ref(0)
const profitPercent = ref(15)
const result = ref(null)

const priceTypeName = computed(() => ({ m2: 'm²', ton: '吨', pcs: '个' }[priceType.value]))
const finalPrice = computed(() => {
  if (!result.value) return '-'
  return { m2: result.value.pricePerM2, ton: result.value.pricePerTon, pcs: result.value.pricePerPcs }[priceType.value] ?? '-'
})

const calc = async () => {
  if (!productId.value) return
  result.value = await salesApi.quote({
    productId: productId.value,
    priceType: priceType.value,
    printColors: printColors.value,
    profitRate: profitPercent.value / 100
  })
}
onMounted(async () => { products.value = await baseApi.productsAll() })
</script>

<style scoped>
.price-main { text-align: center; padding: 20px; background: #f0f7ff; border-radius: 8px; }
.price-label { font-size: 13px; color: #6b7280; }
.price-value { font-size: 40px; font-weight: 700; color: #2563eb; margin-top: 8px; }
.price-value span { font-size: 16px; }
.detail-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; }
.detail-item { display: flex; justify-content: space-between; padding: 8px 12px; background: #f9fafb; border-radius: 6px; font-size: 13px; }
.detail-item span { color: #6b7280; }
</style>
