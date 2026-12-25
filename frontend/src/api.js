import axios from 'axios'

const api = axios.create({
  baseURL: 'http://localhost:8080/api',
  timeout: 10000
})

// 经期记录
export const getRecords = () => api.get('/period-records')
export const addRecord = (payload) => api.post('/period-records', payload)
export const removeRecord = (id) => api.delete(`/period-records/${id}`)
export const getSummary = () => api.get('/dashboard/summary')
export const getPeriodAnalysis = () => api.get('/period-records/analysis')

// 身心状态记录
export const getWellbeingRecords = () => api.get('/wellbeing-records')
export const addWellbeingRecord = (payload) => api.post('/wellbeing-records', payload)
export const removeWellbeingRecord = (id) => api.delete(`/wellbeing-records/${id}`)
export const getWellbeingSummary = () => api.get('/wellbeing-records/summary')

// 后端与数据库连通性检测
export const checkHealth = () => api.get('/system/health')
