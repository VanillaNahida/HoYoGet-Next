<div align="center">

  <img alt="访问量" src="https://count.getloli.com/@HoYoGetNext?name=HoYoGetNext&theme=minecraft&padding=6&offset=0&align=top&scale=1&pixelated=1&darkmode=auto" />
  <img width="160" alt="HoYoGet Next" src="AppIcon.png" />

</div>

<div align="center">

  [![Stars](https://img.shields.io/github/stars/VanillaNahida/HoYoGet-Next?style=flat-square)](https://github.com/VanillaNahida/HoYoGet-Next/stargazers)
  [![Forks](https://img.shields.io/github/forks/VanillaNahida/HoYoGet-Next?style=flat-square)](https://github.com/VanillaNahida/HoYoGet-Next/network)
  [![Issues](https://img.shields.io/github/issues/VanillaNahida/HoYoGet-Next?style=flat-square)](https://github.com/VanillaNahida/HoYoGet-Next/issues)
  [![Platform](https://img.shields.io/badge/Platform-Android-brightgreen.svg?style=flat-square)]()
  [![Framework](https://img.shields.io/badge/Framework-Compose%20%2B%20miuix-blue?style=flat-square)]()
  [![作者](https://img.shields.io/badge/%E4%BD%9C%E8%80%85-VanillaNahida-green)](https://github.com/VanillaNahida)

</div>

# HoYoGet Next

一个使用 **Kotlin** + **Jetpack Compose** + **miuix** 设计并构建的 Android 应用，用于快捷获取米家游戏的抽卡分析链接。

本工程按原版 `HoYoGet_2.4.1.apk`（`com.playerdeveloper.yuanshenget`）的行为重写，**不加载原 APK、不继承原签名与数据**，包名 `com.vanillanahida.hoyogetnext`，可与原版共存安装。

# 这是什么

提供三条获取路径，覆盖原版的全部用法：

1. **账号登录获取**（原神 | 绝区零）：扫码 / 短信 / 密码 / Cookies 登录米游社，查询绑定角色，调用 `genAuthKey` 生成抽卡记录链接。
2. **ADB 获取**（全部米游）：通过 Shizuku / Stellar 或 Root 读取 logcat，按原版正则提取链接，前台服务保活，可选「兼容模式」轮询。
3. **云游戏获取**（原神 | 崩铁）：内置 WebView 打开云游戏页面，用 `shouldInterceptRequest` 捕获链接并自动复制到剪贴板。

# 程序界面

> 界面截图待补充。当前 UI 全部由 miuix（HyperOS 风格）组件实现：主页三张模式卡可横滑切换，设置页为分组卡片，登录 / 确认等交互使用底部弹层与对话框，并自适应系统深浅色。

# 特点

- 使用 miuix 组件构建的现代化界面，配色由 `MiuixTheme` 统一提供，全面支持深浅色与动态取色。
- 三种获取方式一套应用内完成，账号、ADB、云游戏互不干扰。
- 账号管理完整：米游社用户切换 / 删除 / 新增，游戏角色卡片支持刷新、导出 Cookies、删除。
- ADB 模式支持 Shizuku、Stellar 与 Root 三种执行者，前台服务保活并给出通知提示。
- 外观可调：4 种主题模式（极夜 / 白昼 / 跟随系统 / 跟随背景图片）、默认米游社蓝与 16 种强调色、卡片透明度、自定义背景图片并按图取色。
- 首次启动展示内置《用户协议与隐私政策》：Markdown 渲染、必须滑动到正文末尾并阅读满 30 秒，点击同意后还需复述 30 字以内的协议要点，链接一律交给系统默认处理。
- 无统计、无广告、无第三方登录网页，登录表单为原生 Compose 实现。
- 与原版包名不同，可共存，不会读取原版的任何数据。

# 使用方法

1. 前往 [Releases](https://github.com/VanillaNahida/HoYoGet-Next/releases) 下载 APK 安装；若暂无产物，可按下方[构建](#构建与开发)自行编译 `app-debug.apk` 或 `app-release.apk`。

   > [!NOTE]
   > 若网络环境较差，可使用 GitHub 文件代理加速下载。

2. 按需要选择获取方式：

   - **账号登录**：进入「账号登录获取」，扫码（米游社 App）或短信 / 密码 / Cookies 登录，登录后选择原神或绝区零的角色即可生成链接。
   - **ADB 获取**：先安装并启动 Shizuku（或 Stellar），授权本应用；在游戏内打开抽卡历史页面，然后回到本应用点击「开始获取」。抓不到时可打开「兼容模式」重试。
   - **云游戏获取**：进入「云游戏获取」，选择云·原神或云·星穹铁道，在网页内打开抽卡历史，命中后链接会自动复制到剪贴板。

   > [!WARNING]
   > ADB 获取依赖游戏自身打印的日志。若没有在游戏内真正打开过抽卡记录页面，日志不会出现 authkey，程序自然拿不到链接。

# 常见问题

### 1、一直获取不到链接

按顺序排查：Shizuku / Stellar 是否已启动并授权、游戏内是否真的打开了抽卡历史页、是否被系统清理了后台（通知是否还在）。仍不行时打开「兼容模式」再试。

### 2、Shizuku 未安装 / 未启动 / 未授权

按钮会随状态变化：未安装时提示前往下载，未启动时拉起 Shizuku 管理器，未授权时请求权限。三种状态都处理完才会出现「开始获取」。

### 3、Android 11 以下无法启动 Shizuku

无线调试是 Android 11 才有的能力，低版本请改用 Root 方式，或使用有线 ADB 启动 Shizuku。

### 4、短信 / 密码登录提示人机验证

地理风控触发时接口会返回 `-3101`，当前版本不内置 Geetest 验证，请直接改用扫码登录。

### 5、云游戏页面打不开或拿不到链接

云游戏页面本身需要可正常访问，且必须在网页内打开抽卡历史页面才会产生可拦截的请求。

### 6、能否与原版同时安装

可以。本工程包名不同，签名与数据均独立，不会覆盖也不会读取原版数据。

# 技术栈

- Kotlin 2.2.21、Jetpack Compose（Compose Multiplatform 1.9.3 的 Android 目标）
- **miuix**（`top.yukonga.miuix.kmp:miuix:0.7.2`）：Scaffold / TopAppBar / Card / BasicComponent / SuperDialog / SuperBottomSheet / SuperDropdown / Switch / Slider / TextField / MiuixIcons
- DataStore、OkHttp、ZXing、Shizuku API 13.1.5（AIDL 用户服务）、commonmark-java 0.21.0（Markdown 解析）
- AGP 8.7.3、Gradle 8.9、JDK 17+、compileSdk 35、minSdk 24
- 版本：`versionName 1.0.0`、`versionCode 2004002`，应用名 `HoYoGet Next`

# 项目结构

```
BetterHoYoGet/
├── app/
│   ├── build.gradle                        # 应用模块：SDK、签名、依赖
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml         # 权限、前台服务、Shizuku Provider
│       │   ├── aidl/com/vanillanahida/hoyogetnext/IShellService.aidl   # Shizuku 用户服务接口
│       │   ├── assets/
│       │   │   ├── gt4/                    # Geetest v4 验证页（预留）
│       │   │   └── placeholder.html
│       │   ├── java/com/vanillanahida/hoyogetnext/
│       │   │   ├── HoYoGetApp.kt           # Application 入口
│       │   │   ├── MainActivity.kt         # 单 Activity 入口
│       │   │   ├── adb/                    # Shell 状态机、AdbCaptureService、ShellUserService
│       │   │   ├── core/                   # Prefs、UserSettings、Models、GachaLog、CacheManager、WeChat
│       │   │   ├── data/                   # AccountRepository（用户 / 游戏账号）
│       │   │   ├── net/                    # Ds/DsV2 签名、Http、PassportApi、TakumiApi、GachaUrl、BackendApi
│       │   │   ├── ui/                     # AppRoot 路由、theme、screens、components、web、about
│       │   │   │   └── legal/              # 首次启动协议页、Markdown 解析与渲染
│       │   │   └── vm/                     # AppViewModel（全局状态）
│       │   └── res/                        # 图标、主题、深浅色颜色
│       └── test/java/com/vanillanahida/hoyogetnext/
│           ├── GachaLogTest.kt             # 日志正则提取
│           └── GachaUrlTest.kt             # 抽卡链接生成
├── build.gradle                            # AGP / Kotlin / Compose 插件版本
├── settings.gradle                         # 模块与仓库（含阿里云镜像）
├── gradle.properties
├── gradlew / gradlew.bat                   # Gradle 8.9 wrapper
├── keystore.properties.example             # 签名配置模板
├── AppIcon.png / AppIcon.psd               # 应用图标源文件
└── README.md
```

本地另有 `docs/`（功能清单、逆向清单、验收记录）、`recovery/`（反编译证据）、`dist/`（打包产物），这些目录不入库。

# 构建与开发

### 环境准备

- Windows / macOS / Linux，JDK 17 及以上
- Android SDK（compileSdk 35、build-tools 35），并在根目录 `local.properties` 中写入 `sdk.dir`
- 无需手动安装 Gradle，直接使用仓库内的 wrapper（8.9）

### 构建

```powershell
# 调试包
.\gradlew.bat :app:assembleDebug

# 发布包
.\gradlew.bat :app:assembleRelease

# 单元测试
.\gradlew.bat :app:testDebugUnitTest
```

产物位于 `app/build/outputs/apk/debug/app-debug.apk` 与 `app/build/outputs/apk/release/app-release.apk`。

`settings.gradle` 已配置阿里云镜像，网络受限时也能拉取依赖。

协议正文位于仓库根目录 `TERMS_AND_PRIVACY.md`，构建时由 Gradle 任务 `syncTermsAsset` 自动复制进 `assets/terms/`，修改文档后无需手动同步到 `app` 模块。

### 签名

复制 `keystore.properties.example` 为 `keystore.properties`，填入 `storeFile`、`storePassword`、`keyAlias`、`keyPassword`。该文件与 `*.jks` 均已被 `.gitignore` 排除，请勿提交。

缺少 `keystore.properties` 时，release 包会退回使用 debug 签名。

### 开发约定

- **界面组件**：统一使用 miuix 组件与 `MiuixTheme` 配色，不要自行写死颜色，也不要混用 Material3 组件。
- **网络层**：请求统一走 `net/Http`，DS 签名在 `net/Ds.kt` / `net/DsV2.kt`，公共头在 `net/PassportApi.kt` 与 `net/TakumiApi.kt` 内集中处理。
- **凭证存储**：`stoken`、Cookies 等只写入应用私有 DataStore；导出 Cookies 必须由用户主动触发。
- **耗时任务**：日志抓取、登录、图片加载放在协程或服务线程中，注意取消与竞态，UI 线程只做状态渲染。
- **测试**：涉及正则与链接拼接的改动，需同步补充 `app/src/test` 下的单元测试。
- **构建产物**：`build/`、`dist/`、`*.apk` 均不入库。

# 安全与隐私

- 账号凭证（stoken / Cookies）仅保存在应用私有 DataStore 中，「导出 Cookies」需要用户主动操作。
- 不内置统计、广告或第三方登录网页，登录表单为原生 Compose 实现。
- 云游戏与协议页面在内置 WebView 中打开；`weixin://`、`alipays://`、`intent://` 交给系统处理。

# 与原版的差异

- 包名不同，可与原版共存，不读取原版数据。
- 合并 DataStore 文件，重名键改为 `updateVersion` / `ignoredVersions`。
- 主页用「模式卡 + Pager」替代原版的 3D 翻转卡片。
- Shizuku 侧使用 AIDL 用户服务，输出改为轮询 `logcat -d -t 4000`，避开 Binder 1MB 限制。
- 未内置原版的 UCrop、统计 / 广告 SDK 与自有登录网页。
- 短信 / 密码遇到人机验证时提示改用扫码登录（未接入 Geetest）。

# 反馈

- [Issues](https://github.com/VanillaNahida/HoYoGet-Next/issues)：程序逻辑、崩溃、兼容性问题

# Star History

<a href="https://www.star-history.com/#VanillaNahida/HoYoGet-Next&Date">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=VanillaNahida/HoYoGet-Next&type=Date&theme=dark" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=VanillaNahida/HoYoGet-Next&type=Date" />
   <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=VanillaNahida/HoYoGet-Next&type=Date" />
 </picture>
</a>
