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
  Transfer,
} from '@/types'

export interface StoreOption {
  id: string
  name: string
}

/** 门店主键字典：调拨/入库等写操作按真实门店 ID 提交 */
export const STORES: StoreOption[] = [
  { id: '0', name: '中心仓 · 双流冷链' },
  { id: '1', name: '望江路店' },
  { id: '2', name: '玉林路店' },
  { id: '3', name: '春熙路店' },
]

export interface SupplierOption {
  id: string
  name: string
}

/** 供应商主键字典：到货登记与验收按真实供应商 ID 提交 */
export const SUPPLIERS: SupplierOption[] = [
  { id: '1', name: '成都鲜丰果蔬合作社' },
  { id: '2', name: '赣州橙乡供应链' },
  { id: '3', name: '上海万果冷链' },
]

export const RECEIVING: Receiving[] = [
  { id: 'rc1', storeId: '1', supplierId: '1', skuId: '2', no: 'RC20261103-01', name: '丹东草莓', icon: 'strawberry', supplier: '成都鲜丰果蔬合作社', eta: '06:00', ordered: 30, unit: '盒', cert: true, temp: 2.8, status: '待验收', batch: 'B20261102-01' },
  { id: 'rc2', storeId: '1', supplierId: '2', skuId: '5', no: 'RC20261103-02', name: '赣南脐橙', icon: 'orange', supplier: '赣州橙乡供应链', eta: '07:10', ordered: 120, unit: 'kg', cert: false, temp: 3.2, status: '待验收', batch: 'B20261103-01' },
  { id: 'rc3', storeId: '1', supplierId: '3', skuId: '3', no: 'RC20261103-03', name: '智利车厘子', icon: 'cherry', supplier: '上海万果冷链', eta: '05:40', ordered: 20, actual: 20, unit: '盒', cert: true, temp: 2.5, status: '已入库', batch: 'B20261031-01' },
]

export const RECEIVING_LOGS: ReceivingLog[] = [
  { time: '05:46', title: '智利车厘子 20 盒验收入库', by: '陈敏 · 仓管员' },
  { time: '05:38', title: '上海万果冷链索证齐全，温度 2.5℃', by: '陈敏 · 仓管员' },
]

export const TRANSFERS: Transfer[] = [
  { id: 'tr1', transferId: '1', fromStoreId: '0', toStoreId: '1', skuId: '10', batchId: '7', no: 'TR20261103-01', name: '金枕榴莲肉', batch: 'B20261101-09', qty: 6, unit: '盒', from: '中心仓 · 双流冷链', to: '望江路店', remain: 4, status: '在途', applicant: '李明', time: '09:18' },
  { id: 'tr2', transferId: '2', fromStoreId: '1', toStoreId: '2', skuId: '6', batchId: '2', no: 'TR20261103-02', name: '阳光玫瑰', batch: 'B20261030-07', qty: 10, unit: '盒', from: '望江路店', to: '玉林路店', remain: 1, status: '待审批', applicant: '王芳', time: '09:42' },
  { id: 'tr3', transferId: '3', fromStoreId: '1', toStoreId: '3', skuId: '1', batchId: '8', no: 'TR20261103-03', name: '红富士苹果', batch: 'B20261101-02', qty: 18, unit: 'kg', from: '望江路店', to: '春熙路店', remain: 7, status: '待出库', applicant: '陈敏', time: '08:56' },
  { id: 'tr4', transferId: '4', fromStoreId: '2', toStoreId: '1', skuId: '8', batchId: '3', no: 'TR20261102-06', name: '云南蓝莓', batch: 'B20261029-11', qty: 8, unit: '盒', from: '玉林路店', to: '望江路店', remain: 3, status: '已完成', applicant: '周杰', time: '昨天 16:20' },
]

export const STOCKTAKES: Stocktake[] = [
  { id: 'st1', no: 'PD20261103-A01', type: '循环盘', scope: '浆果区 · 4 个批次', total: 4, done: 2, diff: -1, status: '进行中', applicant: '王芳' },
  { id: 'st2', no: 'PD20261103-C03', type: '复盘', scope: '果切柜 · 每日果切', total: 1, done: 1, diff: 2, status: '待复盘', applicant: '李明' },
  { id: 'st3', no: 'PD20261031-ALL', type: '全盘', scope: '全店 · 128 个 SKU', total: 128, done: 128, diff: 0, status: '已结案', applicant: '陈敏' },
]

