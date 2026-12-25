<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import Icon from '@/components/Icon.vue'
import {
  listCategories, saveCategory,
  listProducts, saveProduct, onShelfProduct, offShelfProduct,
  listSkusByProduct, saveSku, onShelfSku, offShelfSku,
  listPricePlans, savePricePlan, listGradeStandards, listGradeStandardAdmin,
} from '@/api/biz/art'
import { useAppStore } from '@/store/useAppStore'

type Rec = Record<string, unknown>
const asRecord = (v: unknown): Rec => (v && typeof v === 'object' ? (v as Rec) : {})
const listOf = (v: unknown, ...keys: string[]): Rec[] => {
  if (Array.isArray(v)) return v as Rec[]
  const r = asRecord(v)
  for (const k of keys) if (Array.isArray(r[k])) return r[k] as Rec[]
  if (Array.isArray(r.records)) return r.records as Rec[]
  return []
}
const num = (v: unknown, d = 0) => { const n = Number(v); return Number.isFinite(n) ? n : d }
const str = (v: unknown, d = '') => (v === null || v === undefined ? d : String(v))

const store = useAppStore()
const STATUS: Record<number, string> = { 0: '草稿', 1: '在库', 2: '销售中', 3: '已下架' }

const route = useRoute()
const TAB_KEYS = ['products', 'categories', 'pricing'] as const
const initialTab = TAB_KEYS.includes(String(route.query.tab) as typeof TAB_KEYS[number])
  ? String(route.query.tab) as typeof TAB_KEYS[number] : 'products'
const tab = ref<'products' | 'categories' | 'pricing'>(initialTab)
watch(() => route.query.tab, (v) => {
  if (TAB_KEYS.includes(String(v) as typeof TAB_KEYS[number])) tab.value = String(v) as typeof TAB_KEYS[number]
})
const loading = ref(false)

/* ---------------- 商品 ---------------- */
const categories = ref<Rec[]>([])
const categoryId = ref<string>('')
const productStatus = ref<string>('')
const keyword = ref('')
const products = ref<Rec[]>([])
const productForm = reactive<Rec>({})
const showProductForm = ref(false)

const showGradeStandards = async () => {
  try {
    const data = await listGradeStandardAdmin(Number(categoryId.value) || undefined)
    const rows = listOf(data)
    const text = rows.map((r) => `${str(r.gradeCode)}/${str(r.gradeName)}×${str(r.priceFactor)}`).join('、')
    store.showToast(rows.length ? `分级标准 ${rows.length} 条：${text}` : '当前分类暂无分级标准')
  } catch (e) { store.showToast(`分级标准加载失败：${(e as Error).message}`, true) }
}

const loadCategories = async () => {
  try {
    categories.value = listOf(await listCategories(0))
    if (!categoryId.value && categories.value.length) categoryId.value = str(categories.value[0].id)
  } catch (e) { store.showToast(`分类加载失败：${(e as Error).message}`, true) }
}
const loadProducts = async () => {
  if (!categoryId.value) { products.value = []; return }
  loading.value = true
  try {
    const data = await listProducts({ categoryId: categoryId.value, status: productStatus.value || 2, keyword: keyword.value, page: 0, size: 100 })
    products.value = listOf(data, 'content')
  } catch (e) { products.value = []; store.showToast(`商品加载失败：${(e as Error).message}`, true) }
  finally { loading.value = false }
}
const openProductForm = (row?: Rec) => {
  Object.keys(productForm).forEach((k) => delete productForm[k])
  if (row) Object.assign(productForm, { id: row.id, categoryId: row.categoryId, productCode: row.productCode, productName: row.productName, pinyinCode: row.pinyinCode, shelfLifeDays: row.shelfLifeDays, status: row.status })
  else Object.assign(productForm, { categoryId: Number(categoryId.value) || undefined, status: 1, shelfLifeDays: 7 })
  showProductForm.value = true
}
const submitProduct = async () => {
  if (!productForm.productCode || !productForm.productName) { store.showToast('请填写商品编码与名称', true); return }
  try {
    await saveProduct({ ...productForm, categoryId: Number(productForm.categoryId), isFresh: 1, shelfLifeDays: Number(productForm.shelfLifeDays) || undefined })
    showProductForm.value = false
    store.showToast('商品已保存')
    await loadProducts()
  } catch (e) { store.showToast((e as Error).message, true) }
}
const toggleShelf = async (row: Rec) => {
  try {
    if (num(row.status) === 2) { await offShelfProduct(str(row.id), '管理端下架'); store.showToast('已下架') }
    else { await onShelfProduct(str(row.id)); store.showToast('已上架') }
    await loadProducts()
  } catch (e) { store.showToast((e as Error).message, true) }
}

