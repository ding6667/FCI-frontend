import {
  AFTER_SALES,
  COLD_RECORDS,
  INSPECTIONS,
  LICENSES,
  LOSS_LEDGER,
  RECEIVING,
  RECEIVING_LOGS,
  RESERVATIONS,
  STOCKTAKES,
  TRANSFERS,
} from '@/data/operationsMock'
import { useAppStore } from '@/store/useAppStore'
import { nowHM } from '@/lib/format'
import { bizRequest } from './bizClient'
import { IS_API_MODE } from './env'
import type {
  AfterSale,
  ColdRecord,
  Inspection,
  License,
  LossLedger,
  Receiving,
  ReceivingLog,
  Reservation,
  Stocktake,
  StocktakeRow,
  Transfer,
} from '@/types'

const clone = <T>(value: T): T => JSON.parse(JSON.stringify(value)) as T
const id = (prefix: string) => `${prefix}${Date.now()}`
const dateStamp = () => {
  const d = new Date()
  return `${d.getFullYear()}${String(d.getMonth() + 1).padStart(2, '0')}${String(d.getDate()).padStart(2, '0')}`
}
const pad2 = (n: number) => String(n).padStart(2, '0')
const round2 = (n: number) => Math.round(n * 100) / 100
const errMsg = (error: unknown) => (error instanceof Error ? error.message : '请求失败')

/** 后端各域写入所需的门店/员工主键：优先取入参与登录态，缺失时回退演示门店/员工 */
const currentStoreId = (): string => {
  try {
    return useAppStore().currentStoreId || '1'
  } catch {
    return '1'
  }
}

const employeeId = (): string => {
  try {
    return useAppStore().employee.id || '1'
  } catch {
    return '1'
  }
}

/** 门店主键：入参优先，其次登录门店；离线演示无会话时回退 1 */
const storeIdOf = (explicit?: string | number | null): number => {
  const raw = explicit ?? currentStoreId()
  const n = Number(raw)
  return raw !== '' && Number.isFinite(n) && n >= 0 ? n : 1
}

/** 员工主键：入参优先，其次当前登录人；离线演示无会话时回退 1 */
const empIdOf = (explicit?: string | number | null): number => {
  const raw = explicit ?? employeeId()
  const n = Number(raw)
  return raw !== '' && Number.isFinite(n) && n > 0 ? n : 1
}

/** 供应商主键：取到货单/入参的真实供应商，未指定时按 0（不关联）提交 */
const supplierIdOf = (explicit?: string | number | null): number => {
  const n = Number(explicit)
  return Number.isFinite(n) && n > 0 ? n : 0
}

/** 业务主键转数字，缺失/非法回退 0（部分接口以 0 表示不关联） */
const idNum = (explicit?: string | number | null): number => {
  const n = Number(explicit)
  return Number.isFinite(n) && n > 0 ? n : 0
}

/** 预订核销关联订单：预订自带 orderId 优先，其次按会员+商品匹配当前订单；均无来源时按 0（不关联）提交 */
const linkedOrderId = (reservation: Reservation): number => {
  if (reservation.orderId) return idNum(reservation.orderId)
  try {
    const order = useAppStore().orders.find((entry) =>
      entry.memberId === reservation.memberId && entry.items.some((item) => item.skuId === reservation.skuId))
    return idNum(order?.orderId)
  } catch {
    return 0
  }
}

/** LocalDateTime（yyyy-MM-ddTHH:mm:ss），与后端 LocalDateTime 反序列化格式一致。 */
const nowDateTime = () => {
  const d = new Date()
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}T${pad2(d.getHours())}:${pad2(d.getMinutes())}:${pad2(d.getSeconds())}`
}
const todayDate = () => nowDateTime().slice(0, 10)
const toLocalDateTime = (value: string) => {
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return nowDateTime()
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}T${pad2(d.getHours())}:${pad2(d.getMinutes())}:${pad2(d.getSeconds())}`
}

const notifyWriteError = (message: string) => {
  try {
    useAppStore().showToast(message, true)
  } catch {
    // pinia 尚未激活时静默，避免在提示前抛出未捕获异常
  }
}

