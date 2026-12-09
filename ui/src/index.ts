import { definePlugin } from '@halo-dev/ui-shared'
import { markRaw } from 'vue'
import { IconList } from '@halo-dev/components'
import OverviewPage from './views/OverviewPage.vue'
import StatisticsTab from './views/StatisticsTab.vue'
import DashboardWidget from './components/DashboardWidget.vue'

export default definePlugin({
  components: {},
  routes: [
    {
      parentName: 'Root',
      route: {
        path: '/modern-sitemap/overview',
        name: 'ModernSitemapOverview',
        component: OverviewPage,
        meta: {
          title: '站点地图概览',
          searchable: true,
          permissions: ['plugin:modern-sitemap:view'],
          menu: {
            name: '站点地图概览',
            group: 'tool',
            icon: markRaw(IconList),
            priority: 40,
          },
        },
      },
    },
  ],
  extensionPoints: {
    // 插件详情页新增「统计概览」标签页
    'plugin:self:tabs:create': () => [
      {
        id: 'stats-overview',
        label: '统计概览',
        component: markRaw(StatisticsTab),
        permissions: ['plugin:modern-sitemap:view'],
      },
    ],
    // 仪表盘小部件
    'console:dashboard:widgets:create': () => [
      {
        id: 'modern-sitemap-stats',
        component: markRaw(DashboardWidget),
        group: '站点地图',
        configFormKitSchema: [
          {
            $formkit: 'number',
            name: 'refresh_interval',
            label: '自动刷新间隔（秒）',
            help: '最小 10 秒，最大 3600 秒',
            min: 10,
            max: 3600,
            step: 10,
            value: 60,
          },
        ],
        defaultConfig: {
          refresh_interval: 60,
        },
        permissions: ['plugin:modern-sitemap:view'],
        defaultSize: {
          w: 6,
          h: 6,
          minW: 4,
          minH: 4,
          maxW: 12,
          maxH: 10,
        },
      },
    ],
  },
})
