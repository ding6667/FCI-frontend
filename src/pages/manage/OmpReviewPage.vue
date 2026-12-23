<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { listReviews, getReview, replyReview, deleteReview } from '@/api/biz/omp'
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
const toDT = (v: unknown) => { const s = str(v); return s ? s.replace('T', ' ').slice(0, 19) : '—' }
const ISSUE_TYPE: Record<string, string> = { BAD_FRUIT: '坏果', SHORT_WEIGHT: '缺重', DAMAGE: '破损', NONE: '无' }

const store = useAppStore()
const loading = ref(false)
const rows = ref<Rec[]>([])
const page = reactive({ current: 1, size: 10, total: 0, pages: 0 })
const filters = reactive<{ storeId: string; skuId: string; visibleFlag: string }>({
  storeId: String(store.currentStoreId || '1'), skuId: '', visibleFlag: '1',
})

const load = async () => {
  loading.value = true
  try {
    const res = await listReviews({
      current: page.current,
      size: page.size,
      storeId: filters.storeId.trim() === '' ? undefined : Number(filters.storeId),
      skuId: filters.skuId.trim() === '' ? undefined : Number(filters.skuId),
      visibleFlag: filters.visibleFlag === '' ? undefined : Number(filters.visibleFlag),
    })
    rows.value = listOf(res, 'records')
    const r = asRecord(res)
    page.total = num(r.total)
    page.pages = num(r.pages)
    page.current = num(r.pageNum, page.current)
  } catch (e) {
    rows.value = []
    page.total = 0
    page.pages = 0
    store.showToast(`评价加载失败：${(e as Error).message}`, true)
  } finally {
    loading.value = false
  }
}
const search = () => { page.current = 1; load() }
const goto = (p: number) => {
  if (p < 1) return
  if (page.pages > 0 && p > page.pages) return
  page.current = p
  load()
}

const stats = computed(() => {
  const list = rows.value
  const scored = list.filter((r) => num(r.scoreQuality) > 0)
  const avg = scored.length ? (scored.reduce((s, r) => s + num(r.scoreQuality), 0) / scored.length) : 0
  return {
    avg: avg.toFixed(1),
    pending: list.filter((r) => !str(r.replyContent)).length,
    bad: list.filter((r) => num(r.scoreQuality) > 0 && num(r.scoreQuality) <= 2).length,
  }
})
const replied = (r: Rec) => !!str(r.replyContent)

/* 详情 */
const showDetail = ref(false)
const detail = ref<Rec | null>(null)
const detailLoading = ref(false)
const openDetail = async (row: Rec) => {
  showDetail.value = true
  detail.value = row
  detailLoading.value = true
  try {
    detail.value = asRecord(await getReview(str(row.id)))
  } catch (e) {
    store.showToast(`详情加载失败：${(e as Error).message}`, true)
  } finally {
    detailLoading.value = false
  }
}

/* 回复 */
const showReply = ref(false)
const replying = ref(false)
const replyTarget = ref<Rec | null>(null)
const replyContent = ref('')
const openReply = (row: Rec) => {
  replyTarget.value = row
  replyContent.value = str(row.replyContent)
  showReply.value = true
}
const submitReply = async () => {
  if (!replyTarget.value) return
  if (!replyContent.value.trim()) { store.showToast('请填写回复内容', true); return }
  replying.value = true
  try {
    await replyReview(str(replyTarget.value.id), { replyContent: replyContent.value.trim() })
    store.showToast('回复已提交')
    showReply.value = false
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  } finally {
    replying.value = false
  }
}

/* 删除 */
const removeRow = async (row: Rec) => {
  if (!window.confirm(`确认删除评价 #${str(row.id)}（会员 ${str(row.memberId)}）？`)) return
  try {
    await deleteReview(str(row.id))
    store.showToast('评价已删除')
    await load()
  } catch (e) {
    store.showToast((e as Error).message, true)
  }
}