export interface NewReservation {
  name: string
  icon: string
  member: string
  phone: string
  qty: number
  pickup: string
  deposit: number
  total: number
  status: Reservation['status']
  storeId?: string
  memberId?: string
  skuId?: string
  batchId?: string
  /** 关联订单主键，预订核销时回写该订单 */
  orderId?: string
}

export interface NewAfterSale {
  order: string
  member: string
  level: AfterSale['level']
  type: string
  paid: number
  ratio: number
  hours: number
  restock: AfterSale['restock']
  orderId?: string
  memberId?: string
  ticketId?: string
  /** 报损回写用的商品与批次 */
  skuId?: string
  batchId?: string
}

export interface NewTransfer {
  name: string
  batch: string
  qty: number
  unit: string
  to: string
  remain: number
  applicant: string
  skuId?: string
  batchId?: string
  fromStoreId?: string
  toStoreId?: string
}

export interface NewStocktake {
  type: string
  scope: string
  rows: StocktakeRow[]
  applicant: string
}

export interface NewReceiving {
  name: string
  icon: string
  supplier: string
  ordered: number
  unit: string
  batch: string
  storeId?: string
  supplierId?: string
  skuId?: string
}

export interface NewInspection {
  type: string
  area: string
  result: Inspection['result']
  by: string
  note: string
}

export interface OperationsApi {
  listReceiving(): Promise<Receiving[]>
  listReceivingLogs(): Promise<ReceivingLog[]>
  listTransfers(): Promise<Transfer[]>
  listStocktakes(): Promise<Stocktake[]>
  listAfterSales(): Promise<AfterSale[]>
  listReservations(): Promise<Reservation[]>
  listLicenses(): Promise<License[]>
  listInspections(): Promise<Inspection[]>
  listLossLedger(): Promise<LossLedger[]>
  listColdRecords(): Promise<ColdRecord[]>
  createReservation(input: NewReservation): Promise<Reservation>
  markReservationReady(reservation: Reservation): Promise<Reservation>
  verifyReservation(reservation: Reservation, code: string): Promise<Reservation | null>
  createAfterSale(input: NewAfterSale): Promise<AfterSale>
  processAfterSale(afterSale: AfterSale): Promise<AfterSale>
  createTransfer(input: NewTransfer): Promise<Transfer>
  advanceTransfer(transfer: Transfer, action: 'ship' | 'receive'): Promise<Transfer>
  createStocktake(input: NewStocktake): Promise<Stocktake>
  submitStocktake(stocktake: Stocktake, rows: StocktakeRow[], reason: string): Promise<Stocktake>
  createReceiving(input: NewReceiving): Promise<Receiving>
  confirmReceiving(receiving: Receiving, actual: number): Promise<Receiving>
  addInspection(input: NewInspection): Promise<Inspection>
  renewLicense(license: License, expiry: string, no: string): Promise<License>
  closeShift(receiver: string): Promise<{ receiver: string; closedAt: string }>
}

/* ----------------------------- mock 实现（API 模式失败兜底 / mock 模式默认） ----------------------------- */

