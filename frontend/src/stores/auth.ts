import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { authApi } from '../api'
import { tokenStore } from '../api/http'
import type { UserProfile } from '../types'

export const useAuthStore = defineStore('auth', () => {
  const user = ref<UserProfile | null>(null)
  const token = ref(tokenStore.get())
  const loading = ref(false)

  const isLoggedIn = computed(() => Boolean(token.value))
  const displayName = computed(() => user.value?.nickname || user.value?.username || '同学')

  function applySession(nextToken: string, profile: UserProfile) {
    token.value = nextToken
    tokenStore.set(nextToken)
    user.value = profile
  }

  async function login(username: string, password: string) {
    loading.value = true
    return authApi
      .login(username, password)
      .then((resp) => {
        applySession(resp.token, resp.user)
        return resp.user
      })
      .finally(() => {
        loading.value = false
      })
  }

  async function register(username: string, password: string, nickname: string) {
    loading.value = true
    return authApi
      .register(username, password, nickname)
      .then((resp) => {
        applySession(resp.token, resp.user)
        return resp.user
      })
      .finally(() => {
        loading.value = false
      })
  }

  async function fetchMe() {
    if (!token.value) {
      return null
    }
    return authApi
      .me()
      .then((profile) => {
        user.value = profile
        return profile
      })
      .catch((error) => {
        console.error('获取用户信息失败', error)
        logout()
        return null
      })
  }

  async function updateProfile(payload: Partial<UserProfile>) {
    return authApi.updateProfile(payload).then((profile) => {
      user.value = profile
      return profile
    })
  }

  function logout() {
    token.value = ''
    user.value = null
    tokenStore.clear()
  }

  return { user, token, loading, isLoggedIn, displayName, login, register, fetchMe, updateProfile, logout }
})
