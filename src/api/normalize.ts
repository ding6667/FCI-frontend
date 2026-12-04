/**
 * 后端未配置 Long→String，Long 字段在 JSON 中是 number，
 * 前端 types.ts 仍声明为 string —— 在 api 层统一归一化，页面不感知。
 */

/** null / undefined / 空串 → ''，其余转 string */
export function toId(v: unknown): string {
  if (v === null || v === undefined || v === '') return ''
  return String(v)
}

/** ID 数组：非数组 → []，逐项 toId */
export function toIds(v: unknown): string[] {
  if (!Array.isArray(v)) return []
  return v.filter((x) => x !== null && x !== undefined && x !== '').map((x) => String(x))
}

/**
 * LocalDateTime → "yyyy-MM-dd HH:mm:ss"（去掉 T、毫秒与时区后缀）；null 原样返回 null
 */
export function toDateTime(v: unknown): string | null {
  if (v === null || v === undefined || v === '') return null
  const s = String(v).replace('T', ' ')
  return s.length > 19 ? s.slice(0, 19) : s
}

/** LocalDate → 前 10 位；null 原样返回 null */
export function toDate(v: unknown): string | null {
  if (v === null || v === undefined || v === '') return null
  return String(v).slice(0, 10)
}