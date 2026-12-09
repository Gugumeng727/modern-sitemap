<template>
  <div class="ms-console-page">
    <header class="ms-page-header">
      <h1>站点地图概览</h1>
      <p class="ms-page-desc">
        实时统计符合收录条件的内容数量。数字为 0 通常是对应开关未开启或该类型内容为 0。
      </p>
    </header>

    <StatsCard />

    <section class="ms-help">
      <h2>关于站点地图</h2>
      <ul>
        <li>sitemap.xml 供搜索引擎爬虫抓取，建议提交到 <a href="https://search.google.com/search-console" target="_blank">Google Search Console</a>、<a href="https://ziyuan.baidu.com" target="_blank">百度搜索资源平台</a> 等平台。</li>
        <li>robots.txt 由搜索引擎遵循，用于指示哪些路径可爬、哪些不爬。</li>
        <li>插件会自动在 robots.txt 末尾追加 Sitemap 声明，方便爬虫定位。</li>
      </ul>
    </section>
  </div>
</template>

<script setup lang="ts">
import StatsCard from '../components/StatsCard.vue'
</script>

<style scoped>
.ms-console-page {
  max-width: 900px;
  padding: 24px;
}
.ms-page-header {
  margin-bottom: 20px;
}
.ms-page-header h1 {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 600;
}
.ms-page-desc {
  margin: 0;
  font-size: 13px;
  color: #6b7280;
}
.ms-help {
  margin-top: 20px;
  padding: 14px 16px;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  background: #fafafa;
}
.ms-help h2 {
  margin: 0 0 8px;
  font-size: 14px;
  font-weight: 600;
}
.ms-help ul {
  margin: 0;
  padding-left: 18px;
  font-size: 13px;
  color: #4b5563;
  line-height: 1.7;
}
.ms-help a {
  color: #2563eb;
  text-decoration: none;
}
.ms-help a:hover { text-decoration: underline; }
</style>
