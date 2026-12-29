/**
 * 门店台领域模型定义。
 * 字段命名与《项目立项书》中的统一数据口径保持一致，后续对接后端接口时
 * 只需替换 src/api 下的实现，页面层无需改动。
 */

export type LevelKey = 'NORMAL' | 'SILVER' | 'GOLD' | 'PLATINUM'

export interface LevelInfo {
  name: string
  short: string
  discount: number
  threshold: number
  pointsRate: number
  cls: string
}

export interface Member {
  id: string
  name: string
  phone: string
  /** 脱敏手机号，列表展示用 */
  mask: string
  level: LevelKey
  points: number
  coupons: number
  growth: number
  monthOrders: number
  monthSpend: number
  tags: string[]
  last: string
  joined: string
}

export interface Product {
  id: string
  name: string
  cat: string
  price: number
  /** 是否散称计价（每 500g） */
  loose: boolean
  tare?: number
  batch: string
  /** 剩余效期（天） */
  remain: number
  /** 展示用库存文案，如 "39.4kg" */
  stock: string
  icon: string
  /** 真实商品主图 URL（后端 art_product.main_image_url，如 /api/omp/m/res/products/9004.jpg）；缺省时回退 icon 的 SVG 插画 */
  image?: string
  pinyin: string
  barcode: string
  nearExpiry?: boolean
}

export interface PosCoupon {
  id: string
  title: string
  amount?: number
  rate?: number
  threshold: number
  scope: string
  /** 不可用原因，存在即置灰 */
  locked?: string
}

export type BatchStatus = '待处置' | '已折价' | '审批中' | '已转果切' | '已报损'

export interface Batch {
  id: string
  batchId: string
  skuId: string
  batch: string
  name: string
  icon: string
  remain: number
  stock: number
  unit: string
  price: number
  cost: number
  suggest: string
  status: BatchStatus
  newPrice?: number
  appliedRate?: number
}

export interface OrderItem {
  skuId: string
  batchId?: string
  name: string
  icon: string
  qty: number
  batch: string
  loc: string
  loose?: boolean
  /** 预估重量 kg（散称） */
  est?: number
  weight?: number
}

export type OrderStatus = '待拣货' | '待打包' | '配送中' | '已完成'

export interface Order {
  orderId: string
  storeId: string
  memberId?: string
  no: string
  channel: string
  status: OrderStatus
  customer: string
  memberLevel: string
  time: string
  promise: string
  amount: number
  fulfillment: string
  items: OrderItem[]
}

export interface ChannelStock {
  mp: number
  mt: number
  ele: number
}

export interface InventoryRow {
  id: string
  skuId: string
  storeId: string
  /** 批次主键，盘点/调拨回写按批次维度提交 */
  batchId?: string
  name: string
  batch: string
  icon: string
  onHand: number
  locked: number
  safety: number
  unit: string
  status: string
  channel: ChannelStock
  sync: string
  transit: number
}

/** 购物单行：散称行带 weight，计件行带 qty */
export interface TicketLine {
  uid: number
  pid: string
  skuId: string
  qty: number
  weight?: number
  /** 已应用临期 7 折 */
  discounted?: boolean
}

export type PayMethod = 'wechat' | 'alipay' | 'cash' | 'balance'

export interface Totals {
  base: number
  memberSaving: number
  expirySaving: number
  after: number
  coupon: PosCoupon | undefined
  couponOK: boolean
  couponAmount: number
  payable: number
  count: number
  points: number
}

export interface ReceiptItem {
  name: string
  meta: string
  amount: number
  discounted: boolean
}

export interface Receipt {
  slip: string
  trade: string
  time: string
  member: Member | null
  items: ReceiptItem[]
  base: number
  memberSaving: number
  expirySaving: number
  coupon: PosCoupon | null
  couponAmount: number
  payable: number
  payName: string
  received: number | null
  change: number
  points: number
  offline: boolean
  seq: number
}

