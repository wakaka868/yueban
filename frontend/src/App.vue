<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { addRecord, getRecords, getSummary, removeRecord } from './api'

const records = ref([])
const recordCount = ref(0)
const loading = ref(true)
const submitting = ref(false)
const error = ref('')
const success = ref('')
const form = reactive({
  startDate: new Date().toISOString().slice(0, 10),
  endDate: '',
  flowLevel: 'MEDIUM',
  note: ''
})

const latestRecord = computed(() => records.value[0] || null)
const flowLabel = (value) => ({ LIGHT: '较少', MEDIUM: '适中', HEAVY: '较多' }[value] || '未填写')
const dateLabel = (value) => value ? value.replaceAll('-', '.') : '未结束'

async function loadData() {
  loading.value = true
  error.value = ''
  try {
    const [recordRes, summaryRes] = await Promise.all([getRecords(), getSummary()])
    records.value = recordRes.data
    recordCount.value = summaryRes.data.recordCount
  } catch (e) {
    error.value = e.response?.data?.message || '暂时无法连接服务器，请确认后端和数据库已启动。'
  } finally {
    loading.value = false
  }
}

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
    await loadData()
  } catch (e) {
    error.value = e.response?.data?.message || '保存失败，请稍后重试。'
  } finally {
    submitting.value = false
  }
}

async function deleteRecord(id) {
  if (!window.confirm('确定删除这条记录吗？')) return
  error.value = ''
  try {
    await removeRecord(id)
    success.value = '记录已删除。'
    await loadData()
  } catch (e) {
    error.value = e.response?.data?.message || '删除失败，请稍后重试。'
  }
}

onMounted(loadData)
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar">
      <div class="brand"><span class="brand-mark">月</span><span>月伴</span></div>
      <p class="side-caption">经期与日常健康记录</p>
      <nav>
        <a class="nav-item active" href="#overview"><span>⌂</span> 今日概览</a>
        <a class="nav-item" href="#records"><span>▤</span> 经期记录</a>
        <a class="nav-item" href="#new-record"><span>＋</span> 添加记录</a>
      </nav>
      <div class="privacy-note">
        <span class="privacy-dot"></span>
        <div><strong>隐私提示</strong><p>当前为本地开发版，请勿录入真实健康信息。</p></div>
      </div>
      <div class="side-bottom">月伴 · 关照每一个日常</div>
    </aside>

    <main class="main-content">
      <header class="topbar">
        <div><p class="eyebrow">个人健康空间</p><h1>你好，欢迎回来</h1></div>
        <div class="today">{{ new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' }) }}</div>
      </header>

      <section id="overview" class="welcome-panel">
        <div>
          <p class="panel-kicker">温柔记录，了解自己的节奏</p>
          <h2>身体的变化，<br />值得被认真看见。</h2>
          <p class="panel-copy">从一次简单记录开始，慢慢建立属于自己的健康档案。</p>
          <a class="text-link" href="#new-record">记录本次经期 <span>→</span></a>
        </div>
        <div class="orbital-art" aria-hidden="true"><div class="orbital-ring"></div><div class="orbital-core">月</div><span class="spark spark-one">✳</span><span class="spark spark-two">✦</span></div>
      </section>

      <section class="stats-row">
        <article class="stat-card"><p>累计记录</p><strong>{{ recordCount }}</strong><span>次经期记录</span></article>
        <article class="stat-card"><p>最近一次开始</p><strong class="date-stat">{{ latestRecord ? latestRecord.startDate.replaceAll('-', '.') : '—' }}</strong><span>以实际记录为准</span></article>
        <article class="stat-card"><p>最近一次经量</p><strong class="date-stat">{{ latestRecord ? flowLabel(latestRecord.flowLevel) : '—' }}</strong><span>来自你的记录</span></article>
      </section>

      <div v-if="error" class="notice error" role="alert">{{ error }}</div>
      <div v-if="success" class="notice success" role="status">{{ success }}</div>

      <section class="content-grid">
        <article id="new-record" class="surface form-panel">
          <div class="section-heading"><div><p class="eyebrow">新增一条记录</p><h3>记录经期</h3></div><span class="section-number">01</span></div>
          <form @submit.prevent="submitRecord">
            <label>开始日期 <input v-model="form.startDate" type="date" required /></label>
            <label>结束日期 <span class="optional">选填</span><input v-model="form.endDate" type="date" :min="form.startDate" /></label>
            <label>经量</label>
            <div class="choice-row">
              <button type="button" :class="{ chosen: form.flowLevel === 'LIGHT' }" @click="form.flowLevel = 'LIGHT'">较少</button>
              <button type="button" :class="{ chosen: form.flowLevel === 'MEDIUM' }" @click="form.flowLevel = 'MEDIUM'">适中</button>
              <button type="button" :class="{ chosen: form.flowLevel === 'HEAVY' }" @click="form.flowLevel = 'HEAVY'">较多</button>
            </div>
            <label>备注 <span class="optional">选填</span><textarea v-model="form.note" maxlength="500" rows="3" placeholder="例如：身体感受、需要留意的事情……"></textarea></label>
            <button class="primary-button" type="submit" :disabled="submitting">{{ submitting ? '正在保存…' : '保存记录' }}</button>
          </form>
        </article>

        <article id="records" class="surface records-panel">
          <div class="section-heading"><div><p class="eyebrow">你的个人档案</p><h3>近期记录</h3></div><span class="section-number">02</span></div>
          <div v-if="loading" class="state-message">正在读取记录…</div>
          <div v-else-if="records.length === 0" class="empty-state"><div class="empty-icon">日</div><strong>还没有经期记录</strong><p>添加第一条记录，开始建立自己的周期档案。</p></div>
          <div v-else class="record-list">
            <div v-for="record in records" :key="record.id" class="record-item">
              <div class="record-date"><strong>{{ record.startDate.replaceAll('-', '.') }}</strong><span>开始日期</span></div>
              <div class="record-detail"><strong>{{ flowLabel(record.flowLevel) }} · {{ record.endDate ? '已填写结束日期' : '进行中 / 未填写结束日期' }}</strong><p>{{ record.note || '暂无备注' }}</p><small>{{ dateLabel(record.endDate) }}</small></div>
              <button class="delete-button" type="button" aria-label="删除记录" @click="deleteRecord(record.id)">删除</button>
            </div>
          </div>
        </article>
      </section>
      <footer>月伴是课程设计项目，不提供医疗诊断。若有明显不适，请及时寻求专业医疗帮助。</footer>
    </main>
  </div>
</template>
