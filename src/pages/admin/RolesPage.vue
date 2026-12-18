<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">ROLE &amp; GRANT · SYS #13 — #18</p>
        <h1 class="page-title">角色授权。</h1>
        <p class="page-desc">
          角色是权限点的集合，权限点只有一套字典。给角色勾选权限 → 员工绑角色 → 菜单与按钮按权限码显隐。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">
          已覆盖 <b>{{ covered }} / {{ permTotal }}</b> 个权限点
        </div>
        <button v-if="can('role:add')" class="btn btn-primary" @click="modal = { kind: 'form' }">
          <Icon name="i-plus" />
          新建角色
        </button>
      </div>
    </div>

    <div class="member-stats">
      <div class="member-stat">
        <span>角色总数</span>
        <b>{{ admin.roles.length }}<small>个</small></b>
      </div>
      <div class="member-stat">
        <span>内置角色</span>
        <b>{{ builtin }}<small>个</small></b>
      </div>
      <div class="member-stat">
        <span>自定义角色</span>
        <b>{{ custom }}<small>个</small></b>
      </div>
      <div class="member-stat">
        <span>未被任何角色引用</span>
        <b>{{ permTotal - covered }}<small>项</small></b>
      </div>
    </div>

    <div v-if="admin.loadError" class="notice red" style="margin-bottom: 12px">
      <Icon name="i-warn" />
      <span>{{ admin.loadError }}</span>
    </div>

    <div class="table-wrap">
      <table class="data-table dense" style="min-width: 1000px">
        <thead>
          <tr>
            <th>角色</th>
            <th>编码</th>
            <th>数据范围</th>
            <th>员工数</th>
            <th>权限点</th>
            <th>状态</th>
            <th>职责说明</th>
            <th style="text-align: right">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="admin.roles.length === 0">
            <td :colspan="8" style="padding: 28px; text-align: center; color: var(--muted)">
              {{ admin.loading ? '正在加载角色…' : '暂无角色数据' }}
            </td>
          </tr>
          <tr v-for="r in admin.roles" :key="r.id">
            <td>
              <b style="font-size: 11px; color: var(--ink)">{{ r.roleName }}</b>
              <span v-if="r.isBuiltin === 1" class="tag tag-soft" style="margin-left: 6px">内置</span>
            </td>
            <td>
              <span class="num">{{ r.roleCode }}</span>
            </td>
            <td>{{ SCOPE_LABEL[r.dataScope] }}</td>
            <td>
              <span class="num">{{ countOf(r.id) }}</span>
              <span class="sub">人</span>
            </td>
            <td>
              <span class="num">{{ r.permIds.length }}</span>
              <span class="sub">/ {{ permTotal }}</span>
            </td>
            <td>
              <span :class="`tag ${r.status === 1 ? 'tag-green' : 'tag-soft'}`">{{
                r.status === 1 ? '启用' : '停用'
              }}</span>
            </td>
            <td style="max-width: 260px">
              <span style="font-size: 10px; color: var(--muted)">{{ r.remark ?? '—' }}</span>
            </td>
            <td>
              <div class="row-actions">
                <button
                  v-if="can('role:grant')"
                  class="action-link"
                  @click="modal = { kind: 'perm', roleId: r.id }"
                >
                  授权
                </button>
                <button
                  v-if="can('role:edit')"
                  class="action-link"
                  @click="modal = { kind: 'form', roleId: r.id }"
                >
                  编辑
                </button>
                <button
                  v-if="can('role:del')"
                  class="action-link red"
                  :disabled="r.isBuiltin === 1"
                  :title="r.isBuiltin === 1 ? '内置角色不可删除（EMP_004）' : undefined"
                  @click="modal = { kind: 'delete', roleId: r.id }"
                >
                  删除
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>内置角色不可删除、编码不可改；如需调整职责请新建角色后迁移</span>
        <span>授权变更后权限缓存最长 300 秒过期</span>
      </div>
    </div>

    <RoleFormModal v-if="modal?.kind === 'form'" :role-id="modal.roleId" :on-close="close" />
    <PermAssignModal v-if="modal?.kind === 'perm'" :role-id="modal.roleId" :on-close="close" />
    <RoleDeleteModal v-if="modal?.kind === 'delete'" :role-id="modal.roleId" :on-close="close" />
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import { PermAssignModal, RoleDeleteModal, RoleFormModal } from '@/features/admin/modals.vue'
import { SCOPE_LABEL } from '@/data/adminMock'
import { flattenPermissionGroups, toPermissionGroups } from '@/lib/permissionTree'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

type RoleModal =
  | { kind: 'form'; roleId?: string }
  | { kind: 'perm'; roleId: string }
  | { kind: 'delete'; roleId: string }

const admin = useAdminStore()
const app = useAppStore()
const can = (code: string) => app.can(code)

const modal = ref<RoleModal | null>(null)
const close = () => {
  modal.value = null
}

// 权限点总数取自服务端权限树（api 模式），mock 模式下即为演示树
const permissionTree = computed(() => admin.permissions)
const permTotal = computed(() => flattenPermissionGroups(toPermissionGroups(permissionTree.value)).length)

onMounted(() => {
  void admin.loadPermissionTree()
})

const countOf = (roleId: string) =>
  admin.employees.filter((e) => e.roles.some((r) => r.id === roleId)).length
const builtin = computed(() => admin.roles.filter((r) => r.isBuiltin === 1).length)
const custom = computed(() => admin.roles.length - builtin.value)
const covered = computed(() => new Set(admin.roles.flatMap((r) => r.permIds)).size)
</script>