import type { PermissionVO } from '@/api/types'

export interface PermissionGroup {
  id: string
  permCode: string
  permName: string
  sortOrder: number | null
  children: PermissionVO[]
}

/** 递归收集叶子权限点：permType=1 是业务域分组，本身不可授权 */
export function collectPermissionLeaves(node: PermissionVO): PermissionVO[] {
  const children = Array.isArray(node.children) ? node.children : []
  if (node.permType === 1 && children.length) {
    return [{ ...node, children: [] }, ...children.flatMap(collectPermissionLeaves)]
  }
  return children.length ? children.flatMap(collectPermissionLeaves) : [node]
}

/**
 * 把 /permissions/tree 归一成「业务域分组 → 权限点」两层结构。
 * - 正常数据：根节点 permType=1，children 为接口权限点；
 * - 旧库扁平返回（根节点就是权限点且 children 为空）时回退成一组，
 *   避免空组 `every()` 恒真导致「所有分组都显示已全选」的假象。
 */
export function toPermissionGroups(tree: PermissionVO[]): PermissionGroup[] {
  const groups: PermissionGroup[] = []
  const flat: PermissionVO[] = []
  for (const node of tree) {
    const children = Array.isArray(node.children) ? node.children : []
    if (children.length) {
      const leaves = children.flatMap(collectPermissionLeaves)
      if (leaves.length) {
        groups.push({
          id: node.id,
          permCode: node.permCode,
          permName: node.permName,
          sortOrder: node.sortOrder ?? null,
          children: leaves,
        })
      }
    } else if (node.permType !== 1) {
      flat.push(node)
    }
  }
  if (flat.length) {
    groups.push({ id: 'flat', permCode: 'grp:all', permName: '全部权限点', sortOrder: null, children: flat })
  }
  return groups
}

export function flattenPermissionGroups(groups: PermissionGroup[]): PermissionVO[] {
  return groups.flatMap((g) => g.children)
}