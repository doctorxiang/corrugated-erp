import { defineStore } from 'pinia'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('erp_token') || '',
    userInfo: JSON.parse(localStorage.getItem('erp_user') || '{}')
  }),
  actions: {
    setLogin(data) {
      this.token = data.token
      this.userInfo = data
      localStorage.setItem('erp_token', data.token)
      localStorage.setItem('erp_user', JSON.stringify(data))
    },
    logout() {
      this.token = ''
      this.userInfo = {}
      localStorage.removeItem('erp_token')
      localStorage.removeItem('erp_user')
    }
  }
})
