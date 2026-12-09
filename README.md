# Modern Sitemap

一个为 Halo 站点生成标准 `sitemap.xml` 与 `robots.txt` 的插件，支持细粒度控制各类内容的收录。

## 功能特性

- 生成符合 sitemaps.org 协议的 `sitemap.xml`，自动输出 `<loc>`、`<lastmod>`、`<priority>`。
- 独立开关控制是否收录：**首页、文章、独立页面、分类、标签**。
- 每类内容的优先级**独立可配**（0.0 ~ 1.0，步长 0.1），默认：首页 `1.0`、文章/页面 `0.8`、分类/标签 `0.5`。
- 首页始终排在 sitemap 第一条，其余链接按修改时间升序排列（越新越靠后）。
- 自动去重（相同 permalink 只保留一条）。
- 生成 `robots.txt`，支持「启用自定义规则」开关和自定义规则文本，默认值：
  ```
  User-agent: *
  Allow: /
  Disallow: /console
  ```
- 自动在 `robots.txt` 末尾追加 `Sitemap:` 声明，若用户规则中已存在则不重复添加。
- 设置页提供「统计概览」标签，展示符合收录条件的文章/页面/分类/标签数量；Console 仪表盘可添加同款统计部件（默认 60 秒自动刷新，间隔可配置）。
- 细粒度权限：统计接口接入 Halo RBAC（权限项 `plugin:modern-sitemap:view`），未授权账号无法读取。
- `sitemap.xml` 输出带 5 分钟缓存，设置变更时立即失效，避免爬虫高频请求反复查询数据库。
- 响应式实现，不阻塞 Halo 主线程。

## 与官方 Sitemap 插件的差异

Halo 核心也内置了基础的 sitemap 能力。**Modern Sitemap** 定位为独立增强插件，而非官方功能的重复实现，主要差异如下：

| 能力 | 官方内置 Sitemap | Modern Sitemap |
| --- | --- | --- |
| 独立开关控制各内容类型 | ❌ | ✅ 首页/文章/页面/分类/标签 五档独立开关 |
| 优先级 `<priority>` 输出 | ❌ | ✅ 输出，且**每类可独立配置** |
| 首页固定第一条排序 | ❌ | ✅ 首页置顶，其余按时间升序 |
| robots.txt 自定义规则 | ❌ | ✅ 提供开关和可编辑规则文本 |
| robots.txt 自动追加 Sitemap 声明 | ❌ | ✅ 自动追加，且智能去重 |
| 设置页统计面板 / 仪表盘部件 | ❌ | ✅ 内容数量实时统计（可配置刷新间隔） |
| 细粒度权限控制 | ❌ | ✅ `plugin:modern-sitemap:view` 权限项，接入 Halo RBAC |
| 去重与隐藏内容过滤 | ✅ | ✅ 额外支持 deleted/visibility 判定 |
| 插件包名空间 | `run.halo.*`（官方保留） | `io.github.gugumeng727.*`（独立第三方） |
| 维护者 | Halo 核心团队 | 独立开发者 |

## 仓库与基础版本

- 源码仓库：<https://github.com/Gugumeng727/modern-sitemap>
- 基础版本：基于 Halo 官方插件开发模板（Halo `2.27.0` API）构建，包名为开发者自有命名空间 `io.github.gugumeng727.modernsitemap`。
- 与官方插件的关系：本插件为独立的第三方实现，未修改或复制官方 Sitemap 插件的源代码。

## 为什么需要独立上架

官方 Sitemap 插件聚焦于基础的 `sitemap.xml` 与 `robots.txt` 输出。本插件在基础能力之上提供了需要扩展配置模型与 Console UI 才能实现的功能：

1. **分类型独立收录开关与优先级配置**（5 类内容各自独立），官方插件未提供该配置模型；
2. **设置页统计面板与仪表盘部件**，需要额外的 Console 路由与仪表盘扩展点；
3. **robots.txt 自动追加 Sitemap 声明**与细粒度 RBAC 权限项。

这些能力若合并进官方插件，会显著增加其配置与 UI 维护成本，而官方插件目前并未计划支持；因此以独立插件形式提供，同时通过上游 Issue/PR 持续反馈其中可合并的通用改进。

## 上游贡献记录

- 功能建议 Issue：（提交后在此补充链接，例如 `https://github.com/<官方仓库>/issues/<编号>`）
- 相关 PR：（如有，提交后在此补充链接）

## 维护计划

- **版本跟进**：跟随 Halo 主版本升级，新版本发布后两周内完成兼容性验证；最低支持版本 Halo `2.27.0`。
- **问题响应**：Issue 在 7 天内给出初步响应；影响正常使用的缺陷优先修复并尽快发布补丁版本。
- **功能迭代**：按 Issue 反馈评估需求，合并后进入下一个版本；保持向后兼容，不破坏已有配置项名称。
- **质量保障**：持续维护单元测试覆盖（sitemap 生成、robots 输出、统计接口、权限校验），CI 全绿后才发布新版本。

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
| 首页优先级 | 首页在 sitemap 中的 priority 值（0.0 ~ 1.0） | `1.0` |
| 收录文章 | 是否收录已发布且公开的文章 | 开启 |
| 文章优先级 | 文章条目 priority 值 | `0.8` |
| 收录页面 | 是否收录已发布且公开的独立页面 | 开启 |
| 页面优先级 | 页面条目 priority 值 | `0.8` |
| 收录分类 | 是否收录未删除且具有固定链接的分类 | 开启 |
| 分类优先级 | 分类条目 priority 值 | `0.5` |
| 收录标签 | 是否收录未删除且具有固定链接的标签 | 开启 |
| 标签优先级 | 标签条目 priority 值 | `0.5` |
| 启用自定义规则 | 是否使用下方自定义的 robots.txt 规则 | 启用 |
| 规则 | robots.txt 的文本内容 | `User-agent: *` / `Allow: /` / `Disallow: /console` |

优先级数值会被自动 clamp 到 `[0.0, 1.0]` 区间并保留一位小数。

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
