<script setup>
import {
  computed,
  onMounted,
  onUnmounted,
  reactive,
  ref
} from 'vue'

import {
  addRecord,
  getRecords,
  getSummary,
  getPeriodAnalysis,
  removeRecord,
  getWellbeingRecords,
  addWellbeingRecord,
  removeWellbeingRecord,
  getWellbeingSummary,
  checkHealth
} from './api'

const records = ref([])
const recordCount = ref(0)
const analysis = ref(null)

const loading = ref(true)
const analysisLoading = ref(false)
const submitting = ref(false)

const error = ref('')
const success = ref('')
const analysisError = ref('')

const activeSection = ref(
  window.location.hash || '#overview'
)

const form = reactive({
  startDate: localTodayString(),
  endDate: '',
  flowLevel: 'MEDIUM',
  note: ''
})

const latestRecord = computed(
  () => records.value[0] || null
)

const flowLabel = (value) => ({
  LIGHT: '较少',
  MEDIUM: '适中',
  HEAVY: '较多'
}[value] || '未填写')

const dateLabel = (value) => value
  ? value.replaceAll('-', '.')
  : '未结束'

const predictionLabel = computed(() => {
  if (!analysis.value?.predictedNextStartDate) {
    return '—'
  }

  return analysis.value.predictedNextStartDate.replaceAll('-', '.')
})

const predictionRangeLabel = computed(() => {
  if (
    !analysis.value?.predictionWindowStart ||
    !analysis.value?.predictionWindowEnd
  ) {
    return '暂无预测区间'
  }

  return `${dateLabel(analysis.value.predictionWindowStart)} — ${dateLabel(analysis.value.predictionWindowEnd)}`
})

// 根据最近一次经期记录和历史周期分析，估算当前周期阶段。
// 日期按本地日历日计算，避免 UTC 时区造成日期偏差。
function toDayNumber(value) {
  if (!value || typeof value !== 'string') return null
  const match = value.slice(0, 10).match(/^(\d{4})-(\d{2})-(\d{2})$/)
  if (!match) return null
  const [, year, month, day] = match
  return Math.floor(Date.UTC(Number(year), Number(month) - 1, Number(day)) / 86400000)
}