/* ---------------- 分类 ---------------- */
const categoryForm = reactive<Rec>({ parentId: 0, status: 1, nearExpiryDays: 2, sortOrder: 0 })
const showCategoryForm = ref(false)
const submitCategory = async () => {
  if (!categoryForm.categoryName || !categoryForm.categoryCode) { store.showToast('请填写分类名称与编码', true); return }
  try {
    await saveCategory({ ...categoryForm, parentId: Number(categoryForm.parentId) || 0 })
    showCategoryForm.value = false
    store.showToast('分类已保存')
    await loadCategories()
  } catch (e) { store.showToast((e as Error).message, true) }
}

/* ---------------- SKU / 价格 ---------------- */
const skus = ref<Rec[]>([])
const skuId = ref<string>('')
const pricePlans = ref<Rec[]>([])
const grades = ref<Rec[]>([])
const priceForm = reactive<Rec>({ priceType: 1, price: 0, priority: 1 })
const showPriceForm = ref(false)

const loadSkus = async (productId: string) => {
  skus.value = []
  skuId.value = ''
  if (!productId) return
  try { skus.value = listOf(await listSkusByProduct(productId)); if (skus.value.length) { skuId.value = str(skus.value[0].id); await loadPrice() } }
  catch (e) { store.showToast(`SKU 加载失败：${(e as Error).message}`, true) }
}
const loadPrice = async () => {
  if (!skuId.value) return
  try {
    pricePlans.value = listOf(await listPricePlans(skuId.value))
    const p = products.value.find((x) => str(x.id) === str(productForm.pricingProductId))
    const cid = p ? num(p.categoryId) : num(categories.value[0]?.id)
    if (cid) grades.value = listOf(await listGradeStandards(cid))
  } catch (e) { store.showToast(`价格方案加载失败：${(e as Error).message}`, true) }
}
const submitPrice = async () => {
  if (!skuId.value) { store.showToast('先选择 SKU', true); return }
  const start = priceForm.effectStart ? new Date(String(priceForm.effectStart)).toISOString() : new Date().toISOString()
  const end = priceForm.effectEnd ? new Date(String(priceForm.effectEnd)).toISOString() : new Date(Date.now() + 86400000).toISOString()
  try {
    await savePricePlan({ skuId: Number(skuId.value), priceType: Number(priceForm.priceType) || 1, price: Number(priceForm.price) || 0, discountRate: priceForm.discountRate ? Number(priceForm.discountRate) : undefined, effectStart: start, effectEnd: end, priority: Number(priceForm.priority) || 1, status: 1 })
    showPriceForm.value = false
    store.showToast('价格方案已保存')
    await loadPrice()
  } catch (e) { store.showToast((e as Error).message, true) }
}
const toggleSku = async (row: Rec) => {
  try {
    if (num(row.status) === 2) { await offShelfSku(str(row.id)); store.showToast('SKU 已下架') }
    else { await onShelfSku(str(row.id)); store.showToast('SKU 已上架') }
    await loadSkus(str(productForm.pricingProductId))
  } catch (e) { store.showToast((e as Error).message, true) }
}

