import { create } from 'zustand'
import { operationsApi, type NewAfterSale, type NewInspection, type NewReceiving, type NewReservation, type NewStocktake, type NewTransfer } from '@/api/operations'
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

interface OperationsStore {
  receiving: Receiving[]
  receivingLogs: ReceivingLog[]
  transfers: Transfer[]
  stocktakes: Stocktake[]
  afterSales: AfterSale[]
  reservations: Reservation[]
  licenses: License[]
  inspections: Inspection[]
  lossLedger: LossLedger[]
  coldRecords: ColdRecord[]
  shiftClosed: boolean
  shiftReceiver: string

  createReceiving: (input: NewReceiving) => Promise<Receiving>
  confirmReceiving: (id: string, actual: number) => Promise<Receiving | null>
  requestTransfer: (input: NewTransfer) => Promise<Transfer>
  advanceTransfer: (id: string, action: 'ship' | 'receive') => Promise<Transfer | null>
  createStocktake: (input: NewStocktake) => Promise<Stocktake>
  submitStocktake: (id: string, rows: StocktakeRow[], reason: string) => Promise<Stocktake | null>
  createAfterSale: (input: NewAfterSale) => Promise<AfterSale>
  processAfterSale: (id: string) => Promise<AfterSale | null>
  createReservation: (input: NewReservation) => Promise<Reservation>
  notifyReservation: (id: string) => Promise<Reservation | null>
  verifyReservation: (id: string, code: string) => Promise<Reservation | null>
  addInspection: (input: NewInspection) => Promise<Inspection>
  renewLicense: (id: string, expiry: string, no: string) => Promise<License | null>
  closeShift: (receiver: string) => Promise<void>
}

export const useOperationsStore = create<OperationsStore>((set, get) => ({
  receiving: clone(RECEIVING),
  receivingLogs: clone(RECEIVING_LOGS),
  transfers: clone(TRANSFERS),
  stocktakes: clone(STOCKTAKES),
  afterSales: clone(AFTER_SALES),
  reservations: clone(RESERVATIONS),
  licenses: clone(LICENSES),
  inspections: clone(INSPECTIONS),
  lossLedger: clone(LOSS_LEDGER),
  coldRecords: clone(COLD_RECORDS),
  shiftClosed: false,
  shiftReceiver: '',

  createReceiving: async (input) => {
    const created = await operationsApi.createReceiving(input)
    set((s) => ({ receiving: [created, ...s.receiving] }))
    return created
  },

  confirmReceiving: async (receivingId, actual) => {
    const current = get().receiving.find((item) => item.id === receivingId)
    if (!current || current.status !== '待验收') return null
    const updated = await operationsApi.confirmReceiving(current, actual)
    set((s) => ({
      receiving: s.receiving.map((item) => item.id === updated.id ? updated : item),
      receivingLogs: [
        {
          time: nowHM(),
          title: updated.status === '已入库'
            ? `${updated.name} 净重 ${actual} ${updated.unit} 验收入库`
            : `${updated.name} 温度 ${updated.temp}℃ 异常，拒绝入库`,
          by: '当前值班店长',
        },
        ...s.receivingLogs,
      ],
    }))
    return updated
  },

  requestTransfer: async (input) => {
    const created = await operationsApi.createTransfer(input)
    set((s) => ({ transfers: [created, ...s.transfers] }))
    return created
  },

  advanceTransfer: async (transferId, action) => {
    const current = get().transfers.find((item) => item.id === transferId)
    if (!current) return null
    if (action === 'ship' && current.status !== '待出库') return null
    if (action === 'receive' && current.status !== '在途') return null
    const updated = await operationsApi.advanceTransfer(current, action)
    set((s) => ({ transfers: s.transfers.map((item) => item.id === updated.id ? updated : item) }))
    return updated
  },

  createStocktake: async (input) => {
    const created = await operationsApi.createStocktake(input)
    set((s) => ({ stocktakes: [created, ...s.stocktakes] }))
    return created
  },

  submitStocktake: async (stocktakeId, rows, reason) => {
    const current = get().stocktakes.find((item) => item.id === stocktakeId)
    if (!current) return null
    const updated = await operationsApi.submitStocktake(current, rows, reason)
    set((s) => ({ stocktakes: s.stocktakes.map((item) => item.id === updated.id ? updated : item) }))
    return updated
  },

  createAfterSale: async (input) => {
    const created = await operationsApi.createAfterSale(input)
    set((s) => ({ afterSales: [created, ...s.afterSales] }))
    return created
  },

  processAfterSale: async (afterSaleId) => {
    const current = get().afterSales.find((item) => item.id === afterSaleId)
    if (!current || current.status !== '待复检') return null
    const updated = await operationsApi.processAfterSale(current)
    set((s) => ({
      afterSales: s.afterSales.map((item) => item.id === updated.id ? updated : item),
      lossLedger: updated.status === '已退款' && updated.restock === '报损'
        ? [{
            id: `ls${Date.now()}`,
            time: nowHM(),
            name: '售后商品',
            batch: updated.order,
            qty: 1,
            unit: '单',
            amount: updated.amount,
            reason: `${updated.type}售后 · 不可售`,
            approval: updated.no,
          }, ...s.lossLedger]
        : s.lossLedger,
    }))
    return updated
  },

  createReservation: async (input) => {
    const created = await operationsApi.createReservation(input)
    set((s) => ({ reservations: [created, ...s.reservations] }))
    return created
  },

  notifyReservation: async (reservationId) => {
    const current = get().reservations.find((item) => item.id === reservationId)
    if (!current || current.status !== '待到货') return null
    const updated = await operationsApi.markReservationReady(current)
    set((s) => ({ reservations: s.reservations.map((item) => item.id === updated.id ? updated : item) }))
    return updated
  },

  verifyReservation: async (reservationId, code) => {
    const current = get().reservations.find((item) => item.id === reservationId)
    if (!current) return null
    const updated = await operationsApi.verifyReservation(current, code)
    if (!updated) return null
    set((s) => ({ reservations: s.reservations.map((item) => item.id === updated.id ? updated : item) }))
    return updated
  },

  addInspection: async (input) => {
    const created = await operationsApi.addInspection(input)
    set((s) => ({ inspections: [created, ...s.inspections] }))
    return created
  },

  renewLicense: async (licenseId, expiry, no) => {
    const current = get().licenses.find((item) => item.id === licenseId)
    if (!current) return null
    const updated = await operationsApi.renewLicense(current, expiry, no)
    set((s) => ({ licenses: s.licenses.map((item) => item.id === updated.id ? updated : item) }))
    return updated
  },

  closeShift: async (receiver) => {
    await operationsApi.closeShift(receiver)
    set({ shiftClosed: true, shiftReceiver: receiver })
  },
}))