function localTodayString() {
  const now = new Date()
  const year = now.getFullYear()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const cycleArt = computed(() => {
  const latest = latestRecord.value
  if (!latest?.startDate) {
    return {
      label: '等待第一次记录',
      detail: '添加经期记录后，将显示周期阶段。',
      moonClass: 'moon-full'
    }
  }

  const todayNumber = toDayNumber(localTodayString())
  const startNumber = toDayNumber(latest.startDate)
  if (startNumber === null || todayNumber === null || startNumber > todayNumber) {
    return {
      label: '等待记录更新',
      detail: '请检查最近一次经期记录日期。',
      moonClass: 'moon-full'
    }
  }

  const cycleDay = todayNumber - startNumber + 1
  const endNumber = toDayNumber(latest.endDate)

  if (endNumber !== null && todayNumber >= startNumber && todayNumber <= endNumber) {
    return {
      label: '经期中',
      detail: `本次记录第 ${cycleDay} 天`,
      moonClass: 'moon-full'
    }
  }

  if (endNumber === null && cycleDay <= 8) {
    return {
      label: '经期记录待完善',
      detail: '补充结束日期后，可更准确地展示周期阶段。',
      moonClass: 'moon-waning'
    }
  }

  const averageCycle = Number(analysis.value?.averageCycleLength)
  const predictedNumber = toDayNumber(analysis.value?.predictedNextStartDate)

  if (predictedNumber !== null) {
    const daysUntilNext = predictedNumber - todayNumber
    if (daysUntilNext >= 0 && daysUntilNext <= 5) {
      return {
        label: '经期临近',
        detail: `预计还有 ${daysUntilNext} 天左右 · 仅供记录参考`,
        moonClass: 'moon-waning'
      }
    }
    if (daysUntilNext < 0) {
      return {
        label: '等待周期更新',
        detail: '预计日期已过，请以实际经期记录为准。',
        moonClass: 'moon-waning'
      }
    }
  }

  if (!analysis.value?.sufficientData || !Number.isFinite(averageCycle) || averageCycle < 15) {
    return {
      label: '周期记录积累中',
      detail: `距离最近一次开始记录 ${cycleDay - 1} 天，继续记录有助于分析。`,
      moonClass: 'moon-waxing'
    }
  }

  const estimatedOvulationDay = averageCycle - 14
  if (Math.abs(cycleDay - estimatedOvulationDay) <= 2) {
    return {
      label: '排卵期附近（估算）',
      detail: '根据历史平均周期推算，并非医学检测结果。',
      moonClass: 'moon-full'
    }
  }

  if (cycleDay <= 10) {
    return {
      label: '经期结束后',
      detail: `当前为周期第 ${cycleDay} 天`,
      moonClass: 'moon-waxing'
    }
  }

  if (cycleDay < estimatedOvulationDay) {
    return {
      label: '周期中段',
      detail: '根据历史平均周期估算当前阶段。',
      moonClass: 'moon-half'
    }
  }

  return {
    label: '黄体期（估算）',
    detail: '根据历史平均周期估算当前阶段。',
    moonClass: 'moon-waning'
  }
})


const wellbeingRecords = ref([])
const wellbeingSummary = ref(null)
const wellbeingLoading = ref(false)
const wellbeingSubmitting = ref(false)
const wellbeingError = ref('')
const wellbeingSuccess = ref('')
const wellbeingForm = reactive({
  recordDate: localTodayString(),
  painLevel: 0,
  headacheLevel: 0,
  fatigueLevel: 0,
  mood: 'CALM',
  sleepHours: 8,
  exerciseMinutes: 0,
  note: ''
})
const moodLabel = (value) => ({
  CALM: '平稳', HAPPY: '愉快', ANXIOUS: '焦虑',
  LOW: '低落', IRRITABLE: '烦躁', TIRED: '疲惫'
}[value] || '未填写')
const wellbeingAdvice = computed(() => {
  const s = wellbeingSummary.value
  if (!s || !s.latestRecord) return ['先从记录今天的状态开始，连续记录有助于观察自己的变化。']
  const r = s.latestRecord
  const advice = []
  if (r.painLevel >= 7) advice.push('你记录的疼痛程度较高，建议优先休息；若疼痛明显、持续或影响日常生活，请及时寻求专业医疗帮助。')
  else if (r.painLevel >= 4) advice.push('可以根据身体感受适当降低今天的活动强度，并留出休息时间。')
  if (r.fatigueLevel >= 6) advice.push('疲劳感较明显，建议把学习任务拆分成短时段，避免长时间连续学习。')
  if (Number(r.sleepHours) < 6) advice.push('昨晚睡眠时间偏短，今天尽量安排规律作息，避免熬夜。')
  if (r.exerciseMinutes === 0) advice.push('如果身体状态允许，可以安排轻松散步或温和拉伸；不舒服时不必勉强运动。')
  if (r.mood === 'ANXIOUS' || r.mood === 'LOW' || r.mood === 'IRRITABLE') advice.push('可以尝试短暂离开学习环境、做几次缓慢呼吸，或向信任的人表达感受。')
  if (!advice.length) advice.push('目前记录没有触发特别提醒。保持适合自己的学习、休息与活动节奏即可。')
  return advice
})
async function loadWellbeing() {
  wellbeingLoading.value = true
  wellbeingError.value = ''
  try {
    const [listRes, summaryRes] = await Promise.all([
      getWellbeingRecords(),
      getWellbeingSummary()
    ])
    wellbeingRecords.value = listRes.data
    wellbeingSummary.value = summaryRes.data
  } catch (e) {
    wellbeingError.value = describeApiError(e)
  } finally {
    wellbeingLoading.value = false
  }
}
async function submitWellbeing() {
  wellbeingError.value = ''
  wellbeingSuccess.value = ''
  if (!wellbeingForm.recordDate) {
    wellbeingError.value = '请选择记录日期。'
    return
  }
  wellbeingSubmitting.value = true
  try {
    await addWellbeingRecord({
      ...wellbeingForm,
      sleepHours: Number(wellbeingForm.sleepHours),
      exerciseMinutes: Number(wellbeingForm.exerciseMinutes),
      note: wellbeingForm.note.trim() || null
    })
    wellbeingForm.note = ''
    wellbeingSuccess.value = '身心状态已保存。'
    await loadWellbeing()
  } catch (e) {
    wellbeingError.value = describeApiError(e)
  } finally {
    wellbeingSubmitting.value = false
  }
}
async function deleteWellbeing(id) {
  if (!window.confirm('确定删除这条身心状态记录吗？')) return
  try {
    await removeWellbeingRecord(id)
    wellbeingSuccess.value = '记录已删除。'
    await loadWellbeing()
  } catch (e) {
    wellbeingError.value = e.response?.data?.message || '删除失败，请稍后重试。'
  }
}

// 日历、筛选与导出：均由已保存的真实记录生成
const calendarCursor = ref(new Date(new Date().getFullYear(), new Date().getMonth(), 1))
const selectedCalendarDate = ref(localTodayString())
const recordKeyword = ref('')
const recordFlowFilter = ref('ALL')
const recordSortOrder = ref('newest')
const selectedRecordId = ref(null)
const wellbeingKeyword = ref('')
const wellbeingMoodFilter = ref('ALL')
const wellbeingRange = ref('7')
const calendarTitle = computed(() => `${calendarCursor.value.getFullYear()}年${calendarCursor.value.getMonth()+1}月`)
const calendarDays = computed(() => {
  const first = new Date(calendarCursor.value.getFullYear(), calendarCursor.value.getMonth(), 1)
  const start = new Date(first)
  start.setDate(1 - first.getDay())
  return Array.from({length: 42}, (_, i) => {
    const d = new Date(start)
    d.setDate(start.getDate()+i)
    const key = `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`
    const period = records.value.find(r => key >= r.startDate && key <= (r.endDate || r.startDate))
    const predicted = analysis.value?.predictionWindowStart && analysis.value?.predictionWindowEnd && key >= analysis.value.predictionWindowStart && key <= analysis.value.predictionWindowEnd
    return { key, day:d.getDate(), inMonth:d.getMonth()===calendarCursor.value.getMonth(), today:key===localTodayString(), period, predicted:!!predicted }
  })
})
const selectedDayInfo = computed(() => {
  const key = selectedCalendarDate.value
  const period = records.value.find(r => key >= r.startDate && key <= (r.endDate || r.startDate))
  const start = records.value.find(r => r.startDate === key)
  const state = wellbeingRecords.value.find(r => r.recordDate === key)
  return { period: period || start || null, state: state || null }
})
const filteredRecords = computed(() => records.value.filter(r => {
  const q = recordKeyword.value.trim().toLowerCase()
  const matchesText = !q || [r.startDate,r.endDate,r.note].some(v => String(v || '').toLowerCase().includes(q))
  return matchesText && (recordFlowFilter.value === 'ALL' || r.flowLevel === recordFlowFilter.value)
}))
const sortedRecords = computed(() => [...filteredRecords.value].sort((a,b) =>
  recordSortOrder.value === 'newest'
    ? String(b.startDate).localeCompare(String(a.startDate))
    : String(a.startDate).localeCompare(String(b.startDate))
))
const selectedRecord = computed(() =>
  records.value.find(r => r.id === selectedRecordId.value) || null
)
const averagePeriodDuration = computed(() => {
  const durations = records.value
    .filter(r => r.startDate && r.endDate && r.endDate >= r.startDate)
    .map(r => toDayNumber(r.endDate) - toDayNumber(r.startDate) + 1)
    .filter(n => n > 0 && n <= 15)
  return durations.length
    ? (durations.reduce((a,b) => a+b,0) / durations.length).toFixed(1)
    : null
})
const filteredWellbeing = computed(() => {
  const q = wellbeingKeyword.value.trim().toLowerCase()
  return wellbeingRecords.value.filter(r => {
    const matchesText = !q || [r.recordDate,r.note,moodLabel(r.mood)].some(v => String(v || '').toLowerCase().includes(q))
    return matchesText && (wellbeingMoodFilter.value === 'ALL' || r.mood === wellbeingMoodFilter.value)
  })
})
const wellbeingTrend = computed(() => {
  const limit = Number(wellbeingRange.value)
  return wellbeingRecords.value.slice(0, limit).slice().reverse()
})
const wellbeingMoodCounts = computed(() => {
  const counts = {}
  wellbeingRecords.value.forEach(r => { counts[r.mood] = (counts[r.mood] || 0) + 1 })
  return Object.entries(counts).sort((a,b) => b[1]-a[1]).map(([mood,count]) => ({mood:moodLabel(mood),count}))
})
const cycleInsight = computed(() => {
  if (!analysis.value?.sufficientData) return '记录至少几个周期后，可以更清楚地观察个人周期的变化。'
  const variation = Number(analysis.value.cycleVariation || 0)
  if (variation <= 3) return '目前参与统计的周期长度较接近。继续保持记录，观察后续变化。'
  if (variation <= 7) return '历史周期存在一定波动，预测日期建议结合身体感受灵活参考。'
  return '历史周期波动较明显，单次预测的不确定性较高，建议持续记录并关注自身变化。'
})
const wellbeingAverages = computed(() => {
  const list = wellbeingRecords.value.slice(0,7)
  if (!list.length) return null
  const avg = key => (list.reduce((sum,r)=>sum+Number(r[key] || 0),0)/list.length).toFixed(1)
  return { count:list.length, pain:avg('painLevel'), fatigue:avg('fatigueLevel'), sleep:avg('sleepHours'), exercise:avg('exerciseMinutes') }
})
const daysUntilPrediction = computed(() => {
  const n=toDayNumber(analysis.value?.predictedNextStartDate), t=toDayNumber(localTodayString())
  return n===null || t===null ? null : n-t
})
function moveCalendar(offset) {
  calendarCursor.value = new Date(calendarCursor.value.getFullYear(), calendarCursor.value.getMonth()+offset, 1)
}
function exportPeriods() {
  const rows = [['开始日期','结束日期','经量','备注'], ...filteredRecords.value.map(r=>[r.startDate,r.endDate||'',flowLabel(r.flowLevel),r.note||''])]
  const csv = '\ufeff' + rows.map(row=>row.map(v=>'"'+String(v).replaceAll('"','""')+'"').join(',')).join('\r\n')
  const url = URL.createObjectURL(new Blob([csv],{type:'text/csv;charset=utf-8'}))
  const a=document.createElement('a'); a.href=url; a.download='月伴_经期记录.csv'; a.click(); URL.revokeObjectURL(url)
}
function exportWellbeing() {
  const rows = [['日期','腹痛','头痛','疲劳','情绪','睡眠小时','运动分钟','备注'], ...filteredWellbeing.value.map(r=>[r.recordDate,r.painLevel,r.headacheLevel,r.fatigueLevel,moodLabel(r.mood),r.sleepHours,r.exerciseMinutes,r.note||''])]
  const csv='\ufeff'+rows.map(row=>row.map(v=>'"'+String(v).replaceAll('"','""')+'"').join(',')).join('\r\n')
  const url=URL.createObjectURL(new Blob([csv],{type:'text/csv;charset=utf-8'})); const a=document.createElement('a'); a.href=url; a.download='月伴_身心状态.csv'; a.click(); URL.revokeObjectURL(url)
}

// 新增：生活计划、每日照护清单与知识卡片（浏览器本地保存，不依赖后端）
const dailyTasks = ref([
  { id: 1, title: '按自己的节奏补充饮水', detail: '根据口渴和日常活动安排饮水', done: false },
  { id: 2, title: '安排一次短暂休息', detail: '学习或工作间隙离开屏幕几分钟', done: false },
  { id: 3, title: '留意今天的身体感受', detail: '不舒服时及时调整活动强度', done: false },
  { id: 4, title: '尽量保持规律作息', detail: '为睡眠预留稳定时间', done: false }
])
const taskDraft = ref('')
const careChecks = ref({ warm: false, rest: false, food: false, mood: false })
const careNote = ref('')
const dataHealth = ref({ loading: false, ok: false, message: '尚未检测' })
const dataRefreshing = ref(false)
const dataRefreshMessage = ref('')
const dataRefreshError = ref(false)
const knowledgeTab = ref('cycle')
const completedTasks = computed(() => dailyTasks.value.filter(t => t.done).length)
function persistPersonalTools() {
  localStorage.setItem('yueban_daily_tasks', JSON.stringify(dailyTasks.value))
  localStorage.setItem('yueban_care_checks', JSON.stringify(careChecks.value))
  localStorage.setItem('yueban_care_note', careNote.value)
}
function loadPersonalTools() {
  try {
    const tasks = JSON.parse(localStorage.getItem('yueban_daily_tasks') || 'null')
    const checks = JSON.parse(localStorage.getItem('yueban_care_checks') || 'null')
    if (Array.isArray(tasks)) dailyTasks.value = tasks
    if (checks && typeof checks === 'object') careChecks.value = { ...careChecks.value, ...checks }
    careNote.value = localStorage.getItem('yueban_care_note') || ''
  } catch { /* 忽略损坏的本地缓存，使用默认清单 */ }
}
function addDailyTask() {
  const title = taskDraft.value.trim()
  if (!title) return
  dailyTasks.value.push({ id: Date.now(), title, detail: '自定义生活安排', done: false })
  taskDraft.value = ''
  persistPersonalTools()
}
function removeDailyTask(id) {
  dailyTasks.value = dailyTasks.value.filter(t => t.id !== id)
  persistPersonalTools()
}
function toggleTask(task) { task.done = !task.done; persistPersonalTools() }
function exportAllData() {
  const payload = {
    exportedAt: new Date().toISOString(),
    periodRecords: records.value,
    wellbeingRecords: wellbeingRecords.value,
    note: '仅包含当前接口已保存的数据；生活清单保存在当前浏览器。'
  }
  const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a'); a.href = url; a.download = '月伴_个人数据备份.json'; a.click()
  URL.revokeObjectURL(url)
}
async function testBackend() {
  dataHealth.value = { loading: true, ok: false, message: '正在检测后端与数据库…' }
  try {
    const result = await checkHealth()
    dataHealth.value = { loading: false, ok: !!result.data.database && !!result.data.tables, message: result.data.message || '接口连接成功' }
  } catch (e) {
    dataHealth.value = { loading: false, ok: false, message: describeApiError(e) }
  }
}
function describeApiError(e) {
  if (e.response) {
    const serverMessage = e.response.data?.message || e.response.data?.error || e.response.statusText
    return `HTTP ${e.response.status}：${serverMessage || '服务器拒绝请求'}`
  }
  if (e.request) return '没有收到后端响应。请确认后端已启动、端口 8080 可用，并查看 IDEA 后端控制台。'
  return e.message || '请求未能发出。'
}

// 同步左侧导航高亮
function updateActiveSection() {
  const hash = window.location.hash
  activeSection.value = ['#new-record', '#records'].includes(hash) ? '#records' : (['#care', '#knowledge', '#about'].includes(hash) ? '#planner' : (hash || '#overview'))
}

// 加载经期记录和首页统计
async function loadData() {
  loading.value = true
  error.value = ''

  try {
    const [recordRes, summaryRes] = await Promise.all([
      getRecords(),
      getSummary()
    ])

    records.value = recordRes.data
    recordCount.value = summaryRes.data.recordCount
  } catch (e) {
    error.value = describeApiError(e)
  } finally {
    loading.value = false
  }
}

// 加载周期分析
async function loadAnalysis() {
  analysisLoading.value = true
  analysisError.value = ''

  try {
    const response = await getPeriodAnalysis()
    analysis.value = response.data
  } catch (e) {
    analysisError.value = describeApiError(e)
  } finally {
    analysisLoading.value = false
  }
}

// 同时刷新所有数据
async function refreshData() {
  await Promise.all([
    loadData(),
    loadAnalysis()
  ])
}
async function refreshAllData() {
  dataRefreshing.value = true
  dataRefreshMessage.value = ''
  dataRefreshError.value = false
  try {
    await Promise.all([loadData(), loadAnalysis(), loadWellbeing()])
    if (error.value || analysisError.value || wellbeingError.value) {
      dataRefreshError.value = true
      dataRefreshMessage.value = '部分数据刷新失败，请检查对应页面的错误提示和后端日志。'
    } else {
      dataRefreshMessage.value = '全部数据已重新读取。'
    }
  } catch (e) {
    dataRefreshError.value = true
    dataRefreshMessage.value = describeApiError(e)
  } finally {
    dataRefreshing.value = false
  }
}

// 新增经期记录
async function submitRecord() {
  error.value = ''
  success.value = ''

  if (!form.startDate) {
    error.value = '请先选择经期开始日期。'
    return
  }

  if (form.endDate && form.endDate < form.startDate) {
    error.value = '结束日期不能早于开始日期。'
    return
  }

  submitting.value = true

  try {
    await addRecord({
      startDate: form.startDate,
      endDate: form.endDate || null,
      flowLevel: form.flowLevel,
      note: form.note.trim() || null
    })

    form.endDate = ''
    form.note = ''

    success.value = '记录已保存。'
    await refreshData()
  } catch (e) {
    error.value = describeApiError(e)
  } finally {
    submitting.value = false
  }
}

// 删除经期记录
async function deleteRecord(id) {
  if (!window.confirm('确定删除这条记录吗？')) {
    return
  }

  error.value = ''
  success.value = ''

  try {
    await removeRecord(id)
    success.value = '记录已删除。'
    await refreshData()
  } catch (e) {
    error.value = e.response?.data?.message ||
      '删除失败，请稍后重试。'
  }
}

onMounted(() => {
  loadPersonalTools()
  refreshData()
  loadWellbeing()
  updateActiveSection()

  window.addEventListener(
    'hashchange',
    updateActiveSection
  )
})

onUnmounted(() => {
  window.removeEventListener(
    'hashchange',
    updateActiveSection
  )
})
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar">
      <div class="brand">
        <span class="brand-mark">月</span>
        <span>月伴</span>
      </div>

      <p class="side-caption">经期与日常健康记录</p>

      <nav>
        <a class="nav-item" :class="{ active: activeSection === '#overview' }" href="#overview"><span>⌂</span> 首页概览</a>
        <a class="nav-item" :class="{ active: activeSection === '#calendar' }" href="#calendar"><span>▦</span> 经期日历</a>
        <a class="nav-item" :class="{ active: activeSection === '#analysis' }" href="#analysis"><span>◷</span> 周期分析</a>
        <a class="nav-item" :class="{ active: activeSection === '#records' || activeSection === '#new-record' }" href="#records"><span>▤</span> 经期管理</a>
        <a class="nav-item" :class="{ active: activeSection === '#wellbeing' }" href="#wellbeing"><span>♡</span> 身心状态</a>
        <a class="nav-item" :class="{ active: activeSection === '#planner' }" href="#planner"><span>▣</span> 生活与照护</a>
        <a class="nav-item" :class="{ active: activeSection === '#data-center' }" href="#data-center"><span>⇩</span> 数据中心</a>
      </nav>

      <div class="privacy-note">
        <span class="privacy-dot"></span>

        <div>
          <strong>隐私提示</strong>
          <p>当前为本地开发版，请勿录入真实健康信息。</p>
        </div>
      </div>

      <div class="side-bottom">
        月伴 · 关照每一个日常
      </div>
    </aside>

    <main class="main-content">
      <header class="topbar">
        <div>
          <p class="eyebrow">个人健康空间</p>
          <h1>你好，欢迎回来</h1>
        </div>

        <div class="today">
          {{ new Date().toLocaleDateString('zh-CN', {
            year: 'numeric',
            month: 'long',
            day: 'numeric',
            weekday: 'long'
          }) }}
        </div>
      </header>

      <section id="overview" v-show="activeSection === '#overview'" class="welcome-panel">
        <div>
          <p class="panel-kicker">
            温柔记录，了解自己的节奏
          </p>

          <h2>
            身体的变化，<br />
            值得被认真看见。
          </h2>

          <p class="panel-copy">
            从一次简单记录开始，慢慢建立属于自己的健康档案。
          </p>

          <a class="text-link" href="#records">
            记录本次经期 <span>→</span>
          </a>
        </div>

        <div class="orbital-art" :aria-label="cycleArt.label">
          <div class="orbital-ring"></div>
          <div class="orbital-core" :class="cycleArt.moonClass">
            <span>月</span>
          </div>
          <span class="spark spark-one">✳</span>
          <span class="spark spark-two">✦</span>
          <div class="orbital-caption">
            <strong>{{ cycleArt.label }}</strong>
            <span>{{ cycleArt.detail }}</span>
          </div>
        </div>
      </section>

      <section v-show="activeSection === '#overview'" class="stats-row">
        <article class="stat-card">
          <p>累计记录</p>
          <strong>{{ recordCount }}</strong>
          <span>次经期记录</span>
        </article>

        <article class="stat-card">
          <p>最近一次开始</p>
          <strong class="date-stat">
            {{
              latestRecord
                ? latestRecord.startDate.replaceAll('-', '.')
                : '—'
            }}
          </strong>
          <span>以实际记录为准</span>
        </article>

        <article class="stat-card">
          <p>最近一次经量</p>
          <strong class="date-stat">
            {{
              latestRecord
                ? flowLabel(latestRecord.flowLevel)
                : '—'
            }}
          </strong>
          <span>来自你的记录</span>
        </article>
      </section>

      <section v-show="activeSection === '#overview'" class="overview-extras">
        <article class="surface overview-card"><div class="mini-card-head"><span>周期小日历</span><a href="#calendar">打开日历 →</a></div><div class="overview-cycle"><strong>{{ daysUntilPrediction === null ? '—' : (daysUntilPrediction >= 0 ? `还有 ${daysUntilPrediction} 天` : '预测日期已过') }}</strong><p>{{ analysis?.predictedNextStartDate ? `预计下次经期：${predictionLabel}` : '继续记录，积累周期数据后可生成预测。' }}</p><small>{{ predictionRangeLabel }}</small></div><a class="soft-button inline-action" href="#analysis">查看周期分析</a></article>
        <article class="surface overview-card"><div class="mini-card-head"><span>最近身心状态</span><a href="#wellbeing">去记录 →</a></div><template v-if="wellbeingSummary?.latestRecord"><strong class="overview-big">{{ moodLabel(wellbeingSummary.latestRecord.mood) }}</strong><p>腹痛 {{ wellbeingSummary.latestRecord.painLevel }}/10 · 疲劳 {{ wellbeingSummary.latestRecord.fatigueLevel }}/10</p><small>{{ wellbeingSummary.latestRecord.recordDate }} · 睡眠 {{ wellbeingSummary.latestRecord.sleepHours }} 小时</small></template><div v-else class="overview-cycle"><strong>还没有状态记录</strong><p>记录睡眠、情绪和身体感受，慢慢了解自己的日常节奏。</p></div><a class="soft-button inline-action" href="#wellbeing">查看身心状态</a></article>
        <article class="surface overview-card"><div class="mini-card-head"><span>快捷操作</span><span>QUICK ACTIONS</span></div><div class="quick-actions"><a href="#records">＋ 添加经期记录</a><a href="#wellbeing">♡ 记录今日状态</a><a href="#records">▤ 管理历史记录</a><a href="#calendar">▦ 查看月历</a></div></article>
      </section>

      <div
        v-if="error"
        v-show="activeSection === '#overview' || activeSection === '#records' || activeSection === '#new-record'"
        class="notice error"
        role="alert"
      >
        {{ error }}
      </div>

      <div
        v-if="success"
        v-show="activeSection === '#overview' || activeSection === '#records' || activeSection === '#new-record'"
        class="notice success"
        role="status"
      >
        {{ success }}
      </div>

      <!-- 周期智能分析 -->
      <section
        id="analysis"
        v-show="activeSection === '#analysis'"
        class="surface analysis-panel"
      >
        <div class="section-heading">
          <div>
            <p class="eyebrow">基于历史记录的统计</p>
            <h3>周期智能分析</h3>
          </div>

          <span class="section-number">01</span>
        </div>

        <div
          v-if="analysisLoading"
          class="state-message"
        >
          正在分析历史周期…
        </div>

        <div
          v-else-if="analysisError"
          class="notice error"
        >
          {{ analysisError }}

          <button
            type="button"
            class="retry-button"
            @click="loadAnalysis"
          >
            重新加载
          </button>
        </div>

        <div v-else-if="analysis">
          <div
            v-if="analysis.sufficientData"
            class="analysis-content"
          >
            <div class="prediction-highlight">
              <div>
                <p>预计下次经期开始日期</p>
                <strong>{{ predictionLabel }}</strong>
                <span>
                  {{ predictionRangeLabel }} · 参考区间
                </span>
              </div>

              <div class="prediction-symbol">月</div>
            </div>

            <div class="analysis-stats">
              <article>
                <span>平均周期</span>
                <strong>
                  {{ analysis.averageCycleLength }} 天
                </strong>
              </article>

              <article>
                <span>最短周期</span>
                <strong>
                  {{ analysis.shortestCycle }} 天
                </strong>
              </article>

              <article>
                <span>最长周期</span>
                <strong>
                  {{ analysis.longestCycle }} 天
                </strong>
              </article>

              <article>
                <span>周期波动</span>
                <strong>
                  {{ analysis.cycleVariation }} 天
                </strong>
              </article>
            </div>

            <div class="cycle-chart" v-if="analysis.cycleLengths?.length"><div class="chart-heading"><strong>历史周期变化</strong><span>每根柱子代表一个周期（天）</span></div><div class="cycle-bars"><div v-for="(days,index) in analysis.cycleLengths" :key="index" class="cycle-bar-item"><strong>{{ days }}</strong><i :style="{height: `${Math.max(12, Math.min(100, days / Math.max(...analysis.cycleLengths) * 100))}%`}"></i><small>第{{ index+1 }}次</small></div></div></div>
            <div class="analysis-extra-grid">
              <article class="analysis-extra-card">
                <span>平均经期时长</span>
                <strong>{{ averagePeriodDuration === null ? '数据不足' : `${averagePeriodDuration} 天` }}</strong>
                <small>仅统计同时填写开始和结束日期的记录</small>
              </article>
              <article class="analysis-extra-card">
                <span>参与统计周期</span>
                <strong>{{ analysis.cycleCount }} 个</strong>
                <small>以系统识别到的有效周期为准</small>
              </article>
              <article class="analysis-extra-card">
                <span>预测距离</span>
                <strong>{{ daysUntilPrediction === null ? '—' : (daysUntilPrediction >= 0 ? `${daysUntilPrediction} 天` : '已超过') }}</strong>
                <small>相对于今天的估算值</small>
              </article>
            </div>
            <div class="insight-note"><strong>数据解读</strong><p>{{ cycleInsight }}</p><p>{{ analysis.message }}</p></div>

            <div class="cycle-history">
              <span>参与分析的历史周期</span>

              <div class="cycle-tags">
                <span
                  v-for="(cycle, index) in analysis.cycleLengths"
                  :key="index"
                >
                  {{ cycle }} 天
                </span>
              </div>
            </div>
          </div>

          <div
            v-else
            class="analysis-empty"
          >
            <div class="empty-icon">月</div>

            <strong>还需要更多记录</strong>

            <p>{{ analysis.message }}</p>

            <span>
              当前有 {{ analysis.recordCount }} 条不同的有效经期开始记录，
              已识别 {{ analysis.cycleCount }} 个合理周期。
            </span>

            <a
              href="#records"
              class="text-link"
            >
              去添加记录 →
            </a>
          </div>
        </div>
      </section>

      <section class="content-grid period-management-grid" v-show="['#records', '#new-record'].includes(activeSection)">
        <article
          id="new-record"
          class="surface form-panel"
        >
          <div class="section-heading">
            <div>
              <p class="eyebrow">新增一条记录</p>
              <h3>记录经期</h3>
            </div>

            <span class="section-number">02</span>
          </div>

          <div class="form-helper-panel"><strong>记录小贴士</strong><p>尽量在经期开始时记录开始日期；结束日期可以之后补充。保持记录方式一致，有助于后续周期统计。</p><div class="form-helper-tags"><span>日期准确</span><span>经量按实际感受选择</span><span>备注可选填</span></div></div>
          <form @submit.prevent="submitRecord">
            <label>
              开始日期

              <input
                v-model="form.startDate"
                type="date"
                required
              />
            </label>

            <label>
              结束日期
              <span class="optional">选填</span>

              <input
                v-model="form.endDate"
                type="date"
                :min="form.startDate"
              />
              <small class="field-hint">{{ form.endDate && form.startDate && form.endDate >= form.startDate ? `本次记录时长：${toDayNumber(form.endDate)-toDayNumber(form.startDate)+1} 天` : '暂不填写也可以，之后可在记录中补充。' }}</small>
            </label>

            <label>经量</label>

            <div class="choice-row">
              <button
                type="button"
                :class="{ chosen: form.flowLevel === 'LIGHT' }"
                @click="form.flowLevel = 'LIGHT'"
              >
                较少
              </button>

              <button
                type="button"
                :class="{ chosen: form.flowLevel === 'MEDIUM' }"
                @click="form.flowLevel = 'MEDIUM'"
              >
                适中
              </button>

              <button
                type="button"
                :class="{ chosen: form.flowLevel === 'HEAVY' }"
                @click="form.flowLevel = 'HEAVY'"
              >
                较多
              </button>
            </div>

            <label>
              备注
              <span class="optional">选填</span>

              <textarea
                v-model="form.note"
                maxlength="500"
                rows="3"
                placeholder="例如：身体感受、需要留意的事情……"
              ></textarea>
            </label>

            <button
              class="primary-button"
              type="submit"
              :disabled="submitting"
            >
              {{ submitting ? '正在保存…' : '保存记录' }}
            </button>
          </form>
        </article>

        <article
          id="records"
          class="surface records-panel"
        >
          <div class="section-heading">
            <div>
              <p class="eyebrow">你的个人档案</p>
              <h3>近期记录</h3>
            </div>

            <span class="section-number">03</span>
          </div>

          <div class="records-tools" v-if="records.length">
            <input v-model="recordKeyword" type="search" placeholder="搜索日期或备注…" aria-label="搜索经期记录" />
            <select v-model="recordFlowFilter" aria-label="按经量筛选"><option value="ALL">全部经量</option><option value="LIGHT">较少</option><option value="MEDIUM">适中</option><option value="HEAVY">较多</option></select><select v-model="recordSortOrder" aria-label="记录排序"><option value="newest">日期从新到旧</option><option value="oldest">日期从旧到新</option></select>
            <button class="soft-button" type="button" @click="exportPeriods">导出 CSV</button>
            <span class="tool-count">显示 {{ filteredRecords.length }} / {{ records.length }} 条</span>
          </div>
          <div
            v-if="loading"
            class="state-message"
          >
            正在读取记录…
          </div>

          <div
            v-else-if="records.length === 0"
            class="empty-state"
          >
            <div class="empty-icon">日</div>

            <strong>还没有经期记录</strong>

            <p>
              添加第一条记录，开始建立自己的周期档案。
            </p>
          </div>

          <div v-else-if="!filteredRecords.length" class="empty-state"><strong>没有符合条件的记录</strong><p>试试修改搜索关键词或经量筛选。</p></div>
          <div
            v-else
            class="record-list"
          >
            <div
              v-for="record in sortedRecords"
              :key="record.id"
              class="record-item"
            >
              <div class="record-date">
                <strong>
                  {{ record.startDate.replaceAll('-', '.') }}
                </strong>

                <span>开始日期</span>
              </div>

              <div class="record-detail">
                <strong>
                  {{ flowLabel(record.flowLevel) }} ·
                  {{
                    record.endDate
                      ? '已填写结束日期'
                      : '进行中 / 未填写结束日期'
                  }}
                </strong>

                <p>
                  {{ record.note || '暂无备注' }}
                </p>

                <small>
                  {{ dateLabel(record.endDate) }}
                </small>
              </div>

              <div class="record-actions">
                <button class="text-button" type="button" @click="selectedRecordId = selectedRecordId === record.id ? null : record.id">
                  {{ selectedRecordId === record.id ? '收起' : '详情' }}
                </button>
                <button class="delete-button" type="button" aria-label="删除记录" @click="deleteRecord(record.id)">删除</button>
              </div>
              <div v-if="selectedRecordId === record.id" class="record-expanded">
                <span>开始：{{ record.startDate }}</span>
                <span>结束：{{ record.endDate || '尚未填写' }}</span>
                <span>经量：{{ flowLabel(record.flowLevel) }}</span>
                <p>备注：{{ record.note || '暂无备注' }}</p>
              </div>
            </div>
          </div>
        </article>
      </section>


      <section id="wellbeing" v-show="activeSection === '#wellbeing'" class="surface wellbeing-panel">
        <div class="section-heading">
          <div>
            <p class="eyebrow">身体感受与日常节奏</p>
            <h3>身心状态记录</h3>
          </div>
          <span class="section-number">04</span>
        </div>
        <p class="wellbeing-intro">记录当天的感受，观察自己的变化。所有建议均为一般生活管理提示，不构成医疗判断。</p>
        <div v-if="wellbeingError" class="notice error" role="alert">{{ wellbeingError }}</div>
        <div v-if="wellbeingSuccess" class="notice success" role="status">{{ wellbeingSuccess }}</div>
        <div class="wellbeing-layout">
          <form class="wellbeing-form" @submit.prevent="submitWellbeing">
            <label>记录日期
              <input v-model="wellbeingForm.recordDate" type="date" required />
            </label>
            <div class="wellbeing-fields">
              <label>腹痛程度 <strong>{{ wellbeingForm.painLevel }}/10</strong>
                <input v-model.number="wellbeingForm.painLevel" type="range" min="0" max="10" />
              </label>
              <label>头痛程度 <strong>{{ wellbeingForm.headacheLevel }}/10</strong>
                <input v-model.number="wellbeingForm.headacheLevel" type="range" min="0" max="10" />
              </label>
              <label>疲劳程度 <strong>{{ wellbeingForm.fatigueLevel }}/10</strong>
                <input v-model.number="wellbeingForm.fatigueLevel" type="range" min="0" max="10" />
              </label>
            </div>
            <label>今天的情绪
              <select v-model="wellbeingForm.mood">
                <option value="CALM">平稳</option><option value="HAPPY">愉快</option>
                <option value="ANXIOUS">焦虑</option><option value="LOW">低落</option>
                <option value="IRRITABLE">烦躁</option><option value="TIRED">疲惫</option>
              </select>
            </label>
            <div class="wellbeing-fields">
              <label>睡眠时长（小时）
                <input v-model.number="wellbeingForm.sleepHours" type="number" min="0" max="24" step="0.5" required />
              </label>
              <label>运动时长（分钟）
                <input v-model.number="wellbeingForm.exerciseMinutes" type="number" min="0" max="1440" required />
              </label>
            </div>
            <label>备注 <span class="optional">选填</span>
              <textarea v-model="wellbeingForm.note" maxlength="500" rows="3" placeholder="例如：今天课程较多、休息情况……"></textarea>
            </label>
            <button class="primary-button" type="submit" :disabled="wellbeingSubmitting">
              {{ wellbeingSubmitting ? '正在保存…' : '保存状态记录' }}
            </button>
          </form>
          <div class="wellbeing-insights">
            <div class="wellbeing-summary">
              <span>累计状态记录</span>
              <strong>{{ wellbeingSummary?.recordCount ?? '—' }} <small>条</small></strong>
              <span>最近记录：{{ wellbeingSummary?.latestRecord?.recordDate || '暂无' }}</span>
            </div>
            <h4>今日生活建议</h4>
            <p v-if="wellbeingLoading" class="state-message">正在整理状态信息…</p>
            <ul v-else>
              <li v-for="(tip, index) in wellbeingAdvice" :key="index">{{ tip }}</li>
            </ul>
            <p class="analysis-message">建议根据当天记录自动生成。身体不适时请以自身感受为准，必要时咨询专业人员。</p>
          </div>
        </div>
        <div class="wellbeing-history">
          <div class="section-heading wellbeing-history-heading"><div><p class="eyebrow">RECENT PATTERNS</p><h3>状态趋势与历史</h3></div><label class="trend-range">趋势范围<select v-model="wellbeingRange"><option value="7">最近 7 条</option><option value="14">最近 14 条</option><option value="30">最近 30 条</option></select></label></div>
          <div class="trend-panel" v-if="wellbeingTrend.length">
            <div class="trend-chart">
              <div v-for="item in wellbeingTrend" :key="item.id" class="trend-column">
                <div class="trend-bars">
                  <i class="pain-bar" :style="{height: `${Math.max(4, Number(item.painLevel) * 10)}%`}" :title="`腹痛 ${item.painLevel}/10`"></i>
                  <i class="fatigue-bar" :style="{height: `${Math.max(4, Number(item.fatigueLevel) * 10)}%`}" :title="`疲劳 ${item.fatigueLevel}/10`"></i>
                </div>
                <small>{{ item.recordDate.slice(5) }}</small>
              </div>
            </div>
            <div class="trend-legend"><span><i class="pain-key"></i>腹痛程度</span><span><i class="fatigue-key"></i>疲劳程度</span><span class="trend-hint">数值越高代表记录程度越高</span></div>
          </div>
          <div class="mood-frequency" v-if="wellbeingMoodCounts.length"><strong>情绪记录分布</strong><div class="mood-chip-list"><span v-for="item in wellbeingMoodCounts" :key="item.mood">{{ item.mood }} · {{ item.count }} 次</span></div></div>
          <div class="wellbeing-metrics" v-if="wellbeingAverages"><article><span>最近 {{ wellbeingAverages.count }} 条平均腹痛</span><strong>{{ wellbeingAverages.pain }} / 10</strong></article><article><span>平均疲劳</span><strong>{{ wellbeingAverages.fatigue }} / 10</strong></article><article><span>平均睡眠</span><strong>{{ wellbeingAverages.sleep }} 小时</strong></article><article><span>平均运动</span><strong>{{ wellbeingAverages.exercise }} 分钟</strong></article></div>
          <div class="records-tools" v-if="wellbeingRecords.length"><input v-model="wellbeingKeyword" type="search" placeholder="搜索日期、情绪或备注…" aria-label="搜索身心状态"/><select v-model="wellbeingMoodFilter" aria-label="按情绪筛选"><option value="ALL">全部情绪</option><option value="CALM">平稳</option><option value="HAPPY">愉快</option><option value="ANXIOUS">焦虑</option><option value="LOW">低落</option><option value="IRRITABLE">烦躁</option><option value="TIRED">疲惫</option></select><button class="soft-button" type="button" @click="exportWellbeing">导出 CSV</button><span class="tool-count">显示 {{ filteredWellbeing.length }} / {{ wellbeingRecords.length }} 条</span></div>
          <p v-if="wellbeingLoading" class="state-message">正在读取记录…</p>
          <p v-else-if="!wellbeingRecords.length" class="empty-state">还没有身心状态记录。</p>
          <div v-else-if="filteredWellbeing.length" class="record-list">
            <div v-for="item in filteredWellbeing" :key="item.id" class="record-item">
              <div class="record-date"><strong>{{ item.recordDate }}</strong><span>{{ moodLabel(item.mood) }}</span></div>
              <div class="record-detail">
                <strong>腹痛 {{ item.painLevel }}/10 · 头痛 {{ item.headacheLevel }}/10 · 疲劳 {{ item.fatigueLevel }}/10</strong>
                <p>睡眠 {{ item.sleepHours }} 小时 · 运动 {{ item.exerciseMinutes }} 分钟</p>
                <small>{{ item.note || '暂无备注' }}</small>
              </div>
              <button class="delete-button" type="button" @click="deleteWellbeing(item.id)">删除</button>
            </div>
          </div>
          <p v-if="!wellbeingLoading && wellbeingRecords.length && !filteredWellbeing.length" class="empty-state">没有找到匹配的状态记录。</p>
        </div>
      </section>

      <section id="calendar" v-show="activeSection === '#calendar'" class="surface extra-page calendar-page">
        <div class="section-heading"><div><p class="eyebrow">周期日期一览</p><h3>经期日历</h3></div><span class="section-number">05</span></div>
        <p class="page-intro">点击日期查看当天的经期和身心状态记录。预测区间仅供参考，不代表实际经期。</p>
        <div class="calendar-summary-row"><article><span>本月经期记录</span><strong>{{ records.filter(r => r.startDate.slice(0,7) === `${calendarCursor.getFullYear()}-${String(calendarCursor.getMonth()+1).padStart(2,'0')}`).length }} 条</strong></article><article><span>本月状态记录</span><strong>{{ wellbeingRecords.filter(r => r.recordDate.slice(0,7) === `${calendarCursor.getFullYear()}-${String(calendarCursor.getMonth()+1).padStart(2,'0')}`).length }} 条</strong></article><article><span>预测参考</span><strong>{{ analysis?.predictedNextStartDate ? predictionLabel : '数据积累中' }}</strong></article></div>
        <div class="calendar-layout">
          <div class="calendar-main">
            <div class="calendar-toolbar"><button class="soft-button" @click="moveCalendar(-1)" type="button">← 上个月</button><strong>{{ calendarTitle }}</strong><button class="soft-button" @click="moveCalendar(1)" type="button">下个月 →</button><button class="text-button" @click="calendarCursor = new Date(new Date().getFullYear(),new Date().getMonth(),1); selectedCalendarDate=localTodayString()" type="button">回到今天</button></div>
            <div class="calendar-grid calendar-week"><span v-for="d in ['日','一','二','三','四','五','六']" :key="d">{{ d }}</span></div>
            <div class="calendar-grid"><button v-for="d in calendarDays" :key="d.key" type="button" class="calendar-cell" :class="{'outside-month':!d.inMonth,'is-today':d.today,'is-selected':selectedCalendarDate===d.key,'is-period':d.period,'is-predicted':d.predicted && !d.period}" @click="selectedCalendarDate=d.key"><span>{{ d.day }}</span><i v-if="d.period">经</i><i v-else-if="d.predicted">预</i></button></div>
            <div class="calendar-legend"><span><i class="legend-dot period-dot"></i>已记录经期</span><span><i class="legend-dot predict-dot"></i>预测区间</span><span><i class="legend-dot today-dot"></i>今天</span></div>
          </div>
          <aside class="calendar-detail"><p class="eyebrow">日期详情</p><h4>{{ `${selectedCalendarDate.slice(0,4)}年${selectedCalendarDate.slice(5,7)}月${selectedCalendarDate.slice(8,10)}日` }}</h4><div v-if="selectedDayInfo.period" class="detail-block"><strong>经期记录</strong><p>{{ flowLabel(selectedDayInfo.period.flowLevel) }} · {{ selectedDayInfo.period.startDate }} 至 {{ selectedDayInfo.period.endDate || '未填写结束日期' }}</p><small>{{ selectedDayInfo.period.note || '暂无备注' }}</small></div><div v-else class="detail-block"><strong>没有经期记录</strong><p>这一天没有匹配到已保存的经期日期。</p></div><div v-if="selectedDayInfo.state" class="detail-block"><strong>身心状态</strong><p>情绪：{{ moodLabel(selectedDayInfo.state.mood) }} · 腹痛：{{ selectedDayInfo.state.painLevel }}/10</p><small>睡眠 {{ selectedDayInfo.state.sleepHours }} 小时 · 运动 {{ selectedDayInfo.state.exerciseMinutes }} 分钟</small></div><div v-else class="detail-block"><strong>身心状态</strong><p>这一天没有状态记录。</p></div><a class="text-link" href="#records">添加经期记录 →</a><a class="text-link" href="#wellbeing">记录身心状态 →</a></aside>
        </div>
        <div class="calendar-prediction" v-if="analysis?.predictedNextStartDate"><span>预计下次经期开始</span><strong>{{ predictionLabel }}</strong><small>{{ predictionRangeLabel }} · {{ daysUntilPrediction >= 0 ? `约还有 ${daysUntilPrediction} 天` : '预测日期已过，请以实际记录为准' }}</small></div>
      </section>

      <section id="planner" v-show="activeSection === '#planner'" class="surface extra-page">
        <div class="section-heading"><div><p class="eyebrow">DAILY LIFE & SELF CARE</p><h3>生活计划与自我照护</h3></div><span class="section-number">07</span></div>
        <p class="page-intro">把学习、休息和日常照护放在一起管理。计划与勾选状态保存在当前浏览器，可随时调整，不会自动上传。</p>
        <div class="planner-progress"><div><strong>今日完成 {{ completedTasks }} / {{ dailyTasks.length }}</strong><span>生活计划完成情况</span></div><div class="progress-track"><i :style="{width: `${dailyTasks.length ? completedTasks / dailyTasks.length * 100 : 0}%`}"></i></div></div>
        <div class="planner-add"><input v-model="taskDraft" maxlength="60" placeholder="添加一项今天想完成的事情…" @keyup.enter="addDailyTask"/><button class="primary-button" type="button" @click="addDailyTask">添加计划</button></div>
        <div class="task-list"><article v-for="task in dailyTasks" :key="task.id" class="task-card"><label><input type="checkbox" :checked="task.done" @change="toggleTask(task)"/><span><strong :class="{ done: task.done }">{{ task.title }}</strong><small>{{ task.detail }}</small></span></label><button class="delete-button" type="button" @click="removeDailyTask(task.id)">移除</button></article></div>
        <div class="section-heading planner-subheading"><div><p class="eyebrow">GENTLE SELF CARE</p><h3>今日照护清单</h3></div><span class="tool-count">{{ Object.values(careChecks).filter(Boolean).length }} / 4 项已完成</span></div>
        <div class="care-grid">
          <label class="care-item"><input type="checkbox" v-model="careChecks.warm" @change="persistPersonalTools"/><span><strong>舒适与保暖</strong><small>根据体感选择舒适衣物或温热用品</small></span></label>
          <label class="care-item"><input type="checkbox" v-model="careChecks.rest" @change="persistPersonalTools"/><span><strong>休息与放松</strong><small>给自己安排一段不被打扰的休息时间</small></span></label>
          <label class="care-item"><input type="checkbox" v-model="careChecks.food" @change="persistPersonalTools"/><span><strong>规律饮食</strong><small>按日常需要安排餐食，不刻意节食</small></span></label>
          <label class="care-item"><input type="checkbox" v-model="careChecks.mood" @change="persistPersonalTools"/><span><strong>情绪照顾</strong><small>写下感受，或联系值得信任的人</small></span></label>
        </div>
        <label class="care-note-label">给自己的备注<textarea v-model="careNote" maxlength="500" rows="4" placeholder="今天什么让你感觉舒服？有什么想提醒明天的自己？" @input="persistPersonalTools"></textarea></label>
        <div class="notice">照护清单用于日常自我观察，不是医疗建议。如果出现剧烈、持续或明显影响学习生活的不适，请及时寻求专业医疗帮助。</div>
      </section>

      <section id="data-center" v-show="activeSection === '#data-center'" class="surface extra-page">
        <div class="section-heading"><div><p class="eyebrow">PERSONAL DATA OVERVIEW</p><h3>数据中心</h3></div><span class="section-number">08</span></div>
        <p class="page-intro">集中查看记录规模、数据更新时间与服务连接状态。可刷新数据、分别导出 CSV，或备份当前已读取的全部记录。</p>
        <div class="calendar-summary-row data-summary-grid">
          <article><span>经期记录总数</span><strong>{{ records.length }} 条</strong><small>最近一条：{{ latestRecord?.startDate || '暂无' }}</small></article>
          <article><span>身心状态记录</span><strong>{{ wellbeingRecords.length }} 条</strong><small>最近一条：{{ wellbeingRecords[0]?.recordDate || '暂无' }}</small></article>
          <article><span>生活计划</span><strong>{{ dailyTasks.length }} 项</strong><small>已完成 {{ completedTasks }} 项</small></article>
          <article><span>照护清单</span><strong>{{ Object.values(careChecks).filter(Boolean).length }} / 4</strong><small>当前浏览器本地保存</small></article>
        </div>
        <div class="data-center-block">
          <div class="section-heading"><div><p class="eyebrow">CONNECTION & SYNC</p><h3>连接与数据同步</h3></div></div>
          <div class="data-actions"><button class="primary-button" type="button" :disabled="dataHealth.loading" @click="testBackend">{{ dataHealth.loading ? '检测中…' : '检测后端 / 数据库连接' }}</button><button class="soft-button" type="button" :disabled="dataRefreshing" @click="refreshAllData">{{ dataRefreshing ? '刷新中…' : '重新读取全部数据' }}</button></div>
          <div class="notice" :class="dataHealth.ok ? 'success' : ''"><strong>连接检测：</strong>{{ dataHealth.message }}</div>
          <p v-if="dataRefreshMessage" class="notice" :class="dataRefreshError ? 'error' : 'success'">{{ dataRefreshMessage }}</p>
          <p class="data-footnote">连接检测会访问后端健康接口；重新读取会刷新经期记录、周期分析和身心状态。若后端未启动，页面会显示具体错误，不会清空已有数据。</p>
        </div>
        <div class="data-center-block">
          <div class="section-heading"><div><p class="eyebrow">EXPORT & BACKUP</p><h3>导出与备份</h3></div></div>
          <div class="data-export-grid">
            <article><strong>经期记录 CSV</strong><p>导出当前已读取的经期开始日期、结束日期、经量和备注。</p><button class="soft-button" type="button" @click="exportPeriods">导出经期 CSV</button></article>
            <article><strong>身心状态 CSV</strong><p>导出日期、疼痛、情绪、睡眠、运动和备注等记录。</p><button class="soft-button" type="button" @click="exportWellbeing">导出状态 CSV</button></article>
            <article><strong>个人数据 JSON</strong><p>将当前读取的经期和身心记录打包备份，便于留存。</p><button class="primary-button" type="button" @click="exportAllData">备份全部数据</button></article>
          </div>
          <div class="notice">备份文件不包含数据库密码或账号凭据。生活计划与照护清单存储在当前浏览器 localStorage，当前 JSON 备份仅包含后端已保存的经期和身心状态记录。</div>
        </div>
        <div class="data-center-block">
          <div class="section-heading"><div><p class="eyebrow">DATA STORAGE</p><h3>数据保存说明</h3></div></div>
          <div class="about-detail-grid">
            <article><span>经期与身心状态</span><strong>MySQL 数据库</strong><p>通过 Spring Boot REST API 保存。页面刷新后会重新从后端读取。</p></article>
            <article><span>生活计划与照护勾选</span><strong>当前浏览器</strong><p>保存在浏览器 localStorage。更换浏览器或清理网站数据可能导致本地清单丢失。</p></article>
            <article><span>导出范围</span><strong>当前已读取数据</strong><p>导出内容以页面当前成功读取的数据为准。建议定期下载备份并自行妥善保管。</p></article>
            <article><span>隐私与使用边界</span><strong>本地开发演示版</strong><p>当前没有账号登录和多用户隔离，不建议录入真实个人健康信息，也不要公开分享备份文件。</p></article>
          </div>
        </div>
      </section>

      <footer v-show="activeSection !== '#about'">
        月伴是课程设计项目，不提供医疗诊断。
        若有明显不适，请及时寻求专业医疗帮助。
      </footer>
    </main>
  </div>
</template>

<style>
.wellbeing-panel { margin-top: 24px; padding: 28px; }
.wellbeing-intro { color: #82736f; line-height: 1.8; margin: -4px 0 20px; }
.wellbeing-layout { display: grid; grid-template-columns: minmax(0, 1.15fr) minmax(260px, .85fr); gap: 28px; }
.wellbeing-form { display: grid; gap: 16px; }
.wellbeing-form label { display: grid; gap: 8px; color: #594a47; font-weight: 600; }
.wellbeing-form input:not([type=range]), .wellbeing-form select, .wellbeing-form textarea { width: 100%; border: 1px solid #eadbd7; border-radius: 10px; padding: 11px 12px; background: #fffdfc; color: #514441; font: inherit; }
.wellbeing-fields { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }
.wellbeing-fields input[type=range] { width: 100%; accent-color: #bd8589; }
.wellbeing-form label strong { color: #ad7379; }
.wellbeing-insights { background: #fbf2ef; border-radius: 14px; padding: 20px; }
.wellbeing-summary { display: grid; gap: 7px; padding-bottom: 18px; border-bottom: 1px solid #eadbd7; color: #887773; }
.wellbeing-summary strong { font-size: 30px; color: #76575a; }
.wellbeing-summary small { font-size: 14px; }
.wellbeing-insights h4, .wellbeing-history h4 { margin: 18px 0 12px; color: #624d4a; }
.wellbeing-insights ul { padding-left: 20px; margin: 0; color: #6f5c58; line-height: 1.85; }
.wellbeing-insights li { margin: 8px 0; }
.wellbeing-history { margin-top: 26px; }
@media (max-width: 760px) {
  .wellbeing-layout, .wellbeing-fields { grid-template-columns: 1fr; }
  .wellbeing-panel { padding: 18px; }
}
</style>
