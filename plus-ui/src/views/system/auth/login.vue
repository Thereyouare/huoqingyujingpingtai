<!-- 火情智能预警平台登录页（设计稿还原版） -->
<template>
  <div class="login-page">
    <div class="page-brand">
      <img class="brand-logo" :src="brandLogo" alt="火情智能预警平台" />
    </div>

    <section class="intro-panel" aria-label="平台介绍">
      <h1>火情智能预警管理平台</h1>
      <span class="intro-line"></span>
      <p>多源感知风险 · 智能识别火情 · 快速联动处置</p>
    </section>

    <div class="top-tools">
      <AThemeColorPicker :current-color="currentThemeColor" @change="handleThemeColorChange" />
      <LangeSelect :show-tooltip="false" :show-animate="false" :show-background="false" />
      <button class="theme-button" type="button" aria-label="切换主题" @click="toggleDarkModeWithAnimation">
        <Icon size="18px" :code="isDark ? 'sun' : 'moon'" />
      </button>
    </div>

    <main class="login-card">
      <div class="card-heading">
        <h2>欢迎登录</h2>
        <span class="heading-line"></span>
        <p>火情智能预警平台 围绕AI火情预警服务平台</p>
      </div>

      <el-form ref="loginFormRef" class="login-form" :model="loginFormData" :rules="loginFormRules" @keyup.enter="handleLoginSubmit">
        <el-form-item v-if="captcha.tenantEnabled" prop="tenantId">
          <el-input v-model="loginFormData.tenantId" class="design-input" size="large" :placeholder="t('login.tenantId')" @blur="handleTenantIdBlur">
            <template #prefix><img class="input-image" :src="tenantIcon" alt="" /></template>
          </el-input>
        </el-form-item>

        <el-form-item prop="userName">
          <el-input v-model="loginFormData.userName" class="design-input" size="large" :placeholder="t('login.userName')" autocomplete="username">
            <template #prefix><img class="input-image" :src="usernameIcon" alt="" /></template>
          </el-input>
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            v-model="loginFormData.password"
            class="design-input"
            size="large"
            type="password"
            show-password
            :placeholder="t('login.password')"
            autocomplete="current-password"
          >
            <template #prefix><img class="input-image" :src="passwordIcon" alt="" /></template>
          </el-input>
        </el-form-item>

        <el-form-item v-if="captcha.captchaEnabled" prop="code" class="captcha-item">
          <el-input v-model="loginFormData.code" class="design-input captcha-input" size="large" :placeholder="t('login.code')" autocomplete="off">
            <template #prefix><Icon class="input-icon" code="topic" /></template>
          </el-input>
          <button class="captcha-button" type="button" aria-label="刷新验证码" @click="refreshCaptchaImage">
            <el-image :src="captcha.img" fit="cover" class="captcha-image" />
          </button>
        </el-form-item>

        <div class="remember-row">
          <el-checkbox v-model="loginFormData.rememberMe">{{ t('login.rememberPassword') }}</el-checkbox>
          <router-link class="forgot-link" to="/forgotPassword">{{ t('login.forgotPassword') }}</router-link>
        </div>

        <el-button class="login-button" :loading="isSubmitting" type="primary" size="large" @click.prevent="handleLoginSubmit">
          {{ isSubmitting ? t('login.logging') : t('login.login') }}
        </el-button>

        <div v-if="captcha.registerEnabled" class="register-row">
          <span>{{ t('login.noAccount') }}</span>
          <router-link to="/register">{{ t('login.registerNow') }}</router-link>
        </div>
      </el-form>
    </main>

    <footer class="footer">{{ copyright }}</footer>
  </div>
</template>

<script setup lang="ts">
import AThemeColorPicker from '@/components/ATheme/AThemeColorPicker.vue'
import LangeSelect from '@/layouts/components/Navbar/tools/LangSelect.vue'
import { imgCode } from '@/api/system/auth/authApi'
import type { CaptchaVo, PasswordLoginBody } from '@/api/system/auth/authTypes'
import { SystemConfig } from '@/systemConfig'
import { decryptLocal, encryptLocal } from '@/utils/crypto'
import { localCache } from '@/utils/cache'
import { toggleThemeWithAnimation } from '@/utils/themeAnimation'
import brandLogo from '@/assets/images/login_ui/logo.png'
import tenantIcon from '@/assets/images/login_ui/tenant.png'
import usernameIcon from '@/assets/images/login_ui/username.png'
import passwordIcon from '@/assets/images/login_ui/password.png'

