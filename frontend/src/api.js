import axios from 'axios'

const api = axios.create({
  baseURL: 'http://localhost:8080/api',
  timeout: 10000
})

export const getRecords = () => api.get('/period-records')
export const addRecord = (payload) => api.post('/period-records', payload)
export const removeRecord = (id) => api.delete(`/period-records/${id}`)
export const getSummary = () => api.get('/dashboard/summary')
