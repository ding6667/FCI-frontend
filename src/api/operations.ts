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
import { nowHM } from '@/lib/format'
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
}

export interface NewTransfer {
  name: string
  batch: string
  qty: number
  unit: string
  to: string
  remain: number
  applicant: string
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

export const operationsApi: OperationsApi = {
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
    no: `PV${dateStamp()}-${String(RESERVATIONS.length + 1).padStart(2, '0')}`,
    code: String(100000 + Math.floor(Math.random() * 900000)),
    time: nowHM(),
  }),

  markReservationReady: async (reservation) => ({ ...reservation, status: '待自提' }),

  verifyReservation: async (reservation, code) =>
    code === reservation.code && reservation.status === '待自提'
      ? { ...reservation, status: '已核销', pickupTime: nowHM() }
      : null,

  createAfterSale: async (input) => ({
    ...input,
    id: id('as'),
    no: `AS${dateStamp()}-${String(AFTER_SALES.length + 1).padStart(2, '0')}`,
    amount: Math.round(input.paid * input.ratio * 100) / 100,
    channel: '门店POS',
    status: input.hours > 24 ? '已拒绝' : '待复检',
    time: nowHM(),
  }),

  processAfterSale: async (afterSale) => {
    if (afterSale.hours > 24) return { ...afterSale, status: '已拒绝' }
    if ((afterSale.level === 'GOLD' || afterSale.level === 'PLATINUM') && afterSale.amount <= 50) {
      return { ...afterSale, status: '已退款', refundTime: nowHM() }
    }
    return { ...afterSale, status: '待审批' }
  },

  createTransfer: async (input) => ({
    ...input,
    id: id('tr'),
    no: `TR${dateStamp()}-${String(TRANSFERS.length + 1).padStart(2, '0')}`,
    from: '望江路店',
    status: '待审批',
    time: nowHM(),
  }),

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