const { t } = useI18n()
const userStore = useUserStore()
const router = useRouter()
const layout = useLayout()
const { setTheme } = useTheme()

const isDark = computed(() => layout.dark.value)
const currentThemeColor = computed(() => layout.theme.value)
const loginFormRef = ref<ElFormInstance>()
const loginFormData = ref<PasswordLoginBody>({
  tenantId: '',
  authType: 'password',
  userName: '',
  password: '',
  code: '',
  uuid: '',
  rememberMe: false
})
const captcha = ref<CaptchaVo>({
  captchaEnabled: true,
  tenantEnabled: true,
  tenantId: '',
  tenantTitle: '',
  registerEnabled: false,
  uuid: '',
  img: ''
})
const isSubmitting = ref(false)
const redirectUrl = ref('/')
const copyright = SystemConfig.brand.copyright

const loginFormRules: ElFormRules = {
  userName: [{ required: true, trigger: 'blur', message: t('login.rule.userName.required') }],
  password: [{ required: true, trigger: 'blur', message: t('login.rule.password.required') }],
  code: [{ required: true, trigger: 'change', message: t('login.rule.code.required') }]
}

watch(
  () => router.currentRoute.value,
  (route: any) => {
    if (route.query?.redirect) redirectUrl.value = decodeURIComponent(route.query.redirect)
  },
  { immediate: true }
)

/** 获取验证码并同步租户信息。 */
const refreshCaptchaImage = async (updateTenantId = false) => {
  const [err, data] = await imgCode()
  if (err || !data) return
  captcha.value = {
    ...captcha.value,
    ...data,
    captchaEnabled: data.captchaEnabled ?? true,
    tenantEnabled: data.tenantEnabled ?? true,
    registerEnabled: data.registerEnabled ?? false
  }
  if (captcha.value.captchaEnabled) {
    loginFormData.value.uuid = captcha.value.uuid
    loginFormData.value.code = ''
  }
  if (updateTenantId && captcha.value.tenantId) updateTenantInfo(captcha.value.tenantId)
}

/** 更新租户缓存及地址栏参数，保证刷新页面后租户上下文不丢失。 */
const updateTenantInfo = (tenantId: string) => {
  loginFormData.value.tenantId = tenantId
  localCache.set('tenantId', tenantId)
  const url = new URL(window.location.href)
  url.searchParams.set('tenantId', tenantId)
  window.history.replaceState(window.history.state, '', url.toString())
}

const handleTenantIdBlur = async () => {
  updateTenantInfo(loginFormData.value.tenantId)
  await refreshCaptchaImage(false)
}

const restoreLoginDataFromCache = () => {
  const cached = localCache.getJSON<PasswordLoginBody>('loginData')
  if (cached?.rememberMe) {
    loginFormData.value.userName = cached.userName || ''
    loginFormData.value.password = decryptLocal(cached.password || '') || cached.password || ''
    loginFormData.value.rememberMe = true
  }
}

const saveLoginDataToCache = () => {
  if (loginFormData.value.rememberMe) {
    localCache.setJSON('loginData', {
      authType: 'password',
      userName: loginFormData.value.userName,
      password: encryptLocal(loginFormData.value.password),
      rememberMe: true
    })
  } else {
    localCache.remove('loginData')
  }
}

/** 校验并提交登录请求，保持与现有登录页相同的认证和重定向流程。 */
const handleLoginSubmit = () => {
  loginFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) return
    isSubmitting.value = true
    saveLoginDataToCache()
    const [error] = await userStore.loginUser({
      authType: loginFormData.value.authType,
      userName: loginFormData.value.userName,
      password: loginFormData.value.password,
      code: loginFormData.value.code,
      uuid: loginFormData.value.uuid
    })
    if (!error) await router.push(redirectUrl.value || '/')
    else if (captcha.value.captchaEnabled) await refreshCaptchaImage(false)
    isSubmitting.value = false
  })
}

const toggleDarkModeWithAnimation = (event: MouseEvent) => toggleThemeWithAnimation(event, isDark.value)
const handleThemeColorChange = (color: string) => setTheme(color)