const mockOperations: OperationsApi = {
  listReceiving: async () => clone(RECEIVING),
  listReceivingLogs: async () => clone(RECEIVING_LOGS),
  listTransfers: async () => clone(TRANSFERS),
  listStocktakes: async () => clone(STOCKTAKES),
  listAfterSales: async () => clone(AFTER_SALES),
  listReservations: async () => clone(RESERVATIONS),
  listLicenses: async () => clone(LICENSES),
  listInspections: async () => clone(INSPECTIONS),
  listLossLedger: async () => clone(LOSS_LEDGER),
  listColdRecords: async () => clone(COLD_RECORDS),

  createReservation: async (input) => ({
    ...input,
    id: id('pv'),
    storeId: input.storeId ?? currentStoreId(),
    skuId: input.skuId ?? '',
    orderId: input.orderId ?? '',
    no: `PV${dateStamp()}-${String(RESERVATIONS.length + 1).padStart(2, '0')}`,
    code: String(100000 + Math.floor(Math.random() * 900000)),
    time: nowHM(),
  }),

  markReservationReady: async (reservation) => ({ ...reservation, status: '待自提' }),

  verifyReservation: async (reservation, code) =>
    code === reservation.code && reservation.status === '待自提'
      ? { ...reservation, status: '已核销', pickupTime: nowHM() }
      : null,

  createAfterSale: async (input) => {
    const ticketId = id('as')
    return {
      ...input,
      id: ticketId,
      ticketId: input.ticketId ?? ticketId,
      orderId: input.orderId ?? '',
      memberId: input.memberId,
      no: `AS${dateStamp()}-${String(AFTER_SALES.length + 1).padStart(2, '0')}`,
      amount: Math.round(input.paid * input.ratio * 100) / 100,
      channel: '门店POS',
      status: input.hours > 24 ? '已拒绝' : '待复检',
      time: nowHM(),
    }
  },

  processAfterSale: async (afterSale) => {
    if (afterSale.hours > 24) return { ...afterSale, status: '已拒绝' }
    if ((afterSale.level === 'GOLD' || afterSale.level === 'PLATINUM') && afterSale.amount <= 50) {
      return { ...afterSale, status: '已退款', refundTime: nowHM() }
    }
    return { ...afterSale, status: '待审批' }
  },

  createTransfer: async (input) => {
    const transferId = id('tr')
    return {
      ...input,
      id: transferId,
      transferId,
      fromStoreId: input.fromStoreId ?? currentStoreId(),
      // 目标门店由页面门店下拉传入；离线演示无来源时保留空串
      toStoreId: input.toStoreId ?? '',
      skuId: input.skuId ?? '',
      no: `TR${dateStamp()}-${String(TRANSFERS.length + 1).padStart(2, '0')}`,
      from: '望江路店',
      status: '待审批',
      time: nowHM(),
    }
  },

  advanceTransfer: async (transfer, action) => ({
    ...transfer,
    status: action === 'ship' ? '在途' : '已完成',
  }),

  createStocktake: async (input) => ({
    ...input,
    id: id('st'),
    no: `PD${dateStamp()}-X`,
    total: input.rows.length,
    done: 0,
    diff: 0,
    status: '进行中',
  }),

  submitStocktake: async (stocktake, rows, reason) => {
    const diff = Math.round(rows.reduce((sum, row) => {
      const final = row.recount ?? row.actual ?? row.snapshot
      return sum + final - row.snapshot
    }, 0) * 100) / 100
    return {
      ...stocktake,
      rows,
      reason: reason || '账实相符',
      done: rows.length,
      diff,
      status: diff === 0 ? '已结案' : '待审批',
    }
  },

  createReceiving: async (input) => ({
    ...input,
    id: id('rc'),
    storeId: input.storeId ?? currentStoreId(),
    // 供应商由页面下拉传入；未选择时保留空串，不做主键占位
    supplierId: input.supplierId ?? '',
    skuId: input.skuId ?? '',
    no: `RC${dateStamp()}-04`,
    eta: nowHM(),
    cert: false,
    temp: 2.8,
    status: '待验收',
  }),

  confirmReceiving: async (receiving, actual) => ({
    ...receiving,
    actual,
    cert: true,
    status: receiving.temp < 0 || receiving.temp > 4 ? '已拒绝' : '已入库',
  }),

  addInspection: async (input) => ({ ...input, id: id('ic'), time: nowHM() }),

  renewLicense: async (license, expiry, no) => {
    const days = Math.max(0, Math.ceil((new Date(`${expiry}T00:00:00`).getTime() - Date.now()) / 86_400_000))
    return { ...license, no, expiry, days, status: days <= 30 ? '临期' : '有效' }
  },

  closeShift: async (receiver) => ({ receiver, closedAt: nowHM() }),
}

/* ----------------------------- 真实后端实现（网关 /api/{mod}/**） ----------------------------- */

const afterSaleTypeCode: Record<string, number> = {
  退货退款: 1, 仅退款: 2, 坏果赔付: 3, 缺重退差: 4, 补发: 5, 补偿券: 6, 投诉: 7,
}
const stocktakeTypeCode: Record<string, number> = { 全盘: 1, 循环盘: 2, 临期抽盘: 3, 交接班盘: 4 }

