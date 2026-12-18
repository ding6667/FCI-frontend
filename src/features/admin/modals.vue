<script lang="ts">
import { computed, defineComponent, h, onBeforeUnmount, reactive, ref, watch, type PropType } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import type { DataScope, EmployeeStatus, EmployeeVO } from '@/api/types'
import { ACTION_LABEL, APPROVE_LABEL, BIZ_LABEL, SCOPE_LABEL, STATUS_LABEL } from '@/data/adminMock'
import { money } from '@/lib/format'
import { flattenPermissionGroups, toPermissionGroups } from '@/lib/permissionTree'
import { useAdminStore } from '@/store/useAdminStore'
import { useAppStore } from '@/store/useAppStore'

const PHONE_RE = /^1[3-9]\d{9}$/

const nowDate = () => {
  const d = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/* ============================ 员工新增 / 编辑 #6 #7 ============================ */

export const EmployeeFormModal = defineComponent({
  name: 'EmployeeFormModal',
  props: {
    empId: { type: String as PropType<string | undefined>, default: undefined },
    onClose: { type: Function as PropType<() => void>, required: true },
  },
  setup(props) {
    const admin = useAdminStore()
    const app = useAppStore()

    const editing = computed(() =>
      props.empId ? admin.employees.find((e) => e.id === props.empId) : undefined,
    )
    const seed = editing.value

    const form = reactive({
      empNo: seed?.empNo ?? '',
      empName: seed?.empName ?? '',
      phone: seed?.phone ?? '',
      loginName: seed?.loginName ?? '',
      jobTitle: seed?.jobTitle ?? '',
      entryDate: seed?.entryDate ?? nowDate(),
      healthCertNo: seed?.healthCertNo ?? '',
      healthCertExpire: seed?.healthCertExpire ?? '',
      password: '',
    })
    const roleIds = ref<string[]>(seed?.roles.map((r) => r.id) ?? [])
    const err = ref<Record<string, string>>({})
    const saving = ref(false)

    const set = (k: keyof typeof form, v: string) => {
      form[k] = v
      err.value = { ...err.value, [k]: '' }
    }

    const submit = async () => {
      const next: Record<string, string> = {}
      if (!form.empNo.trim()) next.empNo = '请填写工号'
      else if (!editing.value && admin.employees.some((e) => e.empNo === form.empNo.trim()))
        next.empNo = '工号已存在'
      if (!form.empName.trim()) next.empName = '请填写姓名'
      if (!PHONE_RE.test(form.phone.trim())) next.phone = '手机号格式不正确'
      if (!form.loginName.trim()) next.loginName = '请填写登录账号'
      if (!editing.value && form.password.length < 6) next.password = '初始密码至少 6 位'
      if (form.healthCertExpire && form.healthCertExpire < nowDate())
        next.healthCertExpire = '健康证已过期，不能录入'
      if (Object.keys(next).length) {
        err.value = next
        return
      }
      saving.value = true
      try {
        await admin.saveEmployee(
          {
            empNo: form.empNo.trim(),
            empName: form.empName.trim(),
            phone: form.phone.trim(),
            loginName: form.loginName.trim(),
            jobTitle: form.jobTitle.trim() || undefined,
            entryDate: form.entryDate || undefined,
            healthCertNo: form.healthCertNo.trim() || undefined,
            healthCertExpire: form.healthCertExpire || undefined,
            password: editing.value ? undefined : form.password,
            roleIds: roleIds.value,
          },
          props.empId,
        )
        app.showToast(
          editing.value
            ? `已更新 ${form.empName} 的员工档案`
            : `已入职：${form.empName}（${form.empNo}），请提醒其首次登录修改密码`,
        )
        props.onClose()
      } catch (e) {
        app.showToast(e instanceof Error ? e.message : '保存失败，请重试', true)
      } finally {
        saving.value = false
      }
    }

    const fieldErr = (key: string) => h('span', { class: 'field-err' }, err.value[key])

    return () =>
      h(ModalShell, { onClose: props.onClose, width: 'min(680px,100%)' }, [
        h(ModalHead, {
          kicker: editing.value ? 'EMPLOYEE · UPDATE' : 'EMPLOYEE · ONBOARD',
          title: editing.value ? `编辑员工 · ${editing.value.empName}` : '员工入职',
          sub: '工号、登录账号创建后不可随意变更，涉及考勤与操作留痕的追溯。',
          onClose: props.onClose,
        }),
        h('div', { class: 'modal-body' }, [
          h('div', { class: 'form-block' }, [
            h('div', { class: 'form-cols' }, [
              h('div', null, [
                h('label', { class: 'field-label' }, '工号 *'),
                h('input', {
                  class: 'field',
                  value: form.empNo,
                  disabled: Boolean(editing.value),
                  onInput: (e: Event) => set('empNo', (e.target as HTMLInputElement).value),
                  placeholder: '1001',
                }),
                fieldErr('empNo'),
              ]),
              h('div', null, [
                h('label', { class: 'field-label' }, '姓名 *'),
                h('input', {
                  class: 'field',
                  value: form.empName,
                  onInput: (e: Event) => set('empName', (e.target as HTMLInputElement).value),
                  placeholder: '请输入员工姓名',
                }),
                fieldErr('empName'),
              ]),
              h('div', null, [
                h('label', { class: 'field-label' }, '手机号 *'),
                h('input', {
                  class: 'field',
                  value: form.phone,
                  onInput: (e: Event) => set('phone', (e.target as HTMLInputElement).value),
                  placeholder: '13800132046',
                }),
                fieldErr('phone'),
              ]),
              h('div', null, [
                h('label', { class: 'field-label' }, '登录账号 *'),
                h('input', {
                  class: 'field',
                  value: form.loginName,
                  onInput: (e: Event) => set('loginName', (e.target as HTMLInputElement).value),
                  placeholder: 'wangfang',
                }),
                fieldErr('loginName'),
              ]),
              h('div', null, [
                h('label', { class: 'field-label' }, '岗位'),
                h('input', {
                  class: 'field',
                  value: form.jobTitle,
                  onInput: (e: Event) => set('jobTitle', (e.target as HTMLInputElement).value),
                  placeholder: '值班店长 / 收银员 / 库管',
                }),
              ]),
              h('div', null, [
                h('label', { class: 'field-label' }, '入职日期'),
                h('input', {
                  class: 'field',
                  type: 'date',
                  value: form.entryDate,
                  onInput: (e: Event) => set('entryDate', (e.target as HTMLInputElement).value),
                }),
              ]),
              !editing.value
                ? h('div', { class: 'full' }, [
                    h('label', { class: 'field-label' }, '初始密码 *（至少 6 位，首次登录需修改）'),
                    h('input', {
                      class: 'field',
                      type: 'password',
                      value: form.password,
                      onInput: (e: Event) => set('password', (e.target as HTMLInputElement).value),
                      placeholder: '••••••',
                    }),
                    fieldErr('password'),
                  ])
                : null,
            ]),
          ]),
          h('div', { class: 'form-block' }, [
            h('div', { class: 'form-cols' }, [
              h('div', null, [
                h('label', { class: 'field-label' }, '健康证号'),
                h('input', {
                  class: 'field',
                  value: form.healthCertNo,
                  onInput: (e: Event) => set('healthCertNo', (e.target as HTMLInputElement).value),
                  placeholder: 'JK2025-08812',
                }),
              ]),
              h('div', null, [
                h('label', { class: 'field-label' }, '健康证到期'),
                h('input', {
                  class: 'field',
                  type: 'date',
                  value: form.healthCertExpire,
                  onInput: (e: Event) => set('healthCertExpire', (e.target as HTMLInputElement).value),
                }),
                fieldErr('healthCertExpire'),
              ]),
            ]),
            h('div', { class: 'notice soft' }, [
              h(Icon, { name: 'i-info' }),
              h(
                'span',
                null,
                '食品岗位必须持有效健康证；到期前 30 天系统会提醒，过期后该员工无法登录收银台。',
              ),
            ]),
          ]),
          h('div', { class: 'form-block' }, [
            h('label', { class: 'field-label' }, '角色（可多选，决定登录后的菜单与按钮）'),
            h(
              'div',
              { class: 'tag-row', style: { maxWidth: 'none', gap: '6px' } },
              admin.roles.map((r) => {
                const on = roleIds.value.includes(r.id)
                return h(
                  'button',
                  {
                    key: r.id,
                    class: on ? 'filter-chip active' : 'filter-chip',
                    onClick: () => {
                      roleIds.value = on
                        ? roleIds.value.filter((x) => x !== r.id)
                        : [...roleIds.value, r.id]
                    },
                  },
                  r.roleName,
                )
              }),
            ),
          ]),
        ]),
        h(
          ModalFoot,
          {
            note: editing.value
              ? '保存后立即生效，权限缓存最长 300 秒刷新'
              : '创建后请把工号与初始密码告知员工',
          },
          [
            h('button', { class: 'btn btn-ghost', onClick: props.onClose }, '取消'),
            h(
              'button',
              { class: 'btn btn-primary', onClick: submit, disabled: saving.value },
              saving.value ? '保存中…' : editing.value ? '保存修改' : '确认入职',
            ),
          ],
        ),
      ])
  },
})

/* ============================ 员工详情 ============================ */

export type EmployeeAction = 'edit' | 'reset' | 'quota' | 'roles' | 'freeze' | 'unfreeze' | 'leave'

export const EmployeeDetailModal = defineComponent({
  name: 'EmployeeDetailModal',
  props: {
    empId: { type: String, required: true },
    onClose: { type: Function as PropType<() => void>, required: true },
    onAction: { type: Function as PropType<(action: EmployeeAction) => void>, required: true },
    can: { type: Function as PropType<(code: string) => boolean>, required: true },
  },
  setup(props) {
    const admin = useAdminStore()
    const cached = computed(() => admin.employees.find((e) => e.id === props.empId))
    const detail = ref<EmployeeVO | null>(null)

    // 打开即拉一次详情（#5），拿到服务端最新的角色、证照与额度
    let alive = true
    const load = (id: string) => {
      void admin.loadEmployee(id).then((vo) => {
        if (alive && vo) detail.value = vo
      })
    }
    watch(() => props.empId, (id) => load(id), { immediate: true })
    onBeforeUnmount(() => {
      alive = false
    })

    const kv = (label: string, content: unknown, extra?: Record<string, unknown>) =>
      h('div', { class: 'kv' }, [h('span', null, label), h('b', extra ?? null, content)])

    return () => {
      const emp = detail.value ?? cached.value
      if (!emp) return null
      const expired = emp.healthCertExpire ? emp.healthCertExpire < nowDate() : false

      return h(ModalShell, { onClose: props.onClose, width: 'min(640px,100%)' }, [
        h(ModalHead, {
          kicker: 'EMPLOYEE · PROFILE',
          title: emp.empName,
          sub: `工号 ${emp.empNo} · ${emp.loginName}`,
          onClose: props.onClose,
        }),
        h('div', { class: 'modal-body' }, [
          h('div', { class: 'kv-grid' }, [
            kv('所属门店', emp.storeName ?? '—'),
            kv('岗位', emp.jobTitle ?? '—'),
            kv('手机号', emp.phone, { class: 'mono' }),
            kv(
              '状态',
              h(
                'span',
                { class: `tag ${emp.status === 1 ? 'tag-green' : emp.status === 2 ? 'tag-amber' : 'tag-soft'}` },
                STATUS_LABEL[emp.status],
              ),
            ),
            kv('审批额度', `¥${money(emp.approvalLimit)}`, { class: 'mono' }),
            kv('入职日期', emp.entryDate ?? '—', { class: 'mono' }),
            kv('健康证', emp.healthCertNo ?? '—', { class: 'mono' }),
            kv(
              '健康证到期',
              emp.healthCertExpire ?? '—',
              expired ? { class: 'mono', style: { color: 'var(--red)' } } : { class: 'mono' },
            ),
            kv('最近登录', emp.lastLoginTime ?? '从未登录', { class: 'mono' }),
            kv(
              '角色',
              emp.roles.length ? emp.roles.map((r) => r.roleName).join('、') : '未分配',
            ),
          ]),
          expired
            ? h('div', { class: 'notice red' }, [
                h(Icon, { name: 'i-warn' }),
                h(
                  'span',
                  null,
                  `健康证已于 ${emp.healthCertExpire} 到期，按食品安全要求该员工不应继续从事直接接触食品的岗位。`,
                ),
              ])
            : null,
        ]),
        h(ModalFoot, { note: `empId ${emp.id}` }, [
          props.can('employee:reset')
            ? h('button', { class: 'btn btn-ghost', onClick: () => props.onAction('reset') }, '重置密码')
            : null,
          emp.status === 1 && props.can('employee:edit')
            ? h('button', { class: 'btn btn-ghost', onClick: () => props.onAction('freeze') }, '冻结账号')
            : null,
          emp.status === 2 && props.can('employee:edit')
            ? h('button', { class: 'btn btn-ghost', onClick: () => props.onAction('unfreeze') }, '解除冻结')
            : null,
          emp.status !== 0 && props.can('employee:leave')
            ? h('button', { class: 'btn btn-danger', onClick: () => props.onAction('leave') }, '离职停用')
            : null,
          h('button', { class: 'btn btn-primary', onClick: props.onClose }, '关闭'),
        ]),
      ])
    }
  },
})

/* ============================ 重置密码 #8 ============================ */

export const ResetPwdModal = defineComponent({
  name: 'ResetPwdModal',
  props: {
    empId: { type: String, required: true },
    onClose: { type: Function as PropType<() => void>, required: true },
  },
  setup(props) {
    const admin = useAdminStore()
    const app = useAppStore()
    const emp = computed(() => admin.employees.find((e) => e.id === props.empId))

    const pwd = ref('')
    const confirm = ref('')
    const err = ref('')
    const saving = ref(false)

    const submit = async () => {
      if (pwd.value.length < 6) {
        err.value = '新密码至少 6 位'
        return
      }
      if (pwd.value !== confirm.value) {
        err.value = '两次输入不一致'
        return
      }
      saving.value = true
      try {
        await admin.resetPassword(props.empId, pwd.value)
        app.showToast(`已重置 ${emp.value?.empName ?? ''} 的登录密码，员工下次登录需重新设置`)
        props.onClose()
      } catch (e) {
        app.showToast(e instanceof Error ? e.message : '重置失败', true)
      } finally {
        saving.value = false
      }
    }

    return () =>
      h(ModalShell, { onClose: props.onClose, width: 'min(480px,100%)' }, [
        h(ModalHead, {
          kicker: 'PASSWORD · RESET',
          title: '重置登录密码',
          sub: emp.value ? `${emp.value.empName} · 工号 ${emp.value.empNo}` : undefined,
          onClose: props.onClose,
        }),
        h('div', { class: 'modal-body' }, [
          h('label', { class: 'field-label' }, '新密码'),
          h('input', {
            class: 'field',
            type: 'password',
            value: pwd.value,
            onInput: (e: Event) => {
              pwd.value = (e.target as HTMLInputElement).value
            },
            placeholder: '至少 6 位',
          }),
          h('label', { class: 'field-label', style: { marginTop: '10px', display: 'block' } }, '确认新密码'),
          h('input', {
            class: 'field',
            type: 'password',
            value: confirm.value,
            onInput: (e: Event) => {
              confirm.value = (e.target as HTMLInputElement).value
            },
            placeholder: '再次输入',
          }),
          h('span', { class: 'field-err' }, err.value),
          h('div', { class: 'notice amber' }, [
            h(Icon, { name: 'i-shield' }),
            h('span', null, '重置立即生效，旧密码作废；该操作会写入操作日志（PWD_RESET），不可撤销。'),
          ]),
        ]),
        h(ModalFoot, null, [
          h('button', { class: 'btn btn-ghost', onClick: props.onClose }, '取消'),
          h(
            'button',
            { class: 'btn btn-primary', onClick: submit, disabled: saving.value },
            saving.value ? '提交中…' : '确认重置',
          ),
        ]),
      ])
  },
})

/* ============================ 调整审批额度 #11 ============================ */

export const QuotaModal = defineComponent({
  name: 'QuotaModal',
  props: {
    empId: { type: String, required: true },
    onClose: { type: Function as PropType<() => void>, required: true },
  },
  setup(props) {
    const admin = useAdminStore()
    const app = useAppStore()
    const emp = computed(() => admin.employees.find((e) => e.id === props.empId))
    const myLimit = computed(() => app.approvalLimit)

    const limit = ref(String(emp.value?.approvalLimit ?? 0))
    const saving = ref(false)

    const value = computed(() => Number(limit.value))
    const invalid = computed(() => Number.isNaN(value.value) || value.value < 0)
    const over = computed(() => value.value > myLimit.value)

    const submit = async () => {
      if (invalid.value) return
      saving.value = true
      try {
        await admin.updateQuota(props.empId, value.value)
        app.showToast(`已把 ${emp.value?.empName ?? ''} 的审批额度调整为 ¥${money(value.value)}`)
        props.onClose()
      } catch (e) {
        app.showToast(e instanceof Error ? e.message : '调整失败', true)
      } finally {
        saving.value = false
      }
    }

    return () =>
      h(ModalShell, { onClose: props.onClose, width: 'min(500px,100%)' }, [
        h(ModalHead, {
          kicker: 'APPROVAL · QUOTA',
          title: '调整审批额度',
          sub: emp.value ? `${emp.value.empName} · 当前 ¥${money(emp.value.approvalLimit)}` : undefined,
          onClose: props.onClose,
        }),
        h('div', { class: 'modal-body' }, [
          h('label', { class: 'field-label' }, '新的额度上限（元）'),
          h('input', {
            class: 'field',
            inputMode: 'decimal',
            value: limit.value,
            onInput: (e: Event) => {
              limit.value = (e.target as HTMLInputElement).value
            },
          }),
          h(
            'div',
            { class: 'filter-chips', style: { marginTop: '8px' } },
            [0, 500, 3000, 5000, 20000].map((v) =>
              h(
                'button',
                {
                  key: v,
                  class: `filter-chip ${value.value === v ? 'active' : ''}`,
                  onClick: () => {
                    limit.value = String(v)
                  },
                },
                v === 0 ? '无额度' : `¥${v.toLocaleString('zh-CN')}`,
              ),
            ),
          ),
          h('span', { class: 'field-err' }, invalid.value ? '请填写不小于 0 的金额' : ''),
          h('div', { class: 'notice soft' }, [
            h(Icon, { name: 'i-info' }),
            h(
              'span',
              null,
              `额度决定「改价、报损、退款」是否需上级审批：申请金额 ≤ 额度时系统直接放行并留痕，超出则进入待审。 你自己的额度为 ¥${money(myLimit.value)}。`,
            ),
          ]),
          over.value
            ? h('div', { class: 'notice amber' }, [
                h(Icon, { name: 'i-warn' }),
                h(
                  'span',
                  null,
                  `新额度高于你自身的 ¥${money(myLimit.value)}，超出部分仍需上级审批，请确认是否符合授权政策。`,
                ),
              ])
            : null,
        ]),
        h(ModalFoot, null, [
          h('button', { class: 'btn btn-ghost', onClick: props.onClose }, '取消'),
          h(
            'button',
            { class: 'btn btn-primary', onClick: submit, disabled: invalid.value || saving.value },
            saving.value ? '提交中…' : '确认调整',
          ),
        ]),
      ])
  },
})

/* ============================ 分配角色 #12 ============================ */

export const RoleAssignModal = defineComponent({
  name: 'RoleAssignModal',
  props: {
    empId: { type: String, required: true },
    onClose: { type: Function as PropType<() => void>, required: true },
  },
  setup(props) {
    const admin = useAdminStore()
    const app = useAppStore()
    const emp = computed(() => admin.employees.find((e) => e.id === props.empId))

    const ids = ref<string[]>(emp.value?.roles.map((r) => r.id) ?? [])
    const saving = ref(false)

    const toggle = (id: string) => {
      ids.value = ids.value.includes(id)
        ? ids.value.filter((x) => x !== id)
        : [...ids.value, id]
    }

    const submit = async () => {
      saving.value = true
      try {
        await admin.assignRoles(props.empId, ids.value)
        app.showToast(`已更新 ${emp.value?.empName ?? ''} 的角色，权限在下次进入页面时生效`)
        props.onClose()
      } catch (e) {
        app.showToast(e instanceof Error ? e.message : '分配失败', true)
      } finally {
        saving.value = false
      }
    }

    return () =>
      h(ModalShell, { onClose: props.onClose, width: 'min(560px,100%)' }, [
        h(ModalHead, {
          kicker: 'ROLE · ASSIGN',
          title: '分配角色',
          sub: emp.value ? `${emp.value.empName} · 工号 ${emp.value.empNo}` : undefined,
          onClose: props.onClose,
        }),
        h('div', { class: 'modal-body' }, [
          h(
            'div',
            { class: 'modal-list' },
            admin.roles.map((r) => {
              const on = ids.value.includes(r.id)
              return h(
                'label',
                { key: r.id, class: 'perm-item', style: { borderRadius: '7px', border: '1px solid var(--line)' } },
                [
                  h('input', { type: 'checkbox', checked: on, onChange: () => toggle(r.id) }),
                  h('div', { style: { flex: '1', minWidth: '0' } }, [
                    h('b', { style: { fontSize: '11.5px' } }, r.roleName),
                    h(
                      'span',
                      { style: { display: 'block', fontSize: '8.5px', color: 'var(--muted)', marginTop: '2px' } },
                      `${r.roleCode} · ${SCOPE_LABEL[r.dataScope]} · ${r.permIds.length} 个权限点`,
                    ),
                  ]),
                  r.status === 0 ? h('span', { class: 'tag tag-soft' }, '已停用') : null,
                ],
              )
            }),
          ),
          h('div', { class: 'notice soft' }, [
            h(Icon, { name: 'i-info' }),
            h('span', null, '角色决定可见菜单与按钮；权限变更后缓存最长 300 秒过期，无需强制员工重新登录。'),
          ]),
        ]),
        h(ModalFoot, { note: `已选 ${ids.value.length} 个角色` }, [
          h('button', { class: 'btn btn-ghost', onClick: props.onClose }, '取消'),
          h(
            'button',
            { class: 'btn btn-primary', onClick: submit, disabled: saving.value },
            saving.value ? '提交中…' : '保存',
          ),
        ]),
      ])
  },
})

/* ============================ 冻结 / 解冻 / 离职 #9 #10 ============================ */

export const EmployeeStatusModal = defineComponent({
  name: 'EmployeeStatusModal',
  props: {
    empId: { type: String, required: true },
    mode: { type: String as PropType<'freeze' | 'unfreeze' | 'leave'>, required: true },
    onClose: { type: Function as PropType<() => void>, required: true },
  },
  setup(props) {
    const admin = useAdminStore()
    const app = useAppStore()
    const emp = computed(() => admin.employees.find((e) => e.id === props.empId))
    const saving = ref(false)

    const copy = computed(
      () =>
        ({
          freeze: {
            kicker: 'EMPLOYEE · FREEZE',
            title: '冻结该员工账号？',
            desc: '冻结后无法登录门店台，历史操作与审批记录保留；可随时解冻。',
            btn: '确认冻结',
            cls: 'btn-danger',
          },
          unfreeze: {
            kicker: 'EMPLOYEE · UNFREEZE',
            title: '解除冻结？',
            desc: '解冻后员工可立即用原密码登录，权限按现有角色恢复。',
            btn: '确认解冻',
            cls: 'btn-primary',
          },
          leave: {
            kicker: 'EMPLOYEE · LEAVE',
            title: '办理离职停用？',
            desc: '离职为终态：账号停用且不可再解冻，仅保留审计追溯，请确认已完成交接。',
            btn: '确认离职',
            cls: 'btn-danger',
          },
        })[props.mode],
    )

    const submit = async () => {
      const target = emp.value
      if (!target) return
      saving.value = true
      try {
        if (props.mode === 'leave') await admin.disableOnLeave(props.empId, nowDate())
        else
          await admin.updateStatus(
            props.empId,
            (props.mode === 'freeze' ? 2 : 1) as Extract<EmployeeStatus, 1 | 2>,
          )
        app.showToast(
          props.mode === 'leave'
            ? `已为 ${target.empName} 办理离职停用`
            : props.mode === 'freeze'
              ? `已冻结 ${target.empName} 的账号`
              : `已解冻 ${target.empName}`,
        )
        props.onClose()
      } catch (e) {
        app.showToast(e instanceof Error ? e.message : '操作失败', true)
      } finally {
        saving.value = false
      }
    }

    return () => {
      const target = emp.value
      if (!target) return null
      return h(ModalShell, { onClose: props.onClose, width: 'min(470px,100%)' }, [
        h(ModalHead, {
          kicker: copy.value.kicker,
          title: copy.value.title,
          sub: `${target.empName} · 工号 ${target.empNo}`,
          onClose: props.onClose,
        }),
        h('div', { class: 'modal-body' }, [
          h('div', { class: props.mode === 'unfreeze' ? 'notice green' : 'notice amber' }, [
            h(Icon, { name: props.mode === 'unfreeze' ? 'i-check' : 'i-warn' }),
            h('span', null, copy.value.desc),
          ]),
          h('div', { class: 'kv-grid', style: { marginTop: '12px' } }, [
            h('div', { class: 'kv' }, [
              h('span', null, '当前状态'),
              h('b', null, STATUS_LABEL[target.status]),
            ]),
            h('div', { class: 'kv' }, [
              h('span', null, '角色'),
              h('b', null, target.roles.map((r) => r.roleName).join('、') || '未分配'),
            ]),
          ]),
        ]),
        h(ModalFoot, { note: '操作写入审计日志' }, [
          h('button', { class: 'btn btn-ghost', onClick: props.onClose }, '取消'),
          h(
            'button',
            { class: `btn ${copy.value.cls}`, onClick: submit, disabled: saving.value },
            saving.value ? '处理中…' : copy.value.btn,
          ),
        ]),
      ])
    }
  },
})

/* ============================ 角色新增 / 编辑 #14 #15 ============================ */

const SCOPES: DataScope[] = ['ALL', 'REGION', 'STORE', 'SELF']

export const RoleFormModal = defineComponent({
  name: 'RoleFormModal',
  props: {
    roleId: { type: String as PropType<string | undefined>, default: undefined },
    onClose: { type: Function as PropType<() => void>, required: true },
  },
  setup(props) {
    const admin = useAdminStore()
    const app = useAppStore()
    const editing = computed(() =>
      props.roleId ? admin.roles.find((r) => r.id === props.roleId) : undefined,
    )
    const seed = editing.value

    const form = reactive({
      roleCode: seed?.roleCode ?? '',
      roleName: seed?.roleName ?? '',
      dataScope: (seed?.dataScope ?? 'STORE') as DataScope,
      remark: seed?.remark ?? '',
      status: seed?.status ?? 1,
    })
    const err = ref<Record<string, string>>({})
    const saving = ref(false)

    const submit = async () => {
      const next: Record<string, string> = {}
      if (!/^[A-Z][A-Z0-9_]{2,29}$/.test(form.roleCode))
        next.roleCode = '编码用大写字母、数字与下划线，3–30 位'
      if (!form.roleName.trim()) next.roleName = '请填写角色名称'
      if (!editing.value && admin.roles.some((r) => r.roleCode === form.roleCode))
        next.roleCode = '编码已存在'
      if (Object.keys(next).length) {
        err.value = next
        return
      }
      saving.value = true
      try {
        await admin.saveRole(
          {
            roleCode: form.roleCode,
            roleName: form.roleName.trim(),
            dataScope: form.dataScope,
            remark: form.remark.trim() || undefined,
            status: form.status,
          },
          props.roleId,
        )
        app.showToast(
          editing.value ? `已更新角色 ${form.roleName}` : `已创建角色 ${form.roleName}，记得下一步勾选权限点`,
        )
        props.onClose()
      } catch (e) {
        app.showToast(e instanceof Error ? e.message : '保存失败', true)
      } finally {
        saving.value = false
      }
    }

    return () =>
      h(ModalShell, { onClose: props.onClose, width: 'min(540px,100%)' }, [
        h(ModalHead, {
          kicker: editing.value ? 'ROLE · UPDATE' : 'ROLE · CREATE',
          title: editing.value ? `编辑角色 · ${editing.value.roleName}` : '新建角色',
          sub: '角色是权限点的集合；数据范围决定该角色能看哪些门店的数据。',
          onClose: props.onClose,
        }),
        h('div', { class: 'modal-body' }, [
          h('div', { class: 'form-cols' }, [
            h('div', null, [
              h('label', { class: 'field-label' }, '角色编码 *'),
              h('input', {
                class: 'field',
                value: form.roleCode,
                disabled: Boolean(editing.value?.isBuiltin),
                onInput: (e: Event) => {
                  form.roleCode = (e.target as HTMLInputElement).value.toUpperCase()
                },
                placeholder: 'STORE_MANAGER',
              }),
              h('span', { class: 'field-err' }, err.value.roleCode),
            ]),
            h('div', null, [
              h('label', { class: 'field-label' }, '角色名称 *'),
              h('input', {
                class: 'field',
                value: form.roleName,
                onInput: (e: Event) => {
                  form.roleName = (e.target as HTMLInputElement).value
                },
                placeholder: '值班店长',
              }),
              h('span', { class: 'field-err' }, err.value.roleName),
            ]),
            h('div', null, [
              h('label', { class: 'field-label' }, '数据范围'),
              h(
                'select',
                {
                  class: 'field',
                  value: form.dataScope,
                  onChange: (e: Event) => {
                    form.dataScope = (e.target as HTMLSelectElement).value as DataScope
                  },
                },
                SCOPES.map((s) => h('option', { key: s, value: s }, SCOPE_LABEL[s])),
              ),
            ]),
            h('div', null, [
              h('label', { class: 'field-label' }, '状态'),
              h(
                'select',
                {
                  class: 'field',
                  value: form.status,
                  onChange: (e: Event) => {
                    form.status = Number((e.target as HTMLSelectElement).value)
                  },
                },
                [h('option', { value: 1 }, '启用'), h('option', { value: 0 }, '停用')],
              ),
            ]),
            h('div', { class: 'full' }, [
              h('label', { class: 'field-label' }, '备注'),
              h('textarea', {
                class: 'field',
                value: form.remark,
                onInput: (e: Event) => {
                  form.remark = (e.target as HTMLTextAreaElement).value
                },
                placeholder: '说明该角色的职责边界',
              }),
            ]),
          ]),
          editing.value?.isBuiltin
            ? h('div', { class: 'notice amber' }, [
                h(Icon, { name: 'i-warn' }),
                h('span', null, '内置角色不可删除，编码也不可修改；如需调整职责，请复制为新角色后重新授权。'),
              ])
            : null,
        ]),
        h(ModalFoot, null, [
          h('button', { class: 'btn btn-ghost', onClick: props.onClose }, '取消'),
          h(
            'button',
            { class: 'btn btn-primary', onClick: submit, disabled: saving.value },
            saving.value ? '保存中…' : editing.value ? '保存修改' : '创建角色',
          ),
        ]),
      ])
  },
})

/* ============================ 角色授权 #17 ============================ */

export const PermAssignModal = defineComponent({
  name: 'PermAssignModal',
  props: {
    roleId: { type: String, required: true },
    onClose: { type: Function as PropType<() => void>, required: true },
  },
  setup(props) {
    const admin = useAdminStore()
    const app = useAppStore()
    const role = computed(() => admin.roles.find((r) => r.id === props.roleId))
    // 授权树以服务端权限树为准，避免 api 模式下勾选的 permId 与后端不一致
    const groups = computed(() => toPermissionGroups(admin.permissions))
    const allPermissions = computed(() => flattenPermissionGroups(groups.value))

    const ids = ref<string[]>(role.value?.permIds ?? [])
    const saving = ref(false)

    const toggle = (list: string[], on: boolean) => {
      ids.value = on ? Array.from(new Set([...ids.value, ...list])) : ids.value.filter((x) => !list.includes(x))
    }

    const submit = async () => {
      // 只提交叶子权限点：分组节点（permType=1）不是可授权项，不能写入 t_role_permission
      const selectable = new Set(allPermissions.value.map((p) => p.id))
      const nextIds = ids.value.filter((id) => selectable.has(id))
      saving.value = true
      try {
        await admin.assignPermissions(props.roleId, nextIds)
        app.showToast(`已更新「${role.value?.roleName ?? ''}」的权限，共 ${nextIds.length} 个权限点`)
        props.onClose()
      } catch (e) {
        app.showToast(e instanceof Error ? e.message : '授权失败', true)
      } finally {
        saving.value = false
      }
    }

    const selectedNames = computed(() =>
      allPermissions.value.filter((p) => ids.value.includes(p.id)).map((p) => p.permName),
    )

    return () => {
      const current = role.value
      if (!current) return null
      return h(ModalShell, { onClose: props.onClose, width: 'min(720px,100%)' }, [
        h(ModalHead, {
          kicker: 'ROLE · PERMISSIONS',
          title: `授权 · ${current.roleName}`,
          sub: `${current.roleCode} · ${SCOPE_LABEL[current.dataScope]} · 已选 ${ids.value.length} / ${allPermissions.value.length}`,
          onClose: props.onClose,
        }),
        h('div', { class: 'modal-body' }, [
          h('div', { class: 'perm-tree' }, [
            groups.value.length === 0
              ? h('div', { class: 'notice amber' }, [
                  h(Icon, { name: 'i-warn' }),
                  h('span', null, '未获取到权限树，暂时无法授权；请检查后端 /permissions/tree 是否返回业务域分组。'),
                ])
              : null,
            groups.value.map((g) => {
              const gids = g.children.map((c) => c.id)
              const allOn = gids.length > 0 && gids.every((id) => ids.value.includes(id))
              const someOn = !allOn && gids.some((id) => ids.value.includes(id))
              return h('div', { key: g.id, class: 'perm-group' }, [
                h('div', { class: 'perm-group-head' }, [
                  h('input', {
                    type: 'checkbox',
                    checked: allOn,
                    ref: (el: unknown) => {
                      if (el) (el as HTMLInputElement).indeterminate = someOn
                    },
                    onChange: () => toggle(gids, !allOn),
                    style: { accentColor: 'var(--green)' },
                  }),
                  h('b', null, g.permName),
                  h('span', { class: 'cnt' }, `${gids.filter((id) => ids.value.includes(id)).length}/${gids.length}`),
                  h('span', { class: 'spacer' }),
                  h('span', { class: 'cnt' }, g.permCode),
                ]),
                h(
                  'div',
                  { class: 'perm-items' },
                  g.children.map((p) => {
                    const on = ids.value.includes(p.id)
                    return h(
                      'label',
                      { key: p.id, class: `perm-item ${on ? 'on' : ''}` },
                      [
                        h('input', { type: 'checkbox', checked: on, onChange: () => toggle([p.id], !on) }),
                        p.permName,
                        h('code', null, p.permCode),
                      ],
                    )
                  }),
                ),
              ])
            }),
          ]),
          h('div', { class: 'notice soft' }, [
            h(Icon, { name: 'i-shield' }),
            h(
              'span',
              null,
              selectedNames.value.length
                ? `已授权：${selectedNames.value.slice(0, 6).join('、')}${selectedNames.value.length > 6 ? ` 等 ${selectedNames.value.length} 项` : ''}`
                : '尚未勾选任何权限点，该角色登录后看不到业务菜单。',
            ),
          ]),
        ]),
        h(ModalFoot, { note: '权限缓存最长 300 秒后自动刷新' }, [
          h('button', { class: 'btn btn-ghost', onClick: props.onClose }, '取消'),
          h(
            'button',
            { class: 'btn btn-primary', onClick: submit, disabled: saving.value },
            saving.value ? '保存中…' : '保存授权',
          ),
        ]),
      ])
    }
  },
})

/* ============================ 删除角色 #16 ============================ */

export const RoleDeleteModal = defineComponent({
  name: 'RoleDeleteModal',
  props: {
    roleId: { type: String, required: true },
    onClose: { type: Function as PropType<() => void>, required: true },
  },
  setup(props) {
    const admin = useAdminStore()
    const app = useAppStore()
    const role = computed(() => admin.roles.find((r) => r.id === props.roleId))
    const used = computed(() => admin.employees.filter((e) => e.roles.some((r) => r.id === props.roleId)))
    const saving = ref(false)

    const submit = async () => {
      saving.value = true
      try {
        await admin.removeRole(props.roleId)
        app.showToast(`已删除角色 ${role.value?.roleName ?? ''}`)
        props.onClose()
      } catch (e) {
        app.showToast(e instanceof Error ? e.message : '删除失败', true)
      } finally {
        saving.value = false
      }
    }

    return () => {
      const current = role.value
      if (!current) return null
      const usedList = used.value
      return h(ModalShell, { onClose: props.onClose, width: 'min(470px,100%)' }, [
        h(ModalHead, {
          kicker: 'ROLE · DELETE',
          title: `删除角色「${current.roleName}」？`,
          sub: `${current.roleCode} · 关联 ${usedList.length} 名员工`,
          onClose: props.onClose,
        }),
        h('div', { class: 'modal-body' }, [
          usedList.length
            ? h('div', { class: 'notice red' }, [
                h(Icon, { name: 'i-warn' }),
                h(
                  'span',
                  null,
                  `仍有 ${usedList.map((e) => e.empName).join('、')} 持有该角色。删除后他们对应的菜单与按钮会立即失效，请先把人换绑到其他角色。`,
                ),
              ])
            : h('div', { class: 'notice amber' }, [
                h(Icon, { name: 'i-warn' }),
                h('span', null, '删除不可撤销；若只是暂时停用，建议把角色状态改为「停用」保留授权配置。'),
              ]),
        ]),
        h(ModalFoot, null, [
          h('button', { class: 'btn btn-ghost', onClick: props.onClose }, '取消'),
          h(
            'button',
            { class: 'btn btn-danger', onClick: submit, disabled: saving.value || usedList.length > 0 },
            usedList.length > 0 ? '需先换绑员工' : saving.value ? '删除中…' : '确认删除',
          ),
        ]),
      ])
    }
  },
})

/* ============================ 审批裁决 #20 ============================ */

export const ApprovalDecideModal = defineComponent({
  name: 'ApprovalDecideModal',
  props: {
    approvalNo: { type: String, required: true },
    initial: { type: String as PropType<'PASS' | 'REJECT'>, required: true },
    onClose: { type: Function as PropType<() => void>, required: true },
  },
  setup(props) {
    const admin = useAdminStore()
    const app = useAppStore()
    const approval = computed(() => admin.approvals.find((a) => a.approvalNo === props.approvalNo))

    const result = ref<'PASS' | 'REJECT'>(props.initial)
    const remark = ref('')
    const err = ref('')
    const saving = ref(false)

    const snapshot = computed(() => {
      try {
        return approval.value?.snapshotJson
          ? (JSON.parse(approval.value.snapshotJson) as Record<string, unknown>)
          : null
      } catch {
        return null
      }
    })

    const submit = async () => {
      if (result.value === 'REJECT' && !remark.value.trim()) {
        err.value = '驳回必须填写理由，会同步通知申请人'
        return
      }
      if (remark.value.trim().length > 200) {
        err.value = '理由不超过 200 字'
        return
      }
      saving.value = true
      try {
        await admin.decide(props.approvalNo, result.value, remark.value.trim())
        app.showToast(
          result.value === 'PASS'
            ? `已通过 ${props.approvalNo}`
            : `已驳回 ${props.approvalNo}，理由已通知申请人`,
        )
        props.onClose()
      } catch (e) {
        app.showToast(e instanceof Error ? e.message : '裁决失败', true)
      } finally {
        saving.value = false
      }
    }

    return () => {
      const current = approval.value
      if (!current) return null
      return h(ModalShell, { onClose: props.onClose, width: 'min(580px,100%)' }, [
        h(ModalHead, {
          kicker: 'APPROVAL · DECIDE',
          title: result.value === 'PASS' ? '通过该审批？' : '驳回该审批？',
          sub: `${current.approvalNo} · ${BIZ_LABEL[current.bizType] ?? current.bizType} · 申请人 ${current.applyEmpName ?? current.applyEmpId}`,
          onClose: props.onClose,
        }),
        h('div', { class: 'modal-body' }, [
          h('div', { class: 'seg', style: { marginBottom: '12px' } }, [
            h(
              'button',
              { class: result.value === 'PASS' ? 'on' : '', onClick: () => (result.value = 'PASS') },
              '通过',
            ),
            h(
              'button',
              { class: result.value === 'REJECT' ? 'on' : '', onClick: () => (result.value = 'REJECT') },
              '驳回',
            ),
          ]),
          h('div', { class: 'kv-grid' }, [
            h('div', { class: 'kv' }, [
              h('span', null, '业务单号'),
              h('b', { class: 'mono' }, current.bizNo ?? current.bizId),
            ]),
            h('div', { class: 'kv' }, [
              h('span', null, '申请金额'),
              h('b', { class: 'mono' }, `¥${money(current.applyAmount)}`),
            ]),
            h('div', { class: 'kv' }, [
              h('span', null, '审批层级'),
              h('b', null, current.needLevel === 1 ? '额度内自动通过' : '需上级审批'),
            ]),
            h('div', { class: 'kv' }, [
              h('span', null, '提交时间'),
              h('b', { class: 'mono' }, current.createTime),
            ]),
          ]),
          snapshot.value
            ? h('div', { class: 'notice soft', style: { display: 'block' } }, [
                h('div', { class: 'eyebrow', style: { marginBottom: '7px' } }, '业务快照'),
                h(
                  'div',
                  { class: 'kv-grid', style: { gap: '7px 16px' } },
                  Object.entries(snapshot.value).map(([k, v]) =>
                    h('div', { class: 'kv', key: k }, [
                      h('span', null, k),
                      h('b', { class: 'mono' }, String(v)),
                    ]),
                  ),
                ),
              ])
            : null,
          h(
            'label',
            { class: 'field-label', style: { marginTop: '12px', display: 'block' } },
            result.value === 'REJECT' ? '审批意见 *（必填）' : '审批意见（选填）',
          ),
          h('textarea', {
            class: 'field',
            value: remark.value,
            onInput: (e: Event) => {
              remark.value = (e.target as HTMLTextAreaElement).value
              err.value = ''
            },
            placeholder:
              result.value === 'REJECT'
                ? '说明驳回原因，例如：复核小票重量与标签一致，无需改重'
                : '例如：凭证齐全，同意入损耗台账',
          }),
          h('span', { class: 'field-err' }, err.value),
          h('div', { class: result.value === 'PASS' ? 'notice green' : 'notice red' }, [
            h(Icon, { name: result.value === 'PASS' ? 'i-check' : 'i-warn' }),
            h(
              'span',
              null,
              result.value === 'PASS'
                ? '通过后业务侧会在写入前调用校验接口确认放行，并留下审批单号；涉及库存与损耗的单据会同步入账。'
                : '驳回后申请人需重新提交，原单号保留在审计日志中，不可再次裁决。',
            ),
          ]),
        ]),
        h(ModalFoot, { note: '裁决留痕：APPROVAL_DECIDE' }, [
          h('button', { class: 'btn btn-ghost', onClick: props.onClose }, '取消'),
          h(
            'button',
            { class: result.value === 'PASS' ? 'btn btn-primary' : 'btn btn-danger', onClick: submit, disabled: saving.value },
            saving.value ? '提交中…' : result.value === 'PASS' ? '确认通过' : '确认驳回',
          ),
        ]),
      ])
    }
  },
})

/* ============================ 审批详情 ============================ */

export const ApprovalDetailModal = defineComponent({
  name: 'ApprovalDetailModal',
  props: {
    approvalNo: { type: String, required: true },
    onClose: { type: Function as PropType<() => void>, required: true },
  },
  setup(props) {
    const admin = useAdminStore()
    const approval = computed(() => admin.approvals.find((a) => a.approvalNo === props.approvalNo))

    const snapshot = computed(() => {
      try {
        return approval.value?.snapshotJson
          ? (JSON.parse(approval.value.snapshotJson) as Record<string, unknown>)
          : null
      } catch {
        return null
      }
    })

    return () => {
      const current = approval.value
      if (!current) return null
      const done = current.approveResult === 1
      const rejected = current.approveResult === 2

      return h(ModalShell, { onClose: props.onClose, width: 'min(600px,100%)' }, [
        h(ModalHead, {
          kicker: 'APPROVAL · DETAIL',
          title: current.approvalNo,
          sub: `${BIZ_LABEL[current.bizType] ?? current.bizType} · ${current.bizNo ?? current.bizId}`,
          onClose: props.onClose,
        }),
        h('div', { class: 'modal-body' }, [
          h('div', { class: 'timeline' }, [
            h('div', { class: 'tl-node done' }, [
              h('b', null, '提交申请'),
              h(
                'span',
                null,
                `${current.applyEmpName ?? current.applyEmpId} · ${current.createTime} · 申请金额 ¥${money(current.applyAmount)}`,
              ),
            ]),
            h('div', { class: `tl-node ${done ? 'done' : rejected ? 'reject' : 'wait'}` }, [
              h('b', null, done ? '审批通过' : rejected ? '审批驳回' : '等待审批'),
              h(
                'span',
                null,
                current.approveResult === 0
                  ? current.needLevel === 1
                    ? '额度内可直接放行，等待业务侧校验'
                    : '已进入待办，等待有额度的审批人处理'
                  : `${current.approverEmpName ?? '系统'} · ${current.approveTime ?? ''}${current.approveRemark ? ` · ${current.approveRemark}` : ''}`,
              ),
            ]),
            h('div', { class: `tl-node ${done ? 'done' : ''}` }, [
              h('b', null, '业务入账'),
              h(
                'span',
                null,
                done ? '写入前已通过校验接口，单据状态同步至业务台账' : '未放行，业务侧不会写入库存与损耗',
              ),
            ]),
          ]),
          snapshot.value
            ? h('div', { class: 'form-block' }, [
                h('label', { class: 'field-label' }, '业务快照'),
                h(
                  'pre',
                  {
                    style: {
                      margin: '0',
                      padding: '10px 12px',
                      border: '1px solid var(--line)',
                      borderRadius: '7px',
                      background: 'var(--surface-2)',
                      fontFamily: 'var(--mono)',
                      fontSize: '9.5px',
                      lineHeight: '1.8',
                      color: 'var(--ink-soft)',
                      whiteSpace: 'pre-wrap',
                      wordBreak: 'break-all',
                      maxHeight: '200px',
                      overflow: 'auto',
                    },
                  },
                  JSON.stringify(snapshot.value, null, 2),
                ),
              ])
            : null,
        ]),
        h(ModalFoot, { note: `状态：${APPROVE_LABEL[current.approveResult]}` }, [
          h('button', { class: 'btn btn-primary', onClick: props.onClose }, '关闭'),
        ]),
      ])
    }
  },
})

/* ============================ 日志详情 ============================ */

export const LogDetailModal = defineComponent({
  name: 'LogDetailModal',
  props: {
    logId: { type: String, required: true },
    onClose: { type: Function as PropType<() => void>, required: true },
  },
  setup(props) {
    const admin = useAdminStore()
    const log = computed(() => admin.logs.find((l) => l.id === props.logId))

    const pretty = (raw?: string | null) => {
      if (!raw) return '—'
      try {
        return JSON.stringify(JSON.parse(raw), null, 2)
      } catch {
        return raw
      }
    }

    return () => {
      const current = log.value
      if (!current) return null
      return h(ModalShell, { onClose: props.onClose, width: 'min(640px,100%)' }, [
        h(ModalHead, {
          kicker: `AUDIT · ${current.action}`,
          title: ACTION_LABEL[current.action] ?? current.action,
          sub: `${current.module} · ${current.createTime}`,
          onClose: props.onClose,
        }),
        h('div', { class: 'modal-body' }, [
          h('div', { class: 'kv-grid' }, [
            h('div', { class: 'kv' }, [
              h('span', null, '操作对象'),
              h('b', null, `${current.targetType ?? '—'}${current.targetId ? ` · ${current.targetId}` : ''}`),
            ]),
            h('div', { class: 'kv' }, [
              h('span', null, '客户端 IP'),
              h('b', { class: 'mono' }, current.clientIp ?? '—'),
            ]),
          ]),
          h('div', { class: 'form-block' }, [
            h('div', { class: 'diff' }, [
              h('div', { class: 'diff-col' }, [
                h('span', null, '变更前'),
                h('pre', null, pretty(current.beforeJson)),
              ]),
              h('div', { class: 'diff-col after' }, [
                h('span', null, '变更后'),
                h('pre', null, pretty(current.afterJson)),
              ]),
            ]),
          ]),
        ]),
        h(ModalFoot, { note: '日志不可编辑、不可删除' }, [
          h('button', { class: 'btn btn-primary', onClick: props.onClose }, '关闭'),
        ]),
      ])
    }
  },
})

// SFC 需要一个默认导出；本文件对外通过命名导出提供具体弹窗。
export default defineComponent({
  name: 'AdminModals',
  render: () => null,
})
</script>