export interface ExpiryLog {
  time: string
  title: string
  by: string
}

export interface HeldTicket {
  lines: TicketLine[]
  memberId: string | null
  couponId: string | null
}

/** 全局弹窗的判别联合，替代原先 openModal(html) 的字符串拼接 */
export type ModalState =
  | { type: 'logout' }
  | { type: 'clearTicket' }
  | { type: 'shift' }
  | { type: 'memberPicker' }
  | { type: 'couponPicker' }
  | { type: 'cash' }
  | { type: 'scan' }
  | { type: 'receipt'; receipt: Receipt }
  | { type: 'batch'; id: string; mode: 'discount' | 'cut' | 'waste' }
  | { type: 'pick'; no: string }
  | { type: 'orderDetail'; no: string }
  | { type: 'replenish'; id: string }
  | { type: 'batchTrace'; id: string }
  | { type: 'memberDetail'; id: string }
  | { type: 'issueCoupon'; id: string }
  | { type: 'memberRegister' }

export type ReceivingStatus = '待验收' | '已入库' | '已拒绝'

export interface Receiving {
  id: string
  storeId: string
  supplierId: string
  skuId: string
  no: string
  name: string
  icon: string
  supplier: string
  eta: string
  ordered: number
  actual?: number
  unit: string
  cert: boolean
  temp: number
  status: ReceivingStatus
  batch: string
}

export interface ReceivingLog {
  time: string
  title: string
  by: string
}

export type TransferStatus = '待审批' | '待出库' | '在途' | '已完成'

export interface Transfer {
  id: string
  transferId: string
  fromStoreId: string
  toStoreId: string
  skuId: string
  batchId?: string
  no: string
  name: string
  batch: string
  qty: number
  unit: string
  from: string
  to: string
  remain: number
  status: TransferStatus
  applicant: string
  time: string
}

export interface StocktakeRow {
  inventoryId: string
  snapshot: number
  actual: number | null
  recount: number | null
}

export interface Stocktake {
  id: string
  no: string
  type: string
  scope: string
  total: number
  done: number
  diff: number
  status: '进行中' | '待复盘' | '待审批' | '已结案'
  applicant: string
  rows?: StocktakeRow[]
  reason?: string
}

export interface AfterSale {
  id: string
  ticketId: string
  orderId: string
  memberId?: string
  /** 报损回写用的商品主键 */
  skuId?: string
  /** 报损回写用的批次主键 */
  batchId?: string
  /** 审批单主键，报损回写关联的审批记录 */
  approvalId?: string
  no: string
  order: string
  member: string
  level: LevelKey
  channel: string
  type: string
  paid: number
  ratio: number
  amount: number
  status: '待复检' | '待审批' | '已退款' | '已拒绝'
  hours: number
  restock: '回库' | '报损'
  time: string
  refundTime?: string
}

export interface Reservation {
  id: string
  storeId: string
  memberId?: string
  skuId: string
  /** 关联订单主键，核销/到货时回写对应订单 */
  orderId?: string
  no: string
  name: string
  icon: string
  member: string
  phone: string
  qty: number
  pickup: string
  deposit: number
  total: number
  code: string
  status: '待到货' | '待自提' | '已核销'
  time: string
  pickupTime?: string
}

export interface License {
  id: string
  name: string
  no: string
  holder: string
  issued: string
  expiry: string
  status: '有效' | '临期' | '过期'
  days: number
}

export interface Inspection {
  id: string
  time: string
  type: string
  area: string
  result: '合格' | '异常'
  by: string
  note: string
}

export interface LossLedger {
  id: string
  time: string
  name: string
  batch: string
  qty: number
  unit: string
  amount: number
  reason: string
  approval: string
}

export interface ColdRecord {
  id: string
  time: string
  device: string
  temp: number
  limit: string
  result: '正常' | '异常'
  by: string
}