const licenseTypeOf = (name: string) => {
  if (/营业执照/.test(name)) return 'BUSINESS'
  if (/计量/.test(name)) return 'METER'
  if (/消防/.test(name)) return 'FIRE'
  if (/健康/.test(name)) return 'HEALTH'
  return 'FOOD'
}

const remoteCreateReservation = async (input: NewReservation): Promise<Reservation> => {
  const createdId = await bizRequest<number>('store', {
    method: 'POST',
    url: '/reservations',
    data: {
      storeId: storeIdOf(input.storeId),
      memberId: idNum(input.memberId),
      skuId: idNum(input.skuId),
      batchId: idNum(input.batchId),
      reserveQty: input.qty,
      totalAmount: input.total,
      depositAmount: input.deposit,
      pickupDeadline: toLocalDateTime(input.pickup),
      status: input.status === '待自提' ? 2 : 1,
    },
  })
  return {
    ...input,
    id: String(createdId),
    storeId: String(input.storeId ?? currentStoreId()),
    skuId: String(input.skuId ?? ''),
    no: `PV${dateStamp()}-${String(RESERVATIONS.length + 1).padStart(2, '0')}`,
    code: String(100000 + Math.floor(Math.random() * 900000)),
    time: nowHM(),
  }
}

const remoteVerifyReservation = async (reservation: Reservation, code: string): Promise<Reservation | null> => {
  if (code !== reservation.code || reservation.status !== '待自提') return null
  await bizRequest('store', {
    method: 'PUT',
    url: `/reservations/${Number(reservation.id)}/verify`,
    data: { orderId: linkedOrderId(reservation) },
  })
  return { ...reservation, status: '已核销', pickupTime: nowHM() }
}

const remoteCreateAfterSale = async (input: NewAfterSale): Promise<AfterSale> => {
  const ticketNo = await bizRequest<string>('oms', {
    method: 'POST',
    url: '/after-sales',
    data: {
      orderId: idNum(input.orderId),
      type: afterSaleTypeCode[input.type] ?? 3,
      sourceChannel: 2,
      applyReason: `${input.type} · 会员${input.member}`,
      issueRatio: input.ratio,
      expectAmount: round2(input.paid * input.ratio),
    },
  })
  return {
    ...input,
    id: ticketNo || id('as'),
    ticketId: input.ticketId ?? (ticketNo || ''),
    orderId: input.orderId ?? '',
    memberId: input.memberId,
    no: ticketNo,
    amount: round2(input.paid * input.ratio),
    channel: '门店POS',
    status: input.hours > 24 ? '已拒绝' : '待复检',
    time: nowHM(),
  }
}

const remoteProcessAfterSale = async (afterSale: AfterSale): Promise<AfterSale> => {
  const handled = await bizRequest<{ approvalId?: number } | null>('oms', {
    method: 'POST',
    url: `/after-sales/${afterSale.no}/handle`,
    data: {
      action: afterSale.hours > 24 ? 4 : 3,
      approvedAmount: afterSale.amount,
      finalAmount: afterSale.amount,
      responsibility: 'STORE',
      remark: afterSale.type,
    },
  })
  // 审批主键优先取处理结果，其次取工单已关联的审批；均无来源时按 0（不关联）提交
  const approvalNo = handled?.approvalId === undefined || handled?.approvalId === null
    ? afterSale.approvalId
    : String(handled.approvalId)
  if (afterSale.restock === '报损') {
    try {
      await bizRequest('stk', {
        method: 'POST',
        url: '/waste-records',
        data: {
          wasteNo: `WS${dateStamp()}-${afterSale.id}`,
          storeId: storeIdOf(),
          skuId: idNum(afterSale.skuId),
          batchId: idNum(afterSale.batchId),
          wasteType: 1,
          wasteQty: 1,
          reasonCode: 'EXPIRED',
          approvalId: idNum(approvalNo),
          operatorEmpId: empIdOf(),
          occurTime: nowDateTime(),
        },
      })
    } catch {
      // 报损回写失败不阻断售后主流程，交由页面提示与人工补录
    }
  }
  const next: AfterSale = afterSale.hours > 24
    ? { ...afterSale, status: '已拒绝' }
    : (afterSale.level === 'GOLD' || afterSale.level === 'PLATINUM') && afterSale.amount <= 50
      ? { ...afterSale, status: '已退款', refundTime: nowHM() }
      : { ...afterSale, status: '待审批' }
  return { ...next, approvalId: approvalNo }
}