onMounted(async () => {
  await nextTick()
  const cachedTenantId = localCache.get('tenantId')
  if (cachedTenantId) loginFormData.value.tenantId = cachedTenantId
  await refreshCaptchaImage(!cachedTenantId)
  restoreLoginDataFromCache()
})
</script>

<style lang="scss" scoped>
@use '@/assets/styles/abstracts/variables' as *;

.login-page {
  position: relative;
  width: 100%;
  min-width: 320px;
  height: 100vh;
  overflow: hidden;
  color: #0a2a63;
  background: #dceeff url('@/assets/images/login_ui/background.png') center / cover no-repeat;
}
.login-page::after {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  content: '';
  background: linear-gradient(90deg, rgba(255, 255, 255, 0.12), rgba(255, 255, 255, 0.02) 58%, rgba(224, 241, 255, 0.12));
}
.page-brand {
  position: absolute;
  top: 46px;
  left: 48px;
  z-index: 2;
}
.brand-logo {
  display: block;
  width: 272px;
  height: auto;
}
.intro-panel {
  position: absolute;
  top: 19.5%;
  left: 8.3%;
  z-index: 1;
}
.intro-panel h1 {
  margin: 0;
  font-size: clamp(32px, 3vw, 56px);
  font-weight: 700;
  letter-spacing: 2px;
  color: #082e6d;
}
.intro-line,
.heading-line {
  display: block;
  width: 60px;
  height: 5px;
  margin-top: 24px;
  border-radius: 5px;
  background: #2187f5;
}
.intro-panel p {
  margin: 23px 0 0;
  font-size: clamp(15px, 1.25vw, 22px);
  letter-spacing: 8px;
  color: #083675;
}
.top-tools {
  position: absolute;
  top: 24px;
  right: 30px;
  z-index: 4;
  display: flex;
  align-items: center;
  gap: 12px;
}
.theme-button {
  display: grid;
  width: 32px;
  height: 32px;
  padding: 0;
  cursor: pointer;
  place-items: center;
  color: #2b5d91;
  border: 0;
  border-radius: 50%;
  background: transparent;
}
.theme-button:hover {
  background: rgba(255, 255, 255, 0.45);
}
.login-card {
  position: absolute;
  top: 14.4%;
  right: 6.6%;
  z-index: 2;
  box-sizing: border-box;
  // 设计稿卡片高度为 770px；矮视口时允许内容撑高卡片，避免验证码和按钮溢出。
  width: clamp(420px, 29.5vw, 566px);
  height: auto;
  min-height: min(71.3vh, 770px);
  padding: 68px 55px 44px;
  border: 1px solid rgba(255, 255, 255, 0.88);
  border-radius: 21px;
  background: rgba(255, 255, 255, 0.79);
  box-shadow: 0 16px 38px rgba(82, 144, 211, 0.18);
  backdrop-filter: blur(8px);
}
.card-heading {
  text-align: center;
}
.card-heading h2 {
  margin: 0;
  font-size: 36px;
  font-weight: 700;
  color: #3b3b3b;
}
.heading-line {
  width: 60px;
  height: 5px;
  margin: 17px auto 24px;
}
.card-heading p {
  margin: 0 0 48px;
  font-size: 16px;
  color: #60708e;
}
.login-form :deep(.el-form-item) {
  margin-bottom: 16px;
}
.login-form :deep(.el-form-item__error) {
  padding-top: 4px;
  color: #e45c65;
}
.design-input :deep(.el-input__wrapper) {
  height: 62px;
  padding: 0 20px;
  border: 1px solid #d6dce5;
  border-radius: 9px;
  box-shadow: none;
  background: rgba(255, 255, 255, 0.7);
}
.design-input :deep(.el-input__inner) {
  font-size: 18px;
  color: #43506a;
}
.design-input :deep(.el-input__inner::placeholder) {
  color: #9299a9;
}
.input-image {
  width: 21px;
  height: 21px;
  object-fit: contain;
  opacity: 0.75;
}
.input-icon {
  color: #8392a9;
  font-size: 21px;
}
.captcha-item :deep(.el-form-item__content) {
  display: flex;
  gap: 20px;
  align-items: center;
}
.captcha-input {
  flex: 1;
  min-width: 0;
}
.captcha-button {
  flex: 0 0 170px;
  width: 170px;
  height: 62px;
  padding: 0;
  overflow: hidden;
  cursor: pointer;
  border: 1px solid #d6dce5;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.7);
}
.captcha-image {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
}
.remember-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 22px 0 44px;
  color: #4c576d;
}
.remember-row :deep(.el-checkbox__label) {
  font-size: 16px;
  color: #4c576d;
}
.forgot-link,
.register-row a {
  color: #1283f5;
  text-decoration: none;
}
.forgot-link:hover,
.register-row a:hover {
  text-decoration: underline;
}
.login-button {
  width: 100%;
  height: 64px;
  border: 0;
  border-radius: 9px;
  font-size: 21px;
  letter-spacing: 7px;
  background: #2586f4;
  box-shadow: 0 9px 18px rgba(37, 134, 244, 0.2);
}
.login-button:hover {
  background: #1477e6;
}
.register-row {
  margin-top: 18px;
  font-size: 14px;
  text-align: center;
}
.register-row a {
  margin-left: 6px;
}
.footer {
  position: absolute;
  bottom: 29px;
  left: 50%;
  z-index: 2;
  transform: translateX(-50%);
  width: max-content;
  font-size: 16px;
  color: #113e72;
}

