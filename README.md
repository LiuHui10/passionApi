# passionApi · 接口工作台

一个面向 **Spring MVC / JAX-RS** 项目的 IntelliJ IDEA 接口工作台。独立实现、独立视觉体系，不包含任何第三方插件的代码、图标或品牌资源。

![status](https://img.shields.io/badge/IDEA-2024.3%2B-2ee6c5) ![kotlin](https://img.shields.io/badge/Kotlin-2.0-38bdf8)

---

## 核心变化

- **插件更名**：RestPilot → **passionApi**，包名 `com.passionapi`，插件 ID `com.passionapi.idea`。
- **项目级数据目录**：所有接口、参数、设置、历史统一保存在项目根目录的 `.passionApi/` 下，随项目独立保存。
- **首次扫描落盘 + 增量补充**：第一次扫描写入 `apis.json`；之后打开工具窗口只扫描上次扫描后修改过的 Java 文件，把新接口追加进去，不再全量重扫、重渲染。
- **参数记忆**：每个接口最后填写的 Path / Query / Form / Header / 自定义参数 / Body / URL 自动写入 `params.json`，重启 IDE 后原样恢复。
- **设置随项目**：环境、Base URL、全局请求头、变量、常用参数写入 `settings.json`，不再放 `.idea`。
- **代码行按钮**：接口方法左侧渲染 passionApi 行标记按钮，点击直接打开插件并定位该接口；悬停显示简短中文提示。
- **源码互跳**：插件内「定位源码」按钮跳到接口代码，代码按钮回到插件测试页。
- **设置中心**：卡片式分组、数据目录状态、一键打开目录、一键把 `.passionApi` 写入 `.gitignore`。
- **中文提示**：所有主要按钮都有简短中文 `title` 悬浮提示。

## 数据目录

```
<项目根>/.passionApi/
├── apis.json        # 接口缓存（首次扫描 + 增量合并）
├── params.json      # 每个接口的参数 / Body / URL 草稿
├── settings.json    # 当前项目自己的环境与设置
├── history.json     # 最近 40 条请求记录
└── exports/         # 导出的 Markdown / HTML / OpenAPI
```

`.passionApi` 整个目录可以被 `.gitignore` 忽略；插件设置页、顶栏盾牌按钮、`Tools` 菜单都提供一键写入。

## 功能

| 模块 | 能力 |
| --- | --- |
| 接口扫描 | 识别 `@RestController` / `@Controller` + `@RequestMapping`、`@GetMapping`、`@PostMapping`、`@PutMapping`、`@DeleteMapping`、`@PatchMapping`；同时支持 JAX-RS `@Path` / `@GET` / `@POST` 等注解；按模块 / Controller 分组，支持搜索与 HTTP 方法筛选 |
| 增量扫描 | 以 `apis.json` 中的 `lastScanAt` 为界，只解析上次扫描后修改过的 Java 文件；新接口追加，已有接口同步元数据，用户参数不丢 |
| 入参生成 | 自动解析 `@PathVariable`、`@RequestParam`、`@RequestHeader`、`@CookieValue`、`@RequestBody`、`@RequestPart`、`@ModelAttribute`；复杂 DTO 递归展开为 JSON，支持嵌套对象、集合、枚举、时间类型、`Pageable` |
| 注释联动 | 读取 Javadoc `@param`、字段 Javadoc、`@ApiModelProperty`、`@Schema`、`@Parameter`、`@Operation`、`@ApiOperation`，把说明显示在参数面板和导出的文档里 |
| Body 示例 | 同时生成「纯净 JSON」和「带 `//` 注释的 JSON」，一键切换、格式化、复制；发送时自动剥离注释 |
| 全局请求头 | 按环境维护 Base URL 与全局 Header，可临时开关；支持 `{{variable}}` 环境变量替换 |
| IDE 内调试 | 直接发送 GET/POST/PUT/DELETE/PATCH/HEAD/OPTIONS，展示状态码、耗时、大小、响应头、格式化响应体 |
| 源码互跳 | 行标记按钮 → 插件接口；插件「定位源码」→ 方法定义 |
| 文档导出 | 一键生成 Markdown、独立 HTML 文档、OpenAPI 3.0 JSON，输出到 `.passionApi/exports`（可配置） |
| 版本库集成 | 把整个 `.passionApi` 目录幂等写入 `.gitignore`；自动清理旧版 RestPilot / possionPost 规则 |
| 界面 | JCEF 渲染的现代卡片式界面，深色 / 浅色自动跟随 IDE，方法色标、渐变、过渡动画、Toast 通知 |

---

## 环境要求

- IntelliJ IDEA **2024.3+**（Community / Ultimate 均可）
- 插件运行时使用 IDE 内置 JBR 21，无需单独安装 JDK
- 项目源码为 Java（Kotlin 源码扫描暂未纳入）
- JCEF 可用（IDEA 默认开启；若关闭可在 Registry 中打开 `ide.browser.jcef.enabled`）

---

## 构建

工程使用 **IntelliJ Platform Gradle Plugin 2.x**，默认以本机已安装的 IDEA 作为编译目标，不需要再下载一份 IDE。

```kotlin
dependencies {
    intellijPlatform {
        local("D:\\work\\java\\IntelliJ IDEA 2024.3.5")   // 改成你的 IDEA 安装目录
        bundledPlugin("com.intellij.java")
    }
    // local 模式下 Java PSI 不会自动进入 compileClasspath，需要显式补上
    compileOnly(files("D:\\work\\java\\IntelliJ IDEA 2024.3.5\\plugins\\java\\lib\\java-impl.jar"))
}
```

Windows 构建命令：

```powershell
$env:JAVA_HOME='D:\work\java\IntelliJ IDEA 2024.3.5\jbr'
& 'D:\work\ideaPush\.tools\gradle-8.10.2\bin\gradle.bat' `
  -p 'D:\work\ideaPush\passionApi' buildPlugin --offline --no-daemon --console=plain
```

产物：

```
build/distributions/passionApi-1.0.0.zip
```

如果希望改成在线依赖（不依赖本机 IDE），把 `local(...)` 与 `compileOnly(files(...))` 换成：

```kotlin
dependencies {
    intellijPlatform {
        intellijIdeaUltimate("2024.3.5")
        bundledPlugin("com.intellij.java")
    }
}
```

然后 `gradle buildPlugin` 会从 JetBrains 仓库下载对应 IDE 依赖。

---

## 安装

1. 如已安装旧版 RestPilot，先在 `Settings → Plugins` 中卸载并重启。
2. `Settings → Plugins → ⚙ → Install Plugin from Disk…`
3. 选择 `build/distributions/passionApi-1.0.0.zip`
4. 重启 IDE
5. 右侧工具栏出现 **passionApi**；也可以在 `Tools → 打开 passionApi 接口工作台`

> 兼容区间在 `plugin.xml` 中声明为 `243 ~ 253.*`，即 2024.3 到 2025.3。

---

## 使用

### 1. 第一次扫描

打开工具窗口后，如果 `.passionApi/apis.json` 不存在，会自动全量扫描一次并写入项目根目录的 `.passionApi/`。

### 2. 之后打开

- 先直接读取 `.passionApi/apis.json` 渲染接口列表，不再等待扫描
- 后台按文件修改时间做增量扫描，只把新接口追加到列表，已在列表里的接口不会重新铺一遍
- 新追加的接口在树里带一个「新」标记

手动点右上角 **扫描** 会做一次全量核对，仍然只增量写法：新增接口追加、已有接口同步元数据、参数草稿不动。

### 3. 参数与 Body

- 路径参数自动填好示例值，输入后 URL 实时更新
- Query 参数带开关，可选参数默认不参与请求
- Header 参数自动合并全局 Header，并标记「全局 / 接口」来源
- `@RequestBody` 的 DTO 会递归生成 JSON；「带注释」模式会把字段说明写在 `//` 后面
- 所有参数改动自动写入 `.passionApi/params.json`，切换接口、重启 IDE 都不丢

### 4. 源码互跳

- 接口方法左侧的 passionApi 按钮：点击打开工具窗口并选中该接口，悬停提示「在 passionApi 中测试该接口」
- 插件标题行的 **定位源码**：跳到该接口的 Java 方法
- 接口列表行尾的代码图标：在编辑器打开对应源码

### 5. 环境与全局请求头

打开右上角设置（齿轮）：

- 新增 / 删除环境，每个环境有独立 Base URL 与全局 Header
- 变量形如 `{{token}}`，可在 URL、Header、Body 中使用
- 支持自定义超时、忽略自签名证书、是否扫描测试源码
- 设置保存到 `.passionApi/settings.json`，一个项目一份

### 6. 发送与响应

- 点 **发送** 或 `Ctrl + Enter`
- 响应区展示状态码、耗时、大小、响应头和格式化后的 Body
- 失败时展示错误信息，可一键重试
- 最近 40 条请求写入 `.passionApi/history.json`，左侧「最近请求」可回看

### 7. 导出文档

- 顶栏 **导出**：导出全部接口的 Markdown + HTML + OpenAPI
- 单个接口的「文档」Tab：分别导出 Markdown / HTML / OpenAPI
- 输出目录：`<项目根>/.passionApi/exports`
- HTML 文档是独立文件，可直接发给前端或归档

### 8. .gitignore

- 设置中心顶部 / 数据卡 / 底部按钮：**加入 .gitignore**
- 顶栏盾牌按钮
- `Tools → passionApi：把 .passionApi 加入 .gitignore`

写入内容示例：

```gitignore
# >>> passionApi data >>>
/.passionApi/
# <<< passionApi data <<<
```

---

## 工程结构

```
passionApi/
├── build.gradle.kts                  # IntelliJ Platform Gradle Plugin 2.x + Kotlin
├── src/main/kotlin/com/passionapi/
│   ├── model/Models.kt               # 接口 / 参数 / 请求 / 响应模型
│   ├── store/
│   │   ├── ProjectStorage.kt         # .passionApi 目录与 JSON 原子写入
│   │   ├── EndpointCodec.kt          # apis.json 编解码
│   │   └── ApiStore.kt               # 接口 / 草稿 / 历史缓存与增量合并
│   ├── settings/
│   │   ├── PassionApiSettings.kt     # 项目级设置（.passionApi/settings.json）
│   │   └── SettingsCodec.kt          # 设置、参数草稿的 JSON 编解码
│   ├── scan/
│   │   ├── Ann.kt                    # 注解读取（常量 / 数组 / 枚举）
│   │   ├── DocParser.kt              # Javadoc 解析
│   │   ├── SpringScanner.kt          # Spring MVC + JAX-RS 扫描（支持指定文件）
│   │   └── ScanService.kt            # 全量缓存 + 文件级增量扫描
│   ├── params/
│   │   ├── JsonSampleBuilder.kt      # DTO → JSON（纯净 / 带注释）
│   │   └── ParamResolver.kt          # 方法签名 → 请求参数
│   ├── http/RequestExecutor.kt       # java.net.http 请求执行
│   ├── doc/ApiDocExporter.kt         # Markdown / HTML / OpenAPI 导出
│   ├── git/                          # .gitignore 服务与 Action
│   └── ui/                           # JCEF 面板、桥接、ToolWindow、行标记
├── src/main/resources/
│   ├── META-INF/plugin.xml
│   ├── icons/passionapi-13.svg
│   └── web/                          # index.html / app.css / app.js
└── README.md
```

---

## 设计说明

- **不复制第三方产品**：视觉、图标、命名、代码结构均为独立设计；没有引入任何商业插件的资源或反编译代码。
- **JCEF 方案**：界面用 HTML/CSS/JS 实现，Java 侧通过 `JBCefJSQuery` 暴露扫描、请求、导出等能力；比传统 Swing 表单更容易做出细腻的现代界面。
- **JSON 落盘**：接口缓存、参数草稿、设置、历史全部以可读 JSON 存在 `.passionApi/`，可以直接备份、迁移或纳入自己的初始化脚本。
- **增量策略**：`lastScanAt` 之前的文件不再解析；全量扫描手动触发，仍走合并逻辑，不覆盖用户参数。

---

## 已知边界

- 暂不支持 Kotlin 源码 Controller（后续可接 Kotlin PSI）
- 复杂 DTO 的 JSON 示例最多递归 4 层，循环引用会截断为 `{}`
- 文件上传参数会展示但暂不实际发送 `multipart/form-data`
- `@RequestMapping` 未声明 method 时按 GET 展示，可在代码里显式声明
- 导出目录必须位于项目内，暂不支持选择任意磁盘路径
- 增量扫描按文件修改时间判断；如果只改了父类或公共配置而 Controller 文件未变，建议手动点一次「扫描」

---

## License

MIT
