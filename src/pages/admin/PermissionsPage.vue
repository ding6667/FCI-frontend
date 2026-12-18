<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">PERMISSION CATALOG · SYS #18</p>
        <h1 class="page-title">权限点。</h1>
        <p class="page-desc">
          权限字典是服务端下发的固定集合，前端只读。页面拿权限码做显隐，不硬编码角色名。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">
          <b>{{ total }}</b> 个权限点 · {{ roots }} 个业务域
        </div>
        <button class="btn btn-ghost" @click="onPrint">
          <Icon name="i-print" />
          打印字典
        </button>
      </div>
    </div>

    <div class="member-stats">
      <div class="member-stat">
        <span>权限点总数</span>
        <b>{{ total }}<small>个</small></b>
      </div>
      <div class="member-stat">
        <span>业务域分组</span>
        <b>{{ roots }}<small>组</small></b>
      </div>
      <div class="member-stat">
        <span>已被角色引用</span>
        <b>{{ covered }}<small>项</small></b>
      </div>
      <div class="member-stat">
        <span>尚未被引用</span>
        <b>{{ total - covered }}<small>项</small></b>
      </div>
    </div>

    <div class="notice soft" style="margin-top: 0; margin-bottom: 12px">
      <Icon name="i-info" />
      <span>
        <b>employee-api.md §2.5</b>：登录后从 <code style="font-family: var(--mono)">/auth/me</code> 的 permissions
        构建本地集合，用 <code style="font-family: var(--mono)">can(code)</code> 控制入口。业务域权限点
        （临期改价、报损登记）由员工系统签发，实际校验在各业务域接口上。
      </span>
    </div>

    <div v-if="admin.loadError" class="notice red" style="margin-bottom: 12px">
      <Icon name="i-warn" />
      <span>{{ admin.loadError }}</span>
    </div>

    <div v-if="groups.length === 0" class="notice amber">
      <Icon name="i-warn" />
      <span>
        权限树为空。请确认后端 <code style="font-family: var(--mono)">/permissions/tree</code> 已返回分组节点
        （perm_type=1）；否则授权弹窗会把空分组误显示为「已全选」。
      </span>
    </div>

    <div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; align-items: start">
      <div v-for="g in groups" :key="g.id" class="panel">
        <div class="panel-head">
          <div>
            <div class="panel-title">
              {{ g.permName }}
              <em>{{ g.permCode }}</em>
            </div>
            <p class="panel-sub">共 {{ g.children.length }} 个权限点，父节点 {{ g.id }}</p>
          </div>
          <div class="panel-actions">
            <span class="tag tag-soft">{{ g.children.length }}</span>
          </div>
        </div>
        <div class="panel-body" style="padding: 4px 0">
          <div
            v-for="p in g.children"
            :key="p.id"
            style="
              display: flex;
              align-items: center;
              gap: 8px;
              padding: 8px 16px;
              border-bottom: 1px solid rgba(217, 207, 188, 0.6);
            "
          >
            <span style="font-size: 11px; color: var(--ink); min-width: 84px">{{ p.permName }}</span>
            <code style="font-family: var(--mono); font-size: 9.5px; color: var(--green)">{{ p.permCode }}</code>
            <span style="flex: 1"></span>
            <span class="tag-mini">{{ TYPE_LABEL[p.permType] }}</span>
            <span
              style="
                font-family: var(--mono);
                font-size: 8.5px;
                color: var(--muted);
                max-width: 150px;
                overflow: hidden;
                text-overflow: ellipsis;
                white-space: nowrap;
              "
              :title="p.apiPath ?? ''"
            >
              {{ p.apiPath ?? '—' }}
            </span>
          </div>
        </div>
        <div class="panel-foot">
          <span>父节点 {{ g.permCode }}</span>
          <span>sortOrder {{ g.sortOrder }}</span>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import Icon from '@/components/Icon.vue'
import { flattenPermissionGroups, toPermissionGroups } from '@/lib/permissionTree'
import { useAdminStore } from '@/store/useAdminStore'

const TYPE_LABEL: Record<number, string> = { 1: '菜单', 2: '按钮', 3: '接口' }

const admin = useAdminStore()

// api 模式由 refresh() 从 /permissions/tree 拉取；mock 模式初始值即演示树
const permissionTree = computed(() => admin.permissions)
onMounted(() => {
  void admin.loadPermissionTree()
})

const groups = computed(() => toPermissionGroups(permissionTree.value))
const allPermissions = computed(() => flattenPermissionGroups(groups.value))
const total = computed(() => allPermissions.value.length)
const roots = computed(() => groups.value.length)
const covered = computed(() => new Set(admin.roles.flatMap((r) => r.permIds)).size)

const onPrint = () => {
  window.print()
}
</script>