@media (max-width: $device-ipad-pro) {
  // 平板及窄屏笔记本改为单列，避免介绍文案与登录卡片争抢横向空间。
  .login-page {
    height: auto;
    min-height: 100vh;
    min-height: 100svh;
    overflow-x: hidden;
    overflow-y: auto;
  }
  .page-brand {
    top: 24px;
    left: 28px;
  }
  .brand-logo {
    width: min(240px, 32vw);
  }
  .intro-panel {
    display: none;
  }
  .top-tools {
    top: 20px;
    right: 24px;
  }
  .login-card {
    position: relative;
    top: auto;
    right: auto;
    width: min(566px, calc(100% - 48px));
    min-height: 0;
    margin: clamp(120px, 16vh, 160px) auto 86px;
    padding: 52px clamp(28px, 5vw, 55px) 40px;
  }
  .footer {
    bottom: 20px;
  }
}
@media (max-width: $device-phone) {
  .page-brand {
    top: 22px;
    left: 24px;
  }
  .brand-logo {
    width: 210px;
  }
  .intro-panel {
    display: none;
  }
  .top-tools {
    top: 20px;
    right: 20px;
  }
  .login-card {
    position: relative;
    top: auto;
    right: auto;
    left: auto;
    width: calc(100% - 32px);
    min-width: 0;
    height: auto;
    min-height: 0;
    margin: 104px auto 68px;
    padding: 42px 24px 32px;
  }
  .card-heading h2 {
    font-size: 28px;
  }
  .card-heading p {
    margin-bottom: 28px;
    font-size: 13px;
  }
  .design-input :deep(.el-input__wrapper) {
    height: 54px;
  }
  .captcha-button {
    flex-basis: 132px;
    width: 132px;
    height: 54px;
  }
  .remember-row {
    margin-bottom: 28px;
  }
  .login-button {
    height: 56px;
  }
  .footer {
    bottom: 12px;
    font-size: 11px;
  }
}

// 视口高度不足以容纳桌面版表单时，整体收紧间距与控件高度，保持按钮位于卡片内。
@media (max-height: 820px) and (min-width: #{$device-phone + 1px}) {
  .login-card {
    padding: 36px 40px 28px;
  }
  .card-heading h2 {
    font-size: 30px;
  }
  .heading-line {
    margin: 12px auto 16px;
  }
  .card-heading p {
    margin-bottom: 24px;
    font-size: 14px;
  }
  .login-form :deep(.el-form-item) {
    margin-bottom: 10px;
  }
  .design-input :deep(.el-input__wrapper) {
    height: 50px;
  }
  .captcha-button {
    height: 50px;
  }
  .remember-row {
    margin: 14px 0 24px;
  }
  .login-button {
    height: 54px;
  }
}

@media (max-height: 700px) and (min-width: #{$device-ipad-pro + 1px}) {
  // 极矮窗口下取消绝对定位，让页面可以自然滚动到完整表单。
  .login-page {
    height: auto;
    min-height: 100vh;
    overflow-x: hidden;
    overflow-y: auto;
  }
  .login-card {
    position: relative;
    top: auto;
    right: 6.6%;
    margin: 100px 6.6% 86px auto;
  }
}
</style>
