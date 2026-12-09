<template>
  <section class="modern-stats">
    <header class="ms-header">
      <div class="ms-title">
        <span class="ms-dot"></span>
        站点地图概览
      </div>
      <button
        v-if="!loading"
        class="ms-refresh"
        :class="{ 'is-spinning': spinning }"
        @click="handleRefresh"
        title="刷新统计"
      >
        ↻ 刷新
      </button>
    </header>

    <!-- 加载骨架 -->
    <div v-if="loading" class="ms-skeleton">
      <div v-for="i in 4" :key="i" class="ms-skel-item">
        <div class="ms-skel-bar"></div>
        <div class="ms-skel-line"></div>
      </div>
    </div>

    <!-- 错误 -->
    <div v-else-if="error" class="ms-error">
      <span class="ms-error-icon">⚠</span>
      加载统计失败：{{ error }}
    </div>

    <template v-else>
      <!-- 统计卡片区 -->
      <div class="ms-grid">
        <article
          v-for="item in statItems"
          :key="item.key"
          class="ms-card"
          :style="{ '--ms-accent': item.color }"
        >
          <div class="ms-card-accent"></div>
          <div class="ms-card-body">
            <div class="ms-card-icon">{{ item.icon }}</div>
            <div class="ms-card-meta">
              <div class="ms-card-value">{{ item.value }}</div>
              <div class="ms-card-label">{{ item.label }}</div>
            </div>
          </div>
        </article>
      </div>

      <!-- 链接区 + 开关联动 -->
      <div class="ms-footer">
        <div class="ms-links">
          <a
            class="ms-link"
            :href="sitemapUrl"
            target="_blank"
            rel="noopener noreferrer"
            title="在新窗口打开 sitemap.xml"
          >
            <span class="ms-link-ico">🗺</span>
            <span class="ms-link-text">
              <span class="ms-link-name">sitemap.xml</span>
              <span class="ms-link-sub">{{ sitemapUrl }}</span>
            </span>
          </a>
          <a
            class="ms-link"
            :href="robotsUrl"
            target="_blank"
            rel="noopener noreferrer"
            title="在新窗口打开 robots.txt"
          >
            <span class="ms-link-ico">🤖</span>
            <span class="ms-link-text">
              <span class="ms-link-name">robots.txt</span>
              <span class="ms-link-sub">{{ robotsUrl }}</span>
            </span>
          </a>
        </div>
        <p class="ms-note">
          统计口径：已发布、公开、未删除且被对应开关收录的内容数量 · {{ countdown }} 秒后自动刷新
        </p>
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import axios from 'axios'

defineProps<{ modelValue?: unknown }>()

interface Stats {
  posts: number
  pages: number
  categories: number
  tags: number
}

const stats = reactive<Stats>({ posts: 0, pages: 0, categories: 0, tags: 0 })
const loading = ref(true)
const error = ref('')
const spinning = ref(false)

let ticker: number | undefined
let inFlight = false

const AUTO_REFRESH_SECONDS = 60
const countdown = ref(AUTO_REFRESH_SECONDS)

const statItems = computed(() => [
  { key: 'posts', value: stats.posts, label: '文章', icon: '📝', color: '#6366f1' },
  { key: 'pages', value: stats.pages, label: '独立页面', icon: '🪧', color: '#06b6d4' },
  { key: 'categories', value: stats.categories, label: '分类', icon: '📂', color: '#f59e0b' },
  { key: 'tags', value: stats.tags, label: '标签', icon: '🏷', color: '#ec4899' },
])

// 自动从浏览器 origin 推断 sitemap / robots 完整 URL
const origin = computed(() => {
  if (typeof window !== 'undefined' && window.location?.origin) {
    return window.location.origin
  }
  return ''
})
const sitemapUrl = computed(() => `${origin.value}/sitemap.xml`)
const robotsUrl = computed(() => `${origin.value}/robots.txt`)

async function fetchStats() {
  if (inFlight) {
    return
  }
  inFlight = true
  error.value = ''
  try {
    const { data } = await axios.get<Stats>('/apis/modern-sitemap.halo.run/v1alpha1/stats')
    stats.posts = data.posts ?? 0
    stats.pages = data.pages ?? 0
    stats.categories = data.categories ?? 0
    stats.tags = data.tags ?? 0
  } catch (e) {
    error.value = (e as Error).message ?? '未知错误'
  } finally {
    loading.value = false
    spinning.value = false
    inFlight = false
  }
}

function resetCountdown() {
  countdown.value = AUTO_REFRESH_SECONDS
}

function handleRefresh() {
  spinning.value = true
  resetCountdown()
  fetchStats()
}

function tick() {
  countdown.value -= 1
  if (countdown.value <= 0) {
    resetCountdown()
    fetchStats()
  }
}

function handleVisibilityChange() {
  if (document.visibilityState === 'visible') {
    resetCountdown()
    fetchStats()
  }
}

onMounted(() => {
  fetchStats()
  ticker = window.setInterval(tick, 1000)
  document.addEventListener('visibilitychange', handleVisibilityChange)
})

onUnmounted(() => {
  if (ticker) {
    window.clearInterval(ticker)
    ticker = undefined
  }
  document.removeEventListener('visibilitychange', handleVisibilityChange)
})
</script>

<style scoped>
.modern-stats {
  --ms-radius: 10px;
  --ms-border: 1px solid var(--vp-divider-color, #e5e7eb);
  --ms-bg: var(--vp-bg-color, #ffffff);
  --ms-surface: var(--vp-card-bg, #fafafa);
  --ms-text: var(--vp-text-color-1, #1f2937);
  --ms-text-sub: var(--vp-text-color-3, #6b7280);
  --ms-brand: var(--vp-c-brand-1, #2563eb);

  padding: 18px 20px;
  border-radius: var(--ms-radius);
  background: linear-gradient(180deg, var(--ms-bg) 0%, var(--ms-surface) 100%);
  border: var(--ms-border);
  margin-bottom: 14px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.03);
}

/* Header */
.ms-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}
.ms-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  color: var(--ms-text);
}
.ms-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--ms-brand);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--ms-brand) 18%, transparent);
}
.ms-refresh {
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 999px;
  border: var(--ms-border);
  background: transparent;
  color: var(--ms-text-sub);
  cursor: pointer;
  transition: all 0.2s ease;
}
.ms-refresh:hover {
  color: var(--ms-brand);
  border-color: var(--ms-brand);
  background: color-mix(in srgb, var(--ms-brand) 8%, transparent);
}
.ms-refresh.is-spinning {
  animation: ms-spin 0.8s linear infinite;
}
@keyframes ms-spin {
  to { transform: rotate(360deg); }
}

/* Skeleton */
.ms-skeleton {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}
.ms-skel-item {
  padding: 14px 12px;
  border: var(--ms-border);
  border-radius: 8px;
  background: #fff;
}
.ms-skel-bar {
  width: 40%;
  height: 14px;
  border-radius: 4px;
  background: linear-gradient(90deg, #eee 25%, #f5f5f5 50%, #eee 75%);
  background-size: 200% 100%;
  animation: ms-shimmer 1.4s infinite;
  margin-bottom: 10px;
}
.ms-skel-line {
  width: 70%;
  height: 10px;
  border-radius: 4px;
  background: linear-gradient(90deg, #eee 25%, #f5f5f5 50%, #eee 75%);
  background-size: 200% 100%;
  animation: ms-shimmer 1.4s infinite;
}
@keyframes ms-shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

/* Error */
.ms-error {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px;
  border-radius: 8px;
  background: #fef2f2;
  color: #b91c1c;
  font-size: 13px;
  border: 1px solid #fecaca;
}
.ms-error-icon { font-size: 16px; }

/* Grid */
.ms-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}
@media (max-width: 640px) {
  .ms-grid { grid-template-columns: repeat(2, 1fr); }
}

/* Stat card */
.ms-card {
  position: relative;
  border: var(--ms-border);
  border-radius: 10px;
  background: #fff;
  overflow: hidden;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}
.ms-card:hover {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06);
}
.ms-card-accent {
  height: 3px;
  background: var(--ms-accent, var(--ms-brand));
}
.ms-card-body {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 14px 16px;
}
.ms-card-icon {
  font-size: 22px;
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  background: color-mix(in srgb, var(--ms-accent, var(--ms-brand)) 12%, transparent);
  flex-shrink: 0;
}
.ms-card-value {
  font-size: 22px;
  font-weight: 700;
  line-height: 1;
  color: var(--ms-text);
  font-variant-numeric: tabular-nums;
}
.ms-card-label {
  font-size: 12px;
  color: var(--ms-text-sub);
  margin-top: 4px;
}

/* Footer / Links */
.ms-footer {
  margin-top: 14px;
  padding-top: 14px;
  border-top: var(--ms-border);
}
.ms-links {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  margin-bottom: 10px;
}
@media (max-width: 640px) {
  .ms-links { grid-template-columns: 1fr; }
}
.ms-link {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #fff;
  border: var(--ms-border);
  text-decoration: none;
  color: inherit;
  transition: all 0.18s ease;
}
.ms-link:hover {
  border-color: var(--ms-brand);
  background: color-mix(in srgb, var(--ms-brand) 4%, #fff);
  text-decoration: none;
}
.ms-link-ico {
  font-size: 18px;
  width: 28px;
  text-align: center;
}
.ms-link-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.ms-link-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--ms-text);
}
.ms-link-sub {
  font-size: 11px;
  color: var(--ms-text-sub);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ms-link:hover .ms-link-name { color: var(--ms-brand); }

.ms-note {
  font-size: 11px;
  color: var(--ms-text-sub);
  text-align: center;
  margin: 0;
}
</style>
