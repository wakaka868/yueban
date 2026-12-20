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
  getWellbeingSummary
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
  startDate: new Date().toISOString().slice(0, 10),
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


const wellbeingRecords = ref([])
const wellbeingSummary = ref(null)
const wellbeingLoading = ref(false)
const wellbeingSubmitting = ref(false)
const wellbeingError = ref('')
const wellbeingSuccess = ref('')
const wellbeingForm = reactive({
  recordDate: new Date().toISOString().slice(0, 10),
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
    wellbeingError.value = e.response?.data?.message || '暂时无法读取身心状态记录。'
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
    wellbeingError.value = e.response?.data?.message || '保存失败，请检查填写内容。'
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

// 同步左侧导航高亮
function updateActiveSection() {
  activeSection.value = window.location.hash || '#overview'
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
    error.value = e.response?.data?.message ||
      '暂时无法连接服务器，请确认后端和数据库已启动。'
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
    analysisError.value = e.response?.data?.message ||
      '暂时无法获取周期分析，请稍后重试。'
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
    error.value = e.response?.data?.message ||
      '保存失败，请稍后重试。'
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
        <a
          class="nav-item"
          :class="{ active: activeSection === '#overview' }"
          href="#overview"
        >
          <span>⌂</span> 今日概览
        </a>

        <a
          class="nav-item"
          :class="{ active: activeSection === '#analysis' }"
          href="#analysis"
        >
          <span>◷</span> 周期分析
        </a>

        <a
          class="nav-item"
          :class="{ active: activeSection === '#records' }"
          href="#records"
        >
          <span>▤</span> 经期记录
        </a>

        <a
          class="nav-item"
          :class="{ active: activeSection === '#new-record' }"
          href="#new-record"
        >
          <span>＋</span> 添加记录
        </a>
        <a
          class="nav-item"
          :class="{ active: activeSection === '#wellbeing' }"
          href="#wellbeing"
        >
          <span>♡</span> 身心状态
        </a>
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

      <section id="overview" class="welcome-panel">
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

          <a class="text-link" href="#new-record">
            记录本次经期 <span>→</span>
          </a>
        </div>

        <div class="orbital-art" aria-hidden="true">
          <div class="orbital-ring"></div>
          <div class="orbital-core">月</div>
          <span class="spark spark-one">✳</span>
          <span class="spark spark-two">✦</span>
        </div>
      </section>

      <section class="stats-row">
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

      <div
        v-if="error"
        class="notice error"
        role="alert"
      >
        {{ error }}
      </div>

      <div
        v-if="success"
        class="notice success"
        role="status"
      >
        {{ success }}
      </div>

      <!-- 周期智能分析 -->
      <section
        id="analysis"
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

            <p class="analysis-message">
              {{ analysis.message }}
            </p>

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
              href="#new-record"
              class="text-link"
            >
              去添加记录 →
            </a>
          </div>
        </div>
      </section>

      <section class="content-grid">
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

          <div
            v-else
            class="record-list"
          >
            <div
              v-for="record in records"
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

              <button
                class="delete-button"
                type="button"
                aria-label="删除记录"
                @click="deleteRecord(record.id)"
              >
                删除
              </button>
            </div>
          </div>
        </article>
      </section>


      <section id="wellbeing" class="surface wellbeing-panel">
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
          <h4>近期状态</h4>
          <p v-if="wellbeingLoading" class="state-message">正在读取记录…</p>
          <p v-else-if="!wellbeingRecords.length" class="empty-state">还没有身心状态记录。</p>
          <div v-else class="record-list">
            <div v-for="item in wellbeingRecords" :key="item.id" class="record-item">
              <div class="record-date"><strong>{{ item.recordDate }}</strong><span>{{ moodLabel(item.mood) }}</span></div>
              <div class="record-detail">
                <strong>腹痛 {{ item.painLevel }}/10 · 头痛 {{ item.headacheLevel }}/10 · 疲劳 {{ item.fatigueLevel }}/10</strong>
                <p>睡眠 {{ item.sleepHours }} 小时 · 运动 {{ item.exerciseMinutes }} 分钟</p>
                <small>{{ item.note || '暂无备注' }}</small>
              </div>
              <button class="delete-button" type="button" @click="deleteWellbeing(item.id)">删除</button>
            </div>
          </div>
        </div>
      </section>

      <footer>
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