export const AFTER_SALES: AfterSale[] = [
  { id: 'as1', ticketId: '1', orderId: '162', memberId: '1', skuId: '2', batchId: '6', no: 'AS20261103-01', order: 'O20261103-0162', member: '苏小满', level: 'GOLD', channel: '小程序', type: '坏果', paid: 35.8, ratio: 0.3, amount: 10.74, status: '待复检', hours: 3, restock: '报损', time: '09:46' },
  { id: 'as2', ticketId: '2', orderId: '281', memberId: '2', skuId: '6', batchId: '2', approvalId: 'ap2', no: 'AS20261103-02', order: 'O20261102-0281', member: '陈望', level: 'PLATINUM', channel: '美团', type: '短重', paid: 22.4, ratio: 0.2, amount: 4.48, status: '待审批', hours: 6, restock: '回库', time: '09:28' },
  { id: 'as3', ticketId: '3', orderId: '244', memberId: '4', skuId: '6', batchId: '2', approvalId: 'ap3', no: 'AS20261103-03', order: 'O20261102-0244', member: '周岚', level: 'NORMAL', channel: '小程序', type: '坏果', paid: 19.9, ratio: 0.5, amount: 9.95, status: '已退款', hours: 8, restock: '报损', time: '09:05', refundTime: '09:18' },
]

export const RESERVATIONS: Reservation[] = [
  { id: 'pv1', storeId: '1', memberId: '5', skuId: '12', orderId: '4', no: 'PV20261103-01', name: '果链鲜果礼盒', icon: 'gift', member: '何雨桐', phone: '135****1126', qty: 1, pickup: '今日 18:00', deposit: 30, total: 128, code: '682913', status: '待到货', time: '09:32' },
  { id: 'pv2', storeId: '1', memberId: '1', skuId: '2', orderId: '1', no: 'PV20261103-02', name: '丹东草莓', icon: 'strawberry', member: '苏小满', phone: '138****2046', qty: 2, pickup: '今日 17:30', deposit: 20, total: 39.8, code: '314526', status: '待自提', time: '09:15' },
  { id: 'pv3', storeId: '1', memberId: '6', skuId: '6', orderId: '3', no: 'PV20261103-03', name: '阳光玫瑰', icon: 'grape', member: '陈建国', phone: '133****7742', qty: 1, pickup: '今日 12:00', deposit: 10, total: 25.9, code: '905178', status: '已核销', time: '08:40', pickupTime: '11:58' },
  { id: 'pv4', storeId: '1', memberId: '3', skuId: '9', orderId: '2', no: 'PV20261102-05', name: '每日果切拼盘', icon: 'cut', member: '李文博', phone: '136****5521', qty: 2, pickup: '昨天 19:00', deposit: 20, total: 48.2, code: '271864', status: '待自提', time: '昨天 17:50' },
]

export const LICENSES: License[] = [
  { id: 'lc1', name: '食品经营许可证', no: 'JY15101040088662', holder: '果链鲜选 · 望江路店', issued: '2025-12-20', expiry: '2026-12-20', status: '有效', days: 48 },
  { id: 'lc2', name: '营业执照', no: '91510107MA6C8Q2X7D', holder: '成都果链智联商业管理有限公司', issued: '2024-03-12', expiry: '2029-03-11', status: '有效', days: 866 },
  { id: 'lc3', name: '员工健康证明', no: 'JK2026-1001', holder: '王芳 · 收银员', issued: '2026-01-08', expiry: '2027-01-07', status: '有效', days: 400 },
  { id: 'lc4', name: '电子秤检定证书', no: 'JL2026-0318', holder: '电子秤 03 · A01', issued: '2026-03-18', expiry: '2026-11-30', status: '临期', days: 27 },
]

export const INSPECTIONS: Inspection[] = [
  { id: 'ic1', time: '07:12', type: '晨间卫生', area: '收银台 / 果切柜', result: '合格', by: '王芳', note: '消毒完成，员工健康晨检 6/6' },
  { id: 'ic2', time: '08:30', type: '冷柜温控', area: '冷藏柜 A-02', result: '合格', by: '陈敏', note: '温度 2.8℃，门封完好' },
]

export const LOSS_LEDGER: LossLedger[] = [
  { id: 'ls1', time: '07:46', name: '红富士苹果', batch: 'B20261024-02', qty: 2, unit: '盒', amount: 86.4, reason: '品质下降 · 不可售', approval: 'AP20261103-118' },
  { id: 'ls2', time: '09:20', name: '云南蓝莓', batch: 'B20261029-11', qty: 2, unit: '盒', amount: 17.2, reason: '品质下降 · 不可售', approval: 'ap4' },
]

export const COLD_RECORDS: ColdRecord[] = [
  { id: 'cd1', time: '09:55', device: '冷藏柜 A-02', temp: 2.8, limit: '0–4℃', result: '正常', by: '系统自动' },
  { id: 'cd2', time: '09:55', device: '冷冻柜 C-01', temp: -18.2, limit: '≤ -18℃', result: '正常', by: '系统自动' },
  { id: 'cd3', time: '09:50', device: '验收临时冷库', temp: 3.1, limit: '0–4℃', result: '正常', by: '陈敏' },
]
