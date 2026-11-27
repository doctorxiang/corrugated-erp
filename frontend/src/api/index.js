import request from '../utils/request'

export const authApi = {
  login: data => request.post('/auth/login', data),
  logout: () => request.post('/auth/logout')
}

export const baseApi = {
  partners: (params) => request.get('/base/partners', { params }),
  partnersAll: (type) => request.get('/base/partners/all', { params: { type } }),
  savePartner: data => request.post('/base/partners', data),
  updatePartner: data => request.put('/base/partners', data),
  deletePartner: id => request.delete(`/base/partners/${id}`),
  papers: (params) => request.get('/base/papers', { params }),
  papersAll: () => request.get('/base/papers/all'),
  savePaper: data => request.post('/base/papers', data),
  updatePaper: data => request.put('/base/papers', data),
  deletePaper: id => request.delete(`/base/papers/${id}`),
  products: (params) => request.get('/base/products', { params }),
  productsAll: () => request.get('/base/products/all'),
  getProduct: id => request.get(`/base/products/${id}`),
  saveProduct: data => request.post('/base/products', data),
  updateProduct: data => request.put('/base/products', data),
  deleteProduct: id => request.delete(`/base/products/${id}`),
  rules: () => request.get('/base/rules')
}

export const salesApi = {
  orders: (params) => request.get('/sales/orders', { params }),
  detail: id => request.get(`/sales/orders/${id}`),
  create: data => request.post('/sales/orders', data),
  updateStatus: (id, status) => request.put(`/sales/orders/${id}/status`, null, { params: { status } }),
  quote: data => request.post('/sales/quote', data)
}

export const purchaseApi = {
  orders: (params) => request.get('/purchase/orders', { params }),
  save: data => request.post('/purchase/orders', data),
  updateStatus: (id, status) => request.put(`/purchase/orders/${id}/status`, null, { params: { status } })
}

export const productionApi = {
  plans: (params) => request.get('/production/plans', { params }),
  tasks: id => request.get(`/production/plans/${id}/tasks`),
  preview: data => request.post('/production/preview', data),
  generate: data => request.post('/production/plans', data),
  updateStatus: (id, status) => request.put(`/production/plans/${id}/status`, null, { params: { status } })
}

export const stockApi = {
  rolls: (params) => request.get('/stock/rolls', { params }),
  rollsAll: () => request.get('/stock/rolls/all'),
  recommend: data => request.post('/stock/recommend', data),
  returnRemnant: data => request.post('/stock/return-remnant', data),
  receive: data => request.post('/stock/receive', data),
  utilization: () => request.get('/stock/utilization'),
  transactions: (limit) => request.get('/stock/transactions', { params: { limit } })
}

export const dashboardApi = {
  stats: () => request.get('/dashboard/stats')
}

export const financeApi = {
  ar: (params) => request.get('/finance/ar', { params }),
  receive: data => request.post('/finance/ar/receive', data),
  ap: (params) => request.get('/finance/ap', { params }),
  pay: data => request.post('/finance/ap/pay', data),
  payments: (params) => request.get('/finance/payments', { params }),
  aging: () => request.get('/finance/aging'),
  summary: () => request.get('/finance/summary'),
  expenses: (params) => request.get('/finance/expenses', { params }),
  saveExpense: data => request.post('/finance/expenses', data),
  approveExpense: id => request.put(`/finance/expenses/${id}/approve`),
  deleteExpense: id => request.delete(`/finance/expenses/${id}`)
}
