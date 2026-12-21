<div align="center">

  <img alt="访问量" src="https://count.getloli.com/@HoYoGetNext?name=HoYoGetNext&theme=minecraft&padding=6&offset=0&align=top&scale=1&pixelated=1&darkmode=auto" />
  <img width="160" alt="HoYoGet Next" src="AppIcon.png" />

</div>

<div align="center">

[![Release](https://img.shields.io/github/v/release/VanillaNahida/HoYoGet-Next?style=flat-square&logo=github&color=0078D4)](https://github.com/VanillaNahida/HoYoGet-Next/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/VanillaNahida/HoYoGet-Next/total?style=flat-square&color=2EA44F)](https://github.com/VanillaNahida/HoYoGet-Next/releases)
[![License](https://img.shields.io/github/license/VanillaNahida/HoYoGet-Next?style=flat-square&color=orange)](https://github.com/VanillaNahida/HoYoGet-Next/blob/main/LICENSE)
[![Stars](https://img.shields.io/github/stars/VanillaNahida/HoYoGet-Next?style=flat-square&color=E3B341)](https://github.com/VanillaNahida/HoYoGet-Next/stargazers)

[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/VanillaNahida/HoYoGet-Next/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![UI](https://img.shields.io/badge/UI-Compose%20%2B%20miuix-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://github.com/VanillaNahida/HoYoGet-Next#技术栈)
[![CNB](https://img.shields.io/badge/CNB-%E5%9B%BD%E5%86%85%E9%95%9C%E5%83%8F-00A6FF?style=flat-square)](https://cnb.cool/VanillaNahida/HoYoGet-Next/-/releases)

</div>

# HoYoGet Next

GitHub仓库：https://github.com/VanillaNahida/HoYoGet-Next  
CNB 国内镜像仓库：https://cnb.cool/VanillaNahida/HoYoGet-Next  

用 **Kotlin + Jetpack Compose** 重写的米家游戏抽卡记录链接获取工具，一套应用覆盖账号登录、ADB 抓取、云游戏三种方式。

按原版 `HoYoGet_2.4.1.apk`（`com.playerdeveloper.yuanshenget`）的行为重写，**不加载原 APK、不继承原签名与数据**，包名 `com.vanillanahida.hoyogetnext`，可与原版共存安装。

# 📥 快速下载 HoYoGet Next

[![GitHub Release](https://img.shields.io/badge/GitHub-Release-0078D4?style=for-the-badge&logo=github&logoColor=white)](https://github.com/VanillaNahida/HoYoGet-Next/releases/latest)
[![CNB 国内镜像](https://img.shields.io/badge/CNB-%E5%9B%BD%E5%86%85%E9%95%9C%E5%83%8F%E9%AB%98%E9%80%9F%E4%B8%8B%E8%BD%BD-00875A?style=for-the-badge)](https://cnb.cool/VanillaNahida/HoYoGet-Next/-/releases)

# 为什么用 HoYoGet Next

- **三种获取方式一套应用**：账号登录（原神 / 绝区零）、ADB（全部米游，支持 Shizuku / Stellar / Root）、云游戏（原神 / 崩铁），互不干扰。
- **双界面风格**：miuix（HyperOS 风）与 Material Design 3 随时切换；4 种外观模式、16 种主题色、卡片透明度可调。
- **背景图两种来源**：自定义图片（裁剪后按图取色），或内置随机壁纸——每天自动换一张，也能跟随背景图自动切换深浅色。
- **隐私友好**：无统计、无广告、无自有后端，账号凭证只存设备本地；协议内置、必须读完才能同意。
- **开源可审计**：GPL-3.0，GitHub 与 CNB 双仓；应用内公告与更新检查直连 Release，国内可通过 CNB 镜像下载。
- **与原版共存**：包名不同，签名与数据独立，不读取原版任何数据。

# 界面

| 主页 | ADB 获取 | 云游戏获取 |
| :---: | :---: | :---: |
| <img width="220" src="screenshots/home.jpg" /> | <img width="220" src="screenshots/adb.jpg" /> | <img width="220" src="screenshots/cloud.jpg" /> |

| 设置 | 公告与消息 |
| :---: | :---: |
| <img width="240" src="screenshots/settings.jpg" /> | <img width="240" src="screenshots/announcement.jpg" /> |

# 工作原理

### 账号登录获取（原神 | 绝区零）

米游社 OAuth（扫码 / 短信 / 密码 / Cookies）拿到 `stoken` 后查询绑定角色，再按米游社的 DS 签名规则调用 `genAuthKey` 接口，由服务端返回一条带 `authkey` 的抽卡记录链接。

### ADB 获取（全部米游）

游戏打开抽卡历史页时会把含 `authkey` 的地址打进 logcat。本应用通过 Shizuku / Stellar 的 AIDL 用户服务（或 Root）执行 `logcat -d`，用正则提取出链接并复制到剪贴板。为避免 Binder 1MB 限制，采用分段轮询读取；「兼容模式」则改用更宽松的轮询策略适配部分机型。

### 云游戏获取（原神 | 崩铁）

内置 WebView 打开云游戏页面，通过 `shouldInterceptRequest` 捕获抽卡历史接口请求，从中取出 `authkey` 链接并自动复制。

### 配套能力

- **公告与更新**：启动时读取仓库里的公告与最新 Release 版本，有新公告或新版本才提示；更新说明取自 Release 的 `CHANGELOG.md`，下载链接按「源地址」指向 GitHub 或 CNB。
- **随机壁纸**：接口 `ysnb.com.cn` 按屏幕方向返回手机 / PC 壁纸，本地缓存 24 小时，失败重试三次后回退「跟随系统」。
- **Shizuku 安装**：原版可从 CNB 镜像下载，也可选择 [thedjchi 分支](https://github.com/thedjchi/Shizuku/releases)。两者默认包名相同。隐藏管理器时，应用需收到 Shizuku 服务的 Binder 才能识别服务并请求授权。

# 使用方法

1. 从 [Releases](https://github.com/VanillaNahida/HoYoGet-Next/releases) 下载 APK 安装；国内网络可改用 [CNB 镜像](https://cnb.cool/VanillaNahida/HoYoGet-Next/-/releases)。
2. 按需选择获取方式：

   - **账号登录**：进入「账号登录获取」，扫码或短信 / 密码 / Cookies 登录，选择角色后生成链接。
   - **ADB 获取**：安装并启动 Shizuku（或 Stellar）并授权，游戏内打开抽卡历史页后回到应用点「开始获取」；失败时打开「兼容模式」重试。
   - **云游戏获取**：进入「云游戏获取」打开云游戏页面，命中抽卡历史后链接自动复制。

   > [!WARNING]
   > ADB 依赖游戏自身打印的日志：没有在游戏内真正打开过抽卡记录页面，日志里就不会出现 authkey。

# 常见问题

**一直获取不到链接？** 依次确认 Shizuku / Stellar 已启动并授权、游戏内确实打开了抽卡历史页、后台没有被系统清理（通知是否还在），再试「兼容模式」。

**Shizuku 未安装 / 未启动 / 未授权？** 按钮会随状态变化：未安装时给出安装指引与下载入口，未启动时拉起管理器，未授权时请求权限。

**Android 11 以下无法启动 Shizuku？** 无线调试是 Android 11+ 才有的能力，低版本请用 Root，或连接电脑用有线 ADB 启动。

**短信 / 密码登录要求人机验证？** 地理风控会返回 `-3101`，当前未内置 Geetest，请改用扫码登录。

**云游戏打不开或拿不到链接？** 云游戏页面本身需可访问，且必须在网页里打开抽卡历史页才会产生可拦截的请求。

**能否与原版同时安装？** 可以，包名不同，数据互不影响。

# 技术栈

- Kotlin 2.2.21、Jetpack Compose（Compose Multiplatform 1.9.3）、Material 3
- miuix `top.yukonga.miuix.kmp:miuix:0.7.2`：Scaffold / Card / BasicComponent / SuperDialog / SuperBottomSheet / SuperDropdown 等
- DataStore、OkHttp、ZXing、uCrop、commonmark-java（Markdown 渲染）、Shizuku API 13.1.5（AIDL 用户服务）
- AGP 8.7.3、Gradle 8.9、JDK 17、compileSdk 35、minSdk 24

# 项目结构

```
app/src/main/java/com/vanillanahida/hoyogetnext/
├── HoYoGetApp.kt / MainActivity.kt      # Application 与单 Activity 入口
├── adb/                                 # Shell 状态机、AdbCaptureService、Shizuku 用户服务
├── core/                                # Prefs、UserSettings、Models、GachaLog、CacheManager
├── data/                                # AccountRepository（用户 / 游戏账号）
├── net/                                 # DS 签名、Http、PassportApi、TakumiApi、GachaUrl、BackendApi
├── ui/                                  # AppRoot 路由、theme、screens、components、web、about
│   ├── legal/                           # 协议页与 Markdown 解析渲染
│   └── util/                            # 背景图片、随机壁纸
└── vm/                                  # AppViewModel（全局状态）
```

```
├── .github/workflows/                    # 发布、CNB 镜像、Release 同步
├── screenshots/                          # README 用的界面截图
├── app/                                  # 应用模块（build.gradle、proguard、src）
├── TERMS_AND_PRIVACY.md                  # 用户协议与隐私政策（构建时打包进 assets）
├── CHANGELOG.md                          # 预置更新日志
└── build.gradle / settings.gradle        # 构建配置（含阿里云镜像）
```

# 构建

- JDK 17+、Android SDK（compileSdk 35），根目录 `local.properties` 写入 `sdk.dir`
- 仓库自带 Gradle 8.9 wrapper，也可用本机安装的 Gradle 8.9 执行相同任务：

```powershell
.\gradlew.bat :app:assembleDebug        # 调试包
.\gradlew.bat :app:testDebugUnitTest    # 单元测试
.\gradlew.bat :app:assembleRelease      # 发布包
```

产物在 `app/build/outputs/apk/` 下。协议正文改动后无需手动同步，构建任务 `syncTermsAsset` 会自动打包。

### 签名

复制 `keystore.properties.example` 为 `keystore.properties` 并填入 `storeFile`、`storePassword`、`keyAlias`、`keyPassword`（该文件与 `*.jks` 已被忽略，请勿提交）。缺少配置时 release 包回退 debug 签名。

### 开发约定

- 界面统一走 `ui/components/style` 的包装层（miuix / Material 3 双实现），不写死颜色。
- 网络请求集中在 `net/Http`，签名与公共头分别放在 `Ds*.kt`、`PassportApi.kt`、`TakumiApi.kt`。
- 凭证只写应用私有 DataStore，导出 Cookies 必须由用户主动触发。
- 涉及正则与链接拼接的改动，同步补充 `app/src/test` 下的单元测试。

# 安全与隐私

账号凭证仅存应用私有 DataStore；不集成统计、广告或第三方登录网页；所有网络请求由设备直发，不经过维护者服务器。完整的请求去向、权限说明与数据清单见 [用户协议与隐私政策](TERMS_AND_PRIVACY.md)。

# 与原版的差异

- 包名不同，可共存，不读取原版数据。
- 合并 DataStore 文件，重名键改为 `updateVersion` / `ignoredVersions`。
- 主页改为「模式卡 + Pager」，新增 miuix / Material 3 双风格与随机壁纸。
- Shizuku 侧改用 AIDL 用户服务 + 轮询 `logcat`，避开 Binder 1MB 限制。
- 未内置原版的统计 / 广告 SDK、UCrop 与自有登录网页；短信 / 密码遇到人机验证时提示改用扫码。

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