const remoteCreateTransfer = async (input: NewTransfer): Promise<Transfer> => {
  const transferNo = await bizRequest<string>('stk', {
    method: 'POST',
    url: '/contract/transfers',
    data: {
      fromStoreId: storeIdOf(input.fromStoreId),
      // 目标门店取页面门店下拉的真实 ID；未选择时按 0（不关联）提交，不再默认某门店
      toStoreId: idNum(input.toStoreId),
      transferType: 1,
      applyReason: '缺货',
      items: [{ batchId: idNum(input.batchId), skuId: idNum(input.skuId), applyQty: input.qty }],
    },
  })
  return {
    ...input,
    id: transferNo,
    transferId: transferNo,
    fromStoreId: String(input.fromStoreId ?? currentStoreId()),
    toStoreId: String(input.toStoreId ?? ''),
    skuId: String(input.skuId ?? ''),
    no: transferNo,
    from: '望江路店',
    status: '待审批',
    time: nowHM(),
  }
}

const remoteAdvanceTransfer = async (transfer: Transfer, action: 'ship' | 'receive'): Promise<Transfer> => {
  if (action === 'ship') {
    await bizRequest('stk', { method: 'POST', url: `/contract/transfers/${transfer.no}/ship` })
    return { ...transfer, status: '在途' }
  }
  await bizRequest('stk', {
    method: 'POST',
    url: `/contract/transfers/${transfer.no}/receive`,
    params: { receivedQty: transfer.qty },
  })
  return { ...transfer, status: '已完成' }
}

const remoteCreateStocktake = async (input: NewStocktake): Promise<Stocktake> => {
  const stocktakeNo = `PD${dateStamp()}-X`
  const app = useAppStore()
  const createdId = await bizRequest<number>('stk', {
    method: 'POST',
    url: '/stocktakes',
    data: {
      stocktakeNo,
      storeId: storeIdOf(),
      stocktakeType: stocktakeTypeCode[input.type] ?? 1,
      scopeJson: JSON.stringify({ scope: input.scope }),
      planDate: todayDate(),
      operatorEmpId: empIdOf(),
      items: input.rows.map((row) => {
        const inv = app.inventory.find((entry) => entry.id === row.inventoryId)
        return {
          skuId: idNum(inv?.skuId),
          // 批次取库存行的真实 batchId；接口模式库存未回传批次时按 0（不关联）
          batchId: idNum(inv?.batchId),
          bookQty: row.snapshot,
          realQty: row.actual ?? row.snapshot,
        }
      }),
    },
  })
  return { ...input, id: String(createdId), no: stocktakeNo, total: input.rows.length, done: 0, diff: 0, status: '进行中' }
}

const remoteConfirmReceiving = async (receiving: Receiving, actual: number): Promise<Receiving> => {
  const aborted = receiving.temp < 0 || receiving.temp > 4
  const vo = await bizRequest<{ id?: number; receiptNo?: string }>('pur', {
    method: 'POST',
    url: '/goods-receipts/receive',
    data: {
      poId: null,
      supplierId: supplierIdOf(receiving.supplierId),
      storeId: storeIdOf(receiving.storeId),
      arriveTime: nowDateTime(),
      coldChainTemp: receiving.temp,
      totalTareWeight: 0,
      items: [{
        skuId: idNum(receiving.skuId),
        grade: 'A',
        grossWeight: actual,
        tareWeight: 0,
        rejectWeight: aborted ? actual : 0,
      }],
    },
  })
  return { ...receiving, no: vo?.receiptNo ?? receiving.no, actual, cert: true, status: aborted ? '已拒绝' : '已入库' }
}