onMounted(load)
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">OMP · REVIEW</p>
        <h1 class="page-title">平台评价</h1>
        <p class="page-desc">查看线上购买评价的品质、配送与服务评分，进行门店回复与问题处理。</p>
      </div>
      <div class="page-actions"><button class="btn btn-ghost" @click="load"><Icon name="i-refresh" />刷新</button></div>
    </div>

    <div class="ops-stat-grid">
      <div class="ops-stat"><span>评价总数</span><b>{{ page.total }}<small>条</small></b></div>
      <div class="ops-stat green"><span>本页平均品质分</span><b>{{ stats.avg }}<small>分</small></b></div>
      <div class="ops-stat warn"><span>本页待回复</span><b>{{ stats.pending }}<small>条</small></b></div>
      <div class="ops-stat red"><span>本页低分(≤2)</span><b>{{ stats.bad }}<small>条</small></b></div>
    </div>

    <section class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">购买评价</div></div>
      <div class="panel-body">
        <div class="filter-row" style="display:flex;gap:8px;flex-wrap:wrap;align-items:center">
          <input class="field" style="width:110px" v-model="filters.storeId" placeholder="门店ID" />
          <input class="field" style="width:110px" v-model="filters.skuId" placeholder="SKU ID" />
          <select class="field" style="width:140px" v-model="filters.visibleFlag" @change="search">
            <option value="">全部展示状态</option>
            <option value="1">展示</option>
            <option value="0">隐藏</option>
          </select>
          <button class="btn btn-primary btn-sm" @click="search">查询</button>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>ID</th><th>门店</th><th>SKU</th><th>会员</th><th>品质</th><th>配送</th><th>服务</th>
                <th>问题类型</th><th>内容</th><th>回复</th><th>展示</th><th>创建时间</th>
                <th style="text-align:right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="r in rows" :key="str(r.id)">
                <td><b>{{ str(r.id) }}</b></td>
                <td>{{ str(r.storeId) }}</td>
                <td>{{ str(r.skuId) }}</td>
                <td>{{ str(r.memberId) }}</td>
                <td>{{ str(r.scoreQuality, '—') }}</td>
                <td>{{ str(r.scoreDelivery, '—') }}</td>
                <td>{{ str(r.scoreService, '—') }}</td>
                <td>{{ ISSUE_TYPE[str(r.issueType)] ?? str(r.issueType, '—') }}</td>
                <td style="max-width:200px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap" :title="str(r.content)">{{ str(r.content, '—') }}</td>
                <td><span class="tag" :class="replied(r) ? 'tag-green' : 'tag-amber'">{{ replied(r) ? '已回复' : '待回复' }}</span></td>
                <td><span class="tag" :class="num(r.visibleFlag) === 1 ? 'tag-green' : 'tag-soft'">{{ num(r.visibleFlag) === 1 ? '展示' : '隐藏' }}</span></td>
                <td>{{ toDT(r.createTime) }}</td>
                <td style="text-align:right">
                  <button class="action-link" @click="openDetail(r)">详情</button>
                  <button class="action-link" @click="openReply(r)">{{ replied(r) ? '改回复' : '回复' }}</button>
                  <button class="action-link red" @click="removeRow(r)">删除</button>
                </td>
              </tr>
              <tr v-if="loading"><td colspan="13"><div class="table-empty">加载中…</div></td></tr>
              <tr v-if="!loading && !rows.length"><td colspan="13"><div class="table-empty">暂无评价</div></td></tr>
            </tbody>
          </table>
        </div>

        <div class="pager" style="display:flex;justify-content:flex-end;align-items:center;gap:8px;padding:10px 0">
          <span style="color:var(--muted);font-size:12px">共 {{ page.total }} 条</span>
          <button class="btn btn-ghost btn-sm" :disabled="page.current <= 1" @click="goto(page.current - 1)">上一页</button>
          <span style="font-size:12px">{{ page.current }} / {{ page.pages || 1 }}</span>
          <button class="btn btn-ghost btn-sm" :disabled="page.pages > 0 && page.current >= page.pages" @click="goto(page.current + 1)">下一页</button>
        </div>
      </div>
    </section>

    <ModalShell v-if="showDetail" :on-close="() => (showDetail = false)" width="600px">
      <ModalHead kicker="REVIEW DETAIL" :title="`评价详情 #${str(detail?.id)}`" :on-close="() => (showDetail = false)" />
      <div class="modal-body">
        <div v-if="detailLoading" class="table-empty">加载中…</div>
        <table v-else class="data-table">
          <tbody>
            <tr><th style="width:120px;text-align:left">订单 / 行</th><td>{{ str(detail?.orderId, '—') }} / {{ str(detail?.orderItemId, '—') }}</td></tr>
            <tr><th style="text-align:left">门店 / SKU / 会员</th><td>{{ str(detail?.storeId, '—') }} / {{ str(detail?.skuId, '—') }} / {{ str(detail?.memberId, '—') }}</td></tr>
            <tr><th style="text-align:left">评分(品质/配送/服务)</th><td>{{ str(detail?.scoreQuality, '—') }} / {{ str(detail?.scoreDelivery, '—') }} / {{ str(detail?.scoreService, '—') }}</td></tr>
            <tr><th style="text-align:left">问题类型</th><td>{{ ISSUE_TYPE[str(detail?.issueType)] ?? str(detail?.issueType, '—') }}</td></tr>
            <tr><th style="text-align:left">评价内容</th><td>{{ str(detail?.content, '—') }}</td></tr>
            <tr><th style="text-align:left">图片地址</th><td style="word-break:break-all">{{ str(detail?.imageJson, '—') }}</td></tr>
            <tr><th style="text-align:left">门店回复</th><td>{{ str(detail?.replyContent, '—') }}</td></tr>
            <tr><th style="text-align:left">回复时间</th><td>{{ toDT(detail?.replyTime) }}</td></tr>
            <tr><th style="text-align:left">关联工单ID</th><td>{{ str(detail?.ticketId, '—') }}</td></tr>
            <tr><th style="text-align:left">创建时间</th><td>{{ toDT(detail?.createTime) }}</td></tr>
          </tbody>
        </table>
      </div>
      <ModalFoot><button class="btn btn-ghost" @click="showDetail = false">关闭</button></ModalFoot>
    </ModalShell>

    <ModalShell v-if="showReply" :on-close="() => (showReply = false)" width="560px">
      <ModalHead kicker="REPLY" :title="`回复评价 #${str(replyTarget?.id)}`" :on-close="() => (showReply = false)">
        <template #sub>评价内容：{{ str(replyTarget?.content, '—') }}</template>
      </ModalHead>
      <div class="modal-body">
        <label><span class="field-label">回复内容 *</span>
          <textarea class="field" rows="4" v-model="replyContent" placeholder="输入门店回复内容"></textarea>
        </label>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="showReply = false">取消</button>
        <button class="btn btn-primary" :disabled="replying" @click="submitReply">{{ replying ? '提交中…' : '提交回复' }}</button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>