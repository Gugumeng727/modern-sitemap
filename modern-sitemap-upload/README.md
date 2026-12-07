# Modern Sitemap

一个为 Halo 站点生成标准 `sitemap.xml` 与 `robots.txt` 的插件，支持细粒度控制各类内容的收录。

## 功能特性

- 生成符合 sitemaps.org 协议的 `sitemap.xml`，自动输出 `<loc>`、`<lastmod>`、`<priority>`。
- 独立开关控制是否收录：**首页、文章、独立页面、分类、标签**。
- 首页始终排在 sitemap 第一条，其余链接按修改时间升序排列（越新越靠后）。
- 链接优先级：首页 `1.0`，文章/页面 `0.8`，分类/标签 `0.5`。
- 生成 `robots.txt`，支持「启用自定义规则」开关和自定义规则文本，默认值：
  ```
  User-agent: *
  Allow: /
  Disallow: /console
  ```
- 响应式实现，不阻塞 Halo 主线程。

## 环境要求

- Halo `>= 2.27.0`

## 安装

1. 在 Halo 后台「插件」页面上传本插件的 JAR 包，或从应用市场安装。
2. 启用插件。
3. 访问 `https://你的站点/sitemap.xml` 与 `https://你的站点/robots.txt` 验证输出。

## 配置

在插件设置页中按需调整：

| 配置项 | 说明 | 默认值 |
| --- | --- | --- |
| 收录首页 | 是否将站点首页作为第一条链接加入 sitemap.xml | 开启 |
| 收录文章 | 是否收录已发布且公开的文章 | 开启 |
| 收录页面 | 是否收录已发布且公开的独立页面 | 开启 |
| 收录分类 | 是否收录未删除且具有固定链接的分类 | 开启 |
| 收录标签 | 是否收录未删除且具有固定链接的标签 | 开启 |
| 启用自定义规则 | 是否使用下方自定义的 robots.txt 规则 | 启用 |
| 规则 | robots.txt 的文本内容 | `User-agent: *` / `Allow: /` / `Disallow: /console` |

关闭「启用自定义规则」后，插件会输出最简回退规则：
```
User-agent: *
Allow: /
```

## 输出示例

`sitemap.xml`：
```xml
<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
  <url>
    <loc>https://example.com/</loc>
    <lastmod>2026-12-08T01:02:03Z</lastmod>
    <priority>1.0</priority>
  </url>
  <url>
    <loc>https://example.com/archives/hello</loc>
    <lastmod>2026-12-01T00:00:00Z</lastmod>
    <priority>0.8</priority>
  </url>
</urlset>
```

`robots.txt`：
```
User-agent: *
Allow: /
Disallow: /console
```

## 升级与卸载

- 升级：在插件管理页面上传新版本 JAR 并确认即可，配置项会自动保留。
- 卸载：禁用并删除插件后，`/sitemap.xml` 与 `/robots.txt` 将不再由本插件提供。

## 开发与构建

```bash
# 本地启动 Halo 开发环境
./gradlew haloServer

# 构建 JAR
./gradlew build
```

构建产物位于 `build/libs/plugin-modern-sitemap-<version>.jar`。

## 许可证

[GPL-3.0](./LICENSE) © Modern Sitemap
