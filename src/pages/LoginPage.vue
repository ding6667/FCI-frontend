<script setup lang="ts">
import { ref, reactive, watch, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { IS_API_MODE } from '@/api/env'
import Icon from '@/components/Icon.vue'
import { useAppStore } from '@/store/useAppStore'

const STORES = ['桂林中山店 · GX001', '城南店 · S002', '城北店 · S003']
const PHONE_RE = /^1[3-9]\d{9}$/

/** 秒 → m:ss，用于锁定倒计时展示 */
const fmtLock = (sec: number) => `${Math.floor(sec / 60)}:${String(sec % 60).padStart(2, '0')}`

const store = useAppStore()
const router = useRouter()

const mode = ref<'login' | 'activate'>('login')
const submitting = ref(false)
/** AUTH_003（冻结/离职/连错锁定）后的 30 分钟禁用倒计时，单位秒 */
const lockLeft = ref(0)

/* 员工登录 */
const staffId = ref('')
const password = ref('')
const branch = ref(STORES[0])
const agree = ref(false)
const errors = ref<{ id?: string; pwd?: string; form?: string }>({})

/* 员工激活 */
const act = reactive({ id: '', name: '', phone: '', code: '', store: STORES[0], role: '收银员', agree: false })
const actErrors = ref<Record<string, string>>({})
const countdown = ref(0)

let countdownTimer: number | undefined
let lockTimer: number | undefined

watch(countdown, (v) => {
  if (v <= 0) return
  countdownTimer = window.setTimeout(() => {
    countdown.value -= 1
  }, 1000)
})

watch(lockLeft, (v) => {
  if (v <= 0) return
  lockTimer = window.setTimeout(() => {
    lockLeft.value -= 1
  }, 1000)
})

watch(
  () => store.loggedIn,
  (v) => {
    if (v) router.replace('/app/dashboard')
  },
  { immediate: true },
)

onUnmounted(() => {
  window.clearTimeout(countdownTimer)
  window.clearTimeout(lockTimer)
})

const switchAuth = (next: 'login' | 'activate') => {
  mode.value = next
  errors.value = {}
  actErrors.value = {}
}

const submitLogin = async () => {
  if (submitting.value || lockLeft.value > 0) return

  // 未勾选规范确认：直接拦在门口，不发登录请求
  if (!agree.value) {
    errors.value = { form: '请先阅读并勾选《员工操作规范》，未确认不得进入作业台' }
    return
  }
  errors.value = {}

  submitting.value = true
  const result = await store.loginAsync(staffId.value, password.value)
  submitting.value = false

  if (!result.ok) {
    errors.value = {
      id: result.field === 'id' ? result.message : undefined,
      pwd: result.field === 'pwd' ? result.message : undefined,
      form: result.field === 'form' ? result.message : undefined,
    }
    // AUTH_003：冻结/离职/锁定，按契约禁用登录 30 分钟并清空口令
    if (result.code === 'AUTH_003') {
      lockLeft.value = 30 * 60
      password.value = ''
    }
    return
  }
  store.showToast(`早班已开启，${store.employee.name}。今日 4 单待履约`)
  router.replace('/app/dashboard')
}

const sendCode = () => {
  if (!PHONE_RE.test(act.phone.trim())) {
    actErrors.value = { ...actErrors.value, phone: '请输入正确的 11 位手机号' }
    store.showToast('请先填写正确的手机号', true)
    return
  }
  actErrors.value = { ...actErrors.value, phone: '' }
  countdown.value = 60
  store.showToast('激活验证码已发送，演示码 123456')
}

const submitActivate = () => {
  const next: Record<string, string> = {}
  const id = act.id.trim()
  const name = act.name.trim()
  const phone = act.phone.trim()
  const code = act.code.trim()

  if (!id) next.id = '请输入工号'
  else if (id === '1001') next.id = '该工号已激活，请直接登录'
  if (!name) next.name = '请输入姓名'
  if (!phone) next.phone = '请输入手机号'
  else if (!PHONE_RE.test(phone)) next.phone = '请输入正确的 11 位手机号'
  if (!code) next.code = '请输入验证码'
  else if (code !== '123456') next.code = '验证码错误或已过期（演示码 123456）'
  if (!act.agree) next.form = '请先确认信息并同意开通权限'

  actErrors.value = next
  if (Object.keys(next).length) return

  store.showToast('员工账号已提交激活，请使用工号登录')
  mode.value = 'login'
  staffId.value = id
}

const DEMO_ACCOUNTS = [
  { empNo: '1005', name: '系统管理员', role: '系统管理员', store: '总部', storeIndex: 0 },
  { empNo: '1001', name: '陈店长', role: '店长', store: '桂林中山店', storeIndex: 0 },
  { empNo: '1007', name: '吴强', role: '店长 / 区域督导', store: '城北店', storeIndex: 2 },
  { empNo: '1006', name: '周敏', role: '店长', store: '城南店', storeIndex: 1 },
  { empNo: '1003', name: '王值班', role: '值班经理', store: '桂林中山店', storeIndex: 0 },
  { empNo: '1004', name: '赵仓管', role: '仓管', store: '城南店', storeIndex: 1 },
  { empNo: '1010', name: '冯雪', role: '收银员', store: '城北店', storeIndex: 2 },
  { empNo: '1017', name: '陈静', role: '人事专员', store: '总部', storeIndex: 0 },
  { empNo: '1014', name: '黄丽', role: '果切加工', store: '桂林中山店', storeIndex: 0 },
]

const fillAccount = (account: (typeof DEMO_ACCOUNTS)[number]) => {
  staffId.value = account.empNo
  password.value = '123456'
  branch.value = STORES[account.storeIndex] ?? STORES[0]
  errors.value = {}
  store.showToast(`已填入 ${account.empNo} ${account.name}（统一密码 123456），点击「进入门店作业台」`)
}
</script>

<template>
  <section class="login-screen">
    <div class="login-art">
      <div class="login-brand">
        <div class="brand-lockup">
          <div class="brand-leaf"><Icon name="i-leaf" /></div>
          <div>
            <div class="brand-name">果链智联</div>
            <div class="brand-sub">STORE COUNTER · 门店台</div>
          </div>
        </div>
        <div class="edition">
          OPS V1.0
          <br />
          2026.11.03
        </div>
      </div>

      <div class="login-hero">
        <div class="login-kicker">TODAY'S COUNTER · A01</div>
        <h1>
          回到
          <br />
          <em>柜台。</em>
        </h1>
        <p class="login-lead">称重、会员、临期与收款都在同一张单据上。按下 F2 就能收款，每一笔都能追溯。</p>
        <div class="login-stats">
          <div class="login-stat">
            <span>TODAY SALES</span>
            <b>¥12,486<small>.50</small></b>
          </div>
          <div class="login-stat">
            <span>ORDERS</span>
            <b>186<small>单</small></b>
          </div>
          <div class="login-stat">
            <span>NEAR EXPIRY</span>
            <b>6<small>批</small></b>
          </div>
        </div>
      </div>

      <div class="login-ticker">
        <span class="dot-live" />
        门店在线 <span class="sep">/</span> 06:00 到仓 <span class="sep">/</span> 电子秤 03 已连接
        <span class="sep">/</span> 近效期优先
      </div>

      <svg class="login-fruit" viewBox="0 0 300 220" aria-hidden="true">
        <ellipse cx="155" cy="198" rx="118" ry="15" fill="#071A11" opacity=".5" />
        <use href="#fruit-strawberry" x="46" y="66" width="142" height="142" />
        <use href="#fruit-cherry" x="160" y="24" width="100" height="100" />
        <use href="#fruit-apple" x="182" y="112" width="96" height="96" />
        <path d="M66 196h180l-14-36H80Z" fill="#D8B57B" stroke="#24382A" stroke-width="2.5" />
      </svg>
    </div>

    <div class="login-panel">
      <div class="login-card">
        <p class="eyebrow">STORE ACCESS · EMPLOYEE ONLY</p>
        <h2 class="login-title">员工通道</h2>
        <p class="login-desc">登录后按岗位权限进入作业台；改价、报损、退款等敏感操作需值班经理授权。</p>

        <div class="auth-tabs">
          <button :class="['auth-tab', mode === 'login' ? 'active' : '']" @click="switchAuth('login')">员工登录</button>
          <button :class="['auth-tab', mode === 'activate' ? 'active' : '']" @click="switchAuth('activate')">员工激活</button>
        </div>

        <form v-if="mode === 'login'" class="login-form" @submit.prevent="submitLogin" novalidate>
          <label class="login-field">
            <span class="login-label">工号 / 手机号 <em>EMPLOYEE ID</em></span>
            <input
              class="login-input"
              placeholder="输入工号 1001 或手机号"
              autocomplete="username"
              v-model="staffId"
            />
            <span class="field-err">{{ errors.id }}</span>
          </label>
          <label class="login-field">
            <span class="login-label">登录密码 <em>PASSWORD</em></span>
            <input
              class="login-input"
              type="password"
              placeholder="输入密码"
              autocomplete="current-password"
              v-model="password"
            />
            <span class="field-err">{{ errors.pwd }}</span>
          </label>
          <label class="login-field">
            <span class="login-label">当班门店 <em>STORE</em></span>
            <span class="select-wrap">
              <select class="login-input" v-model="branch">
                <option v-for="s in STORES" :key="s">{{ s }}</option>
              </select>
            </span>
          </label>

          <div :class="['login-agree', errors.form && !agree ? 'err' : '']">
            <button
              type="button"
              :class="['check-box', agree ? 'on' : '']"
              @click="agree = !agree"
              :aria-pressed="agree"
              aria-label="我已阅读并同意员工操作规范"
            >
              <Icon name="i-check" />
            </button>
            <span>我已阅读并同意《员工操作规范》，敏感操作将按授权额度留痕。<em>必选</em></span>
          </div>

          <span class="field-err">{{ errors.form }}</span>
          <button class="btn btn-primary login-submit" type="submit" :disabled="submitting || lockLeft > 0">
            <template v-if="lockLeft > 0">{{ `账号锁定 · ${fmtLock(lockLeft)} 后可重试` }}</template>
            <template v-else-if="submitting">正在校验身份…</template>
            <template v-else>进入门店作业台 <Icon name="i-arrow" /></template>
          </button>

          <div class="login-demo">
            <div class="login-demo-head">
              <b>测试账号 · 点击直接填入</b>
              <span>统一密码 123456</span>
            </div>
            <div class="demo-account-list">
              <button
                v-for="account in DEMO_ACCOUNTS"
                :key="account.empNo"
                type="button"
                class="demo-account"
                @click="fillAccount(account)"
              >
                <span class="demo-avatar">{{ account.name.slice(0, 1) }}</span>
                <span class="demo-main">
                  <b>{{ account.name }}</b>
                  <small>{{ account.empNo }} · {{ account.role }}</small>
                </span>
                <span class="demo-store">{{ account.store }}</span>
              </button>
            </div>
          </div>
          <p class="login-help">遇到账号问题请联系区域管理员 · 密码错误 5 次锁定 10 分钟</p>
        </form>

        <form v-else class="login-form" @submit.prevent="submitActivate" novalidate>
          <div v-if="IS_API_MODE" class="notice soft">
            <Icon name="i-info" />
            <span>本期不开放自助激活：请由门店管理员在后台开通账号，收到初始口令后直接登录（见接口规范 §9.2 D7）。</span>
          </div>
          <div class="login-row">
            <label class="login-field">
              <span class="login-label">工号</span>
              <input class="login-input" placeholder="例：1002" v-model="act.id" />
              <span class="field-err">{{ actErrors.id }}</span>
            </label>
            <label class="login-field">
              <span class="login-label">姓名</span>
              <input class="login-input" placeholder="真实姓名" v-model="act.name" />
              <span class="field-err">{{ actErrors.name }}</span>
            </label>
          </div>
          <label class="login-field">
            <span class="login-label">手机号</span>
            <div class="code-line">
              <input
                class="login-input"
                inputmode="numeric"
                maxlength="11"
                placeholder="接收激活验证码"
                v-model="act.phone"
              />
              <button class="code-btn" type="button" @click="sendCode" :disabled="countdown > 0">
                {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
              </button>
            </div>
            <span class="field-err">{{ actErrors.phone }}</span>
          </label>
          <div class="login-row">
            <label class="login-field">
              <span class="login-label">门店</span>
              <span class="select-wrap">
                <select class="login-input" v-model="act.store">
                  <option v-for="s in STORES" :key="s">{{ s }}</option>
                </select>
              </span>
            </label>
            <label class="login-field">
              <span class="login-label">岗位</span>
              <span class="select-wrap">
                <select class="login-input" v-model="act.role">
                  <option>收银员</option>
                  <option>值班店长</option>
                  <option>仓管员</option>
                </select>
              </span>
            </label>
          </div>
          <label class="login-field">
            <span class="login-label">激活验证码</span>
            <input
              class="login-input"
              inputmode="numeric"
              maxlength="6"
              placeholder="演示验证码 123456"
              v-model="act.code"
            />
            <span class="field-err">{{ actErrors.code }}</span>
          </label>

          <div class="login-agree">
            <button
              type="button"
              :class="['check-box', act.agree ? 'on' : '']"
              @click="act.agree = !act.agree"
              :aria-pressed="act.agree"
            >
              <Icon name="i-check" />
            </button>
            <span>我确认以上信息真实有效，并同意按岗位模板开通权限。</span>
          </div>

          <span class="field-err">{{ actErrors.form }}</span>
          <button class="btn btn-primary login-submit" type="submit">激活员工账号 <Icon name="i-arrow" /></button>
          <p class="login-help">激活后由门店管理员复核；改价、报损等敏感操作仍需授权额度。</p>
        </form>
      </div>
    </div>
  </section>
</template>