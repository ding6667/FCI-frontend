import { defineStore } from 'pinia'
import { ref } from 'vue'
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

export const useOperationsStore = defineStore('operations', () => {
  const receiving = ref<Receiving[]>(clone(RECEIVING))
  const receivingLogs = ref<ReceivingLog[]>(clone(RECEIVING_LOGS))
  const transfers = ref<Transfer[]>(clone(TRANSFERS))
  const stocktakes = ref<Stocktake[]>(clone(STOCKTAKES))
  const afterSales = ref<AfterSale[]>(clone(AFTER_SALES))
  const reservations = ref<Reservation[]>(clone(RESERVATIONS))
  const licenses = ref<License[]>(clone(LICENSES))
  const inspections = ref<Inspection[]>(clone(INSPECTIONS))
  const lossLedger = ref<LossLedger[]>(clone(LOSS_LEDGER))
  const coldRecords = ref<ColdRecord[]>(clone(COLD_RECORDS))
  const shiftClosed = ref(false)
  const shiftReceiver = ref('')

  const createReceiving = async (input: NewReceiving): Promise<Receiving> => {
    const created = await operationsApi.createReceiving(input)
    receiving.value = [created, ...receiving.value]
    return created
  }

  const confirmReceiving = async (receivingId: string, actual: number): Promise<Receiving | null> => {
    const current = receiving.value.find((item) => item.id === receivingId)
    if (!current || current.status !== '待验收') return null
    const updated = await operationsApi.confirmReceiving(current, actual)
    receiving.value = receiving.value.map((item) => item.id === updated.id ? updated : item)
    receivingLogs.value = [
      {
        time: nowHM(),
        title: updated.status === '已入库'
          ? `${updated.name} 净重 ${actual} ${updated.unit} 验收入库`
          : `${updated.name} 温度 ${updated.temp}℃ 异常，拒绝入库`,
        by: '当前值班店长',
      },
      ...receivingLogs.value,
    ]
    return updated
  }

  const requestTransfer = async (input: NewTransfer): Promise<Transfer> => {
    const created = await operationsApi.createTransfer(input)
    transfers.value = [created, ...transfers.value]
    return created
  }

  const advanceTransfer = async (transferId: string, action: 'ship' | 'receive'): Promise<Transfer | null> => {
    const current = transfers.value.find((item) => item.id === transferId)
    if (!current) return null
    if (action === 'ship' && current.status !== '待出库') return null
    if (action === 'receive' && current.status !== '在途') return null
    const updated = await operationsApi.advanceTransfer(current, action)
    transfers.value = transfers.value.map((item) => item.id === updated.id ? updated : item)
    return updated
  }

  const createStocktake = async (input: NewStocktake): Promise<Stocktake> => {
    const created = await operationsApi.createStocktake(input)
    stocktakes.value = [created, ...stocktakes.value]
    return created
  }

  const submitStocktake = async (stocktakeId: string, rows: StocktakeRow[], reason: string): Promise<Stocktake | null> => {
    const current = stocktakes.value.find((item) => item.id === stocktakeId)
    if (!current) return null
    const updated = await operationsApi.submitStocktake(current, rows, reason)
    stocktakes.value = stocktakes.value.map((item) => item.id === updated.id ? updated : item)
    return updated
  }

  const createAfterSale = async (input: NewAfterSale): Promise<AfterSale> => {
    const created = await operationsApi.createAfterSale(input)
    afterSales.value = [created, ...afterSales.value]
    return created
  }

  const processAfterSale = async (afterSaleId: string): Promise<AfterSale | null> => {
    const current = afterSales.value.find((item) => item.id === afterSaleId)
    if (!current || current.status !== '待复检') return null
    const updated = await operationsApi.processAfterSale(current)
    afterSales.value = afterSales.value.map((item) => item.id === updated.id ? updated : item)
    if (updated.status === '已退款' && updated.restock === '报损') {
      lossLedger.value = [{
        id: `ls${Date.now()}`,
        time: nowHM(),
        name: '售后商品',
        batch: updated.order,
        qty: 1,
        unit: '单',
        amount: updated.amount,
        reason: `${updated.type}售后 · 不可售`,
        approval: updated.no,
      }, ...lossLedger.value]
    }
    return updated
  }

  const createReservation = async (input: NewReservation): Promise<Reservation> => {
    const created = await operationsApi.createReservation(input)
    reservations.value = [created, ...reservations.value]
    return created
  }

  const notifyReservation = async (reservationId: string): Promise<Reservation | null> => {
    const current = reservations.value.find((item) => item.id === reservationId)
    if (!current || current.status !== '待到货') return null
    const updated = await operationsApi.markReservationReady(current)
    reservations.value = reservations.value.map((item) => item.id === updated.id ? updated : item)
    return updated
  }

  const verifyReservation = async (reservationId: string, code: string): Promise<Reservation | null> => {
    const current = reservations.value.find((item) => item.id === reservationId)
    if (!current) return null
    const updated = await operationsApi.verifyReservation(current, code)
    if (!updated) return null
    reservations.value = reservations.value.map((item) => item.id === updated.id ? updated : item)
    return updated
  }

  const addInspection = async (input: NewInspection): Promise<Inspection> => {
    const created = await operationsApi.addInspection(input)
    inspections.value = [created, ...inspections.value]
    return created
  }

  const renewLicense = async (licenseId: string, expiry: string, no: string): Promise<License | null> => {
    const current = licenses.value.find((item) => item.id === licenseId)
    if (!current) return null
    const updated = await operationsApi.renewLicense(current, expiry, no)
    licenses.value = licenses.value.map((item) => item.id === updated.id ? updated : item)
    return updated
  }

  const closeShift = async (receiver: string): Promise<void> => {
    await operationsApi.closeShift(receiver)
    shiftClosed.value = true
    shiftReceiver.value = receiver
  }

  return {
    receiving,
    receivingLogs,
    transfers,
    stocktakes,
    afterSales,
    reservations,
    licenses,
    inspections,
    lossLedger,
    coldRecords,
    shiftClosed,
    shiftReceiver,
    createReceiving,
    confirmReceiving,
    requestTransfer,
    advanceTransfer,
    createStocktake,
    submitStocktake,
    createAfterSale,
    processAfterSale,
    createReservation,
    notifyReservation,
    verifyReservation,
    addInspection,
    renewLicense,
    closeShift,
  }
})