const remoteAddInspection = async (input: NewInspection): Promise<Inspection> => {
  const createdId = await bizRequest<number>('store', {
    method: 'POST',
    url: '/food-safety-ledgers',
    data: {
      storeId: storeIdOf(),
      ledgerType: 'TEMP',
      bizDate: todayDate(),
      recordJson: JSON.stringify({ type: input.type, area: input.area, result: input.result, note: input.note }),
      operatorEmpId: empIdOf(),
      checkResult: input.result === '合格' ? 1 : 2,
    },
  })
  return { ...input, id: String(createdId), time: nowHM() }
}

const remoteRenewLicense = async (license: License, expiry: string, no: string): Promise<License> => {
  await bizRequest('store', {
    method: 'PUT',
    url: `/store-licenses/${Number(license.id)}`,
    data: {
      storeId: storeIdOf(),
      licenseType: licenseTypeOf(license.name),
      licenseNo: no,
      issueOrg: license.holder,
      validFrom: license.issued || todayDate(),
      validTo: expiry,
      fileUrl: '/files/license/demo.pdf',
      verifyStatus: 1,
      warnDays: 30,
    },
  })
  const days = Math.max(0, Math.ceil((new Date(`${expiry}T00:00:00`).getTime() - Date.now()) / 86_400_000))
  return { ...license, no, expiry, days, status: days <= 30 ? '临期' : '有效' }
}

const remoteCloseShift = async (receiver: string): Promise<{ receiver: string; closedAt: string }> => {
  await bizRequest('store', {
    method: 'POST',
    url: '/shifts:handover',
    data: {
      storeId: storeIdOf(),
      // 收银台主键：页面未维护收银台选择，无来源时回退 1（演示兜底）
      counterId: 1,
      shiftDate: todayDate(),
      shiftTime: '早班',
      fromEmpId: empIdOf(),
      toEmpId: empIdOf(),
      handoverCash: 0,
      saleAmount: 0,
      cashAmount: 0,
      diffAmount: 0,
      checkerEmpId: empIdOf(),
    },
  })
  return { receiver, closedAt: nowHM() }
}

/**
 * 统一包装：mock 模式直接走本地实现；API 模式调用真实后端，跨域失败时 toast 提示并回退本地实现，
 * 保证页面方法签名与调用方式不变、且不抛未捕获异常。
 */
function withRemote<A extends unknown[], R>(
  label: string,
  remote: (...args: A) => Promise<R>,
  fallback: (...args: A) => Promise<R>,
): (...args: A) => Promise<R> {
  return async (...args: A) => {
    if (!IS_API_MODE) return fallback(...args)
    try {
      return await remote(...args)
    } catch (error) {
      notifyWriteError(`${label}失败：${errMsg(error)}`)
      return fallback(...args)
    }
  }
}

export const operationsApi: OperationsApi = {
  ...mockOperations,
  createReservation: withRemote('创建预订', remoteCreateReservation, mockOperations.createReservation),
  verifyReservation: withRemote('核销预订', remoteVerifyReservation, mockOperations.verifyReservation),
  createAfterSale: withRemote('创建售后工单', remoteCreateAfterSale, mockOperations.createAfterSale),
  processAfterSale: withRemote('处理售后工单', remoteProcessAfterSale, mockOperations.processAfterSale),
  createTransfer: withRemote('创建调拨单', remoteCreateTransfer, mockOperations.createTransfer),
  advanceTransfer: withRemote('调拨出库/收货', remoteAdvanceTransfer, mockOperations.advanceTransfer),
  createStocktake: withRemote('创建盘点单', remoteCreateStocktake, mockOperations.createStocktake),
  confirmReceiving: withRemote('提交到货验收', remoteConfirmReceiving, mockOperations.confirmReceiving),
  addInspection: withRemote('录入食安台账', remoteAddInspection, mockOperations.addInspection),
  renewLicense: withRemote('证照续期', remoteRenewLicense, mockOperations.renewLicense),
  closeShift: withRemote('交接班', remoteCloseShift, mockOperations.closeShift),
}
/* ----------------------------- 预订自提（store /reservations） ----------------------------- */