onMounted(async () => { await loadCategories(); await loadProducts() })
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">PRODUCT MASTER · BR-01 / BR-09</p>
        <h1 class="page-title">商品维护</h1>
        <p class="page-desc">商品档案、分类、SKU 与价格方案统一维护；上架方可销售，价格方案按类型生效。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-ghost" @click="showGradeStandards">分级标准</button>
        <button class="btn btn-ghost" @click="loadCategories(); loadProducts()"><Icon name="i-refresh" />刷新</button>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <button :class="['filter-chip', tab === 'products' ? 'active' : '']" @click="tab = 'products'">商品</button>
        <button :class="['filter-chip', tab === 'categories' ? 'active' : '']" @click="tab = 'categories'">分类</button>
        <button :class="['filter-chip', tab === 'pricing' ? 'active' : '']" @click="tab = 'pricing'">SKU 价格</button>
      </div>
    </div>

    <!-- 商品 -->
    <section v-if="tab === 'products'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">商品列表</div>
        <button class="btn btn-primary btn-sm" @click="openProductForm()">新增商品</button>
      </div>
      <div class="panel-body">
        <div class="filter-row">
          <select class="field" style="width:180px" v-model="categoryId" @change="loadProducts">
            <option value="">选择分类</option>
            <option v-for="c in categories" :key="str(c.id)" :value="str(c.id)">{{ str(c.categoryName) }}</option>
          </select>
          <select class="field" style="width:150px" v-model="productStatus" @change="loadProducts">
            <option value="">全部状态</option>
            <option value="0">草稿</option><option value="1">在库</option><option value="2">销售中</option><option value="3">已下架</option>
          </select>
          <input class="field" style="width:200px" placeholder="商品名称关键词" v-model="keyword" @keydown.enter="loadProducts" />
          <button class="btn btn-ghost" @click="loadProducts">查询</button>
        </div>
        <div v-if="showProductForm" class="panel" style="padding:12px;margin:10px 0">
          <div class="form-grid">
            <label><span class="field-label">分类</span><select class="field" v-model="productForm.categoryId"><option v-for="c in categories" :key="str(c.id)" :value="c.id">{{ str(c.categoryName) }}</option></select></label>
            <label><span class="field-label">商品编码</span><input class="field" v-model="productForm.productCode" /></label>
            <label><span class="field-label">商品名称</span><input class="field" v-model="productForm.productName" /></label>
            <label><span class="field-label">拼音码</span><input class="field" v-model="productForm.pinyinCode" /></label>
            <label><span class="field-label">保质期(天)</span><input class="field" type="number" v-model.number="productForm.shelfLifeDays" /></label>
            <label><span class="field-label">状态</span><select class="field" v-model="productForm.status"><option value="0">草稿</option><option value="1">在库</option><option value="2">销售中</option></select></label>
          </div>
          <div style="margin-top:10px"><button class="btn btn-ghost" @click="showProductForm=false">取消</button><button class="btn btn-primary" style="margin-left:8px" @click="submitProduct">保存</button></div>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>商品名称</th><th>编码</th><th>分类</th><th>状态</th><th style="text-align:right">操作</th></tr></thead>
            <tbody>
              <tr v-for="p in products" :key="str(p.id)">
                <td><b>{{ str(p.productName) }}</b></td>
                <td><span class="num">{{ str(p.productCode) }}</span></td>
                <td>{{ str(p.categoryName, '分类' + str(p.categoryId)) }}</td>
                <td><span class="tag">{{ STATUS[num(p.status)] ?? num(p.status) }}</span></td>
                <td><div class="row-actions">
                  <button class="action-link" @click="openProductForm(p)">编辑</button>
                  <button class="action-link" @click="toggleShelf(p)">{{ num(p.status) === 2 ? '下架' : '上架' }}</button>
                  <button class="action-link" @click="tab='pricing'; productForm.pricingProductId = p.id; loadSkus(str(p.id))">SKU/价格</button>
                </div></td>
              </tr>
              <tr v-if="!loading && !products.length"><td colspan="5"><div class="table-empty">该分类下暂无商品</div></td></tr>
              <tr v-if="loading"><td colspan="5"><div class="table-empty">加载中…</div></td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <!-- 分类 -->
    <section v-if="tab === 'categories'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">商品分类</div>
        <button class="btn btn-primary btn-sm" @click="showCategoryForm = true">新增分类</button>
      </div>
      <div class="panel-body">
        <div v-if="showCategoryForm" class="panel" style="padding:12px;margin-bottom:10px">
          <div class="form-grid">
            <label><span class="field-label">父分类ID</span><input class="field" type="number" v-model.number="categoryForm.parentId" /></label>
            <label><span class="field-label">分类名称</span><input class="field" v-model="categoryForm.categoryName" /></label>
            <label><span class="field-label">分类编码</span><input class="field" v-model="categoryForm.categoryCode" /></label>
            <label><span class="field-label">临期阈值(天)</span><input class="field" type="number" v-model.number="categoryForm.nearExpiryDays" /></label>
            <label><span class="field-label">排序</span><input class="field" type="number" v-model.number="categoryForm.sortOrder" /></label>
          </div>
          <div style="margin-top:10px"><button class="btn btn-ghost" @click="showCategoryForm=false">取消</button><button class="btn btn-primary" style="margin-left:8px" @click="submitCategory">保存</button></div>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>分类名称</th><th>编码</th><th>临期阈值</th><th>状态</th></tr></thead>
            <tbody>
              <tr v-for="c in categories" :key="str(c.id)"><td>{{ str(c.categoryName) }}</td><td>{{ str(c.categoryCode) }}</td><td>{{ str(c.nearExpiryDays) }} 天</td><td>{{ num(c.status) === 1 ? '启用' : '停用' }}</td></tr>
              <tr v-if="!categories.length"><td colspan="4"><div class="table-empty">暂无分类</div></td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <!-- SKU 价格 -->
    <section v-if="tab === 'pricing'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">SKU 与价格方案</div></div>
      <div class="panel-body">
        <div class="filter-row">
          <select class="field" style="width:220px" :value="str(productForm.pricingProductId)" @change="productForm.pricingProductId = ($event.target as HTMLSelectElement).value; loadSkus(($event.target as HTMLSelectElement).value)">
            <option value="">选择商品</option>
            <option v-for="p in products" :key="str(p.id)" :value="str(p.id)">{{ str(p.productName) }}</option>
          </select>
          <select class="field" style="width:200px" v-model="skuId" @change="loadPrice">
            <option value="">选择 SKU</option>
            <option v-for="s in skus" :key="str(s.id)" :value="str(s.id)">{{ str(s.skuCode) }} · ¥{{ str(s.price) }}</option>
          </select>
          <button class="btn btn-primary btn-sm" @click="showPriceForm = true">新增价格方案</button>
        </div>
        <div v-if="showPriceForm" class="panel" style="padding:12px;margin:10px 0">
          <div class="form-grid">
            <label><span class="field-label">价格类型</span><select class="field" v-model="priceForm.priceType"><option value="1">标准价</option><option value="2">会员价</option><option value="3">活动价</option><option value="4">临期价</option></select></label>
            <label><span class="field-label">到手价</span><input class="field" type="number" v-model.number="priceForm.price" /></label>
            <label><span class="field-label">生效开始</span><input class="field" type="datetime-local" v-model="priceForm.effectStart" /></label>
            <label><span class="field-label">生效结束</span><input class="field" type="datetime-local" v-model="priceForm.effectEnd" /></label>
            <label><span class="field-label">优先级</span><input class="field" type="number" v-model.number="priceForm.priority" /></label>
          </div>
          <div style="margin-top:10px"><button class="btn btn-ghost" @click="showPriceForm=false">取消</button><button class="btn btn-primary" style="margin-left:8px" @click="submitPrice">保存</button></div>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>SKU 编码</th><th>规格</th><th>标准价</th><th>状态</th><th style="text-align:right">操作</th></tr></thead>
            <tbody>
              <tr v-for="s in skus" :key="str(s.id)"><td>{{ str(s.skuCode) }}</td><td>{{ str(s.specJson, '—') }}</td><td>¥{{ str(s.price) }}</td><td>{{ num(s.status) === 2 ? '销售中' : '未上架' }}</td><td><button class="action-link" @click="toggleSku(s)">{{ num(s.status) === 2 ? '下架' : '上架' }}</button></td></tr>
              <tr v-if="!skus.length"><td colspan="5"><div class="table-empty">该商品暂无 SKU</div></td></tr>
            </tbody>
          </table>
        </div>
        <div class="panel-title" style="margin:14px 0 6px">价格方案</div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>类型</th><th>价格</th><th>折扣率</th><th>优先级</th><th>状态</th></tr></thead>
            <tbody>
              <tr v-for="pp in pricePlans" :key="str(pp.id)"><td>{{ num(pp.priceType) }}</td><td>¥{{ str(pp.price) }}</td><td>{{ str(pp.discountRate, '—') }}</td><td>{{ str(pp.priority) }}</td><td>{{ num(pp.status) === 1 ? '生效' : '停用' }}</td></tr>
              <tr v-if="!pricePlans.length"><td colspan="5"><div class="table-empty">暂无价格方案</div></td></tr>
            </tbody>
          </table>
        </div>
        <div class="panel-title" style="margin:14px 0 6px">分级标准</div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>等级</th><th>说明</th></tr></thead>
            <tbody>
              <tr v-for="g in grades" :key="str(g.grade)"><td>{{ str(g.grade) }}</td><td>{{ str(g.description) }}</td></tr>
              <tr v-if="!grades.length"><td colspan="2"><div class="table-empty">暂无分级标准</div></td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>
  </section>
</template>