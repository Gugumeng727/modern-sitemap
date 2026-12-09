<template>
  <WidgetCard v-bind="$attrs" :body-class="['!p-0']">
    <template #title>
      <div class="inline-flex w-full items-center gap-2">
        <span class="flex-1 text-base font-medium">站点地图概览</span>
        <button
          v-if="!previewMode"
          class="cursor-pointer text-xs text-gray-500 transition hover:text-gray-700"
          @click="fetchStats"
        >
          刷新
        </button>
      </div>
    </template>

    <div class="p-4">
      <!-- 小部件库预览态：不请求接口 -->
      <div v-if="previewMode" class="py-2 text-center text-sm text-gray-500">
        展示文章、页面、分类、标签的收录数量
      </div>

      <div v-else-if="error" class="py-2 text-sm text-red-500">
        加载失败：{{ error }}
      </div>

      <template v-else>
        <div class="grid grid-cols-2 gap-3 sm:grid-cols-4">
          <div
            v-for="item in items"
            :key="item.key"
            class="rounded-lg border border-gray-200 p-3"
          >
            <div class="text-lg font-semibold tabular-nums leading-tight text-gray-900">
              {{ item.value }}
            </div>
            <div class="mt-1 text-xs text-gray-500">{{ item.label }}</div>
          </div>
        </div>

        <div class="mt-3 flex items-center gap-4 text-xs">
          <a
            class="text-blue-600 hover:underline"
            :href="sitemapUrl"
            target="_blank"
            rel="noopener noreferrer"
          >
            sitemap.xml
          </a>
          <a
            class="text-blue-600 hover:underline"
            :href="robotsUrl"
            target="_blank"
            rel="noopener noreferrer"
          >
            robots.txt
          </a>
          <span class="ml-auto text-gray-400">{{ countdown }} 秒后刷新</span>
        </div>
      </template>
    </div>
  </WidgetCard>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import axios from 'axios'

const props = defineProps<{
  editMode?: boolean
  previewMode?: boolean
  config?: Record<string, unknown>
}>()

interface Stats {
  posts: number
  pages: number
  categories: number
  tags: number
}

const stats = reactive<Stats>({ posts: 0, pages: 0, categories: 0, tags: 0 })
const error = ref('')

let timer: number | undefined
let inFlight = false

const refreshSeconds = computed(() => {
  const raw = Number(props.config?.refresh_interval ?? 60)
  if (!Number.isFinite(raw) || raw < 10) {
    return 60
  }
  return Math.min(Math.floor(raw), 3600)
})
const countdown = ref(refreshSeconds.value)

const items = computed(() => [
  { key: 'posts', value: stats.posts, label: '文章' },
  { key: 'pages', value: stats.pages, label: '页面' },
  { key: 'categories', value: stats.categories, label: '分类' },
  { key: 'tags', value: stats.tags, label: '标签' },
])

const origin = computed(() =>
  typeof window !== 'undefined' && window.location ? window.location.origin : ''
)
const sitemapUrl = computed(() => `${origin.value}/sitemap.xml`)
const robotsUrl = computed(() => `${origin.value}/robots.txt`)

async function fetchStats() {
  if (inFlight || props.previewMode) {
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
    inFlight = false
  }
}

function stopTimer() {
  if (timer) {
    window.clearInterval(timer)
    timer = undefined
  }
}

function resetCountdown() {
  countdown.value = refreshSeconds.value
}

function tick() {
  countdown.value -= 1
  if (countdown.value <= 0) {
    resetCountdown()
    fetchStats()
  }
}

function startTimer() {
  stopTimer()
  if (props.previewMode) {
    return
  }
  resetCountdown()
  fetchStats()
  timer = window.setInterval(tick, 1000)
}

function handleVisibilityChange() {
  if (document.visibilityState === 'visible') {
    resetCountdown()
    fetchStats()
  }
}

onMounted(() => {
  startTimer()
  document.addEventListener('visibilitychange', handleVisibilityChange)
})

onUnmounted(() => {
  stopTimer()
  document.removeEventListener('visibilitychange', handleVisibilityChange)
})

watch(() => props.config?.refresh_interval, resetCountdown)
</script>