const asRecordList = (value: unknown): Record<string, unknown>[] => {
  if (Array.isArray(value)) return value as Record<string, unknown>[]
  if (value && typeof value === 'object') {
    const rec = value as Record<string, unknown>
    for (const key of ['records', 'list', 'rows', 'content']) {
      if (Array.isArray(rec[key])) return rec[key] as Record<string, unknown>[]
    }
  }
  return []
}

const RESERVATION_STATUS: Record<number, Reservation['status']> = { 0: '待到货', 1: '待到货', 2: '待自提', 3: '已核销', 4: '待到货', 5: '待到货' }

/** ReservationVO → Reservation（商品名/会员名由本地目录与会员补全；后端无这些快照字段） */
const mapReservationVo = (vo: Record<string, unknown>): Reservation => {
  const app = useAppStore()
  const skuId = String(vo.skuId ?? '')
  const memberId = String(vo.memberId ?? '')
  const prod = app.products.find((p) => p.id === skuId)
  const mem = app.members.find((m) => m.id === memberId)
  const status = RESERVATION_STATUS[Number(vo.status)] ?? '待到货'
  const deadline = String(vo.pickupDeadline ?? '')
  const createTime = String(vo.createTime ?? '')
  return {
    id: String(vo.id ?? ''),
    storeId: String(vo.storeId ?? ''),
    memberId,
    skuId,
    orderId: vo.orderId ? String(vo.orderId) : undefined,
    no: String(vo.bookNo ?? ''),
    name: prod?.name ?? `SKU ${skuId}`,
    icon: prod?.icon ?? 'gift',
    member: mem?.name ?? '会员',
    phone: mem?.mask ?? '',
    qty: Number(vo.reserveQty ?? 0),
    pickup: deadline ? deadline.slice(0, 16).replace('T', ' ') : '',
    deposit: Number(vo.depositAmount ?? 0),
    total: Number(vo.totalAmount ?? 0),
    code: String(vo.pickupCode ?? ''),
    status,
    time: createTime ? createTime.slice(11, 16) : nowHM(),
    pickupTime: status === '已核销' && createTime ? createTime.slice(11, 16) : undefined,
  }
}

export const reservationApi = {
  /** 列表：GET /reservations?storeId&status */
  async list(params?: { storeId?: number; status?: number }): Promise<Reservation[]> {
    if (!IS_API_MODE) return clone(RESERVATIONS)
    const data = await bizRequest<unknown>('store', {
      method: 'GET',
      url: '/reservations',
      params: { current: 1, size: 200, ...(params ?? {}) },
    })
    return asRecordList(data).map(mapReservationVo)
  },

  /** 创建：POST /reservations → 重新拉取以取回真实核销码/单号 */
  async create(input: NewReservation): Promise<Reservation> {
    if (!IS_API_MODE) return mockOperations.createReservation(input)
    const createdId = await bizRequest<number>('store', {
      method: 'POST',
      url: '/reservations',
      data: {
        storeId: storeIdOf(input.storeId),
        memberId: idNum(input.memberId),
        skuId: idNum(input.skuId),
        batchId: idNum(input.batchId),
        reserveQty: input.qty,
        totalAmount: input.total,
        depositAmount: input.deposit,
        pickupDeadline: toLocalDateTime(input.pickup),
        status: input.status === '待自提' ? 2 : 1,
      },
    })
    const list = await reservationApi.list({ storeId: storeIdOf(input.storeId) })
    return list.find((r) => r.id === String(createdId)) ?? {
      ...input,
      id: String(createdId),
      storeId: String(input.storeId ?? currentStoreId()),
      skuId: String(input.skuId ?? ''),
      no: String(createdId),
      code: '',
      time: nowHM(),
    }
  },

  /** 核销：PUT /reservations/{id}/verify（body.orderId 关联转正订单，0 表示不关联） */
  async verify(id: string, orderId: number): Promise<void> {
    if (!IS_API_MODE) return
    await bizRequest('store', { method: 'PUT', url: `/reservations/${Number(id)}/verify`, data: { orderId } })
  },

  /** 超时取消：PUT /reservations/{id}/cancel */
  async cancel(id: string): Promise<void> {
    if (!IS_API_MODE) return
    await bizRequest('store', { method: 'PUT', url: `/reservations/${Number(id)}/cancel` })
  },
}
