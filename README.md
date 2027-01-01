# TabletMusicPlayer

[![Release](https://img.shields.io/github/v/release/streesobrs/TabletMusicPlayer?label=release)](https://github.com/streesobrs/TabletMusicPlayer/releases/latest)
[![Release Workflow](https://github.com/streesobrs/TabletMusicPlayer/actions/workflows/release.yml/badge.svg)](https://github.com/streesobrs/TabletMusicPlayer/actions/workflows/release.yml)
[![CI](https://github.com/streesobrs/TabletMusicPlayer/actions/workflows/ci.yml/badge.svg)](https://github.com/streesobrs/TabletMusicPlayer/actions/workflows/ci.yml)

为平板打造的本地音乐播放器，使用 **Jetpack Compose + Material 3 + Media3** 编写。界面自适应平板与手机，播放本地音频文件，不依赖网络。

## 功能

- **本地曲库**：基于 MediaStore 扫描设备音频（Android 10+ 分区存储，无需 `DATA` 路径），支持读取内嵌专辑封面与 ID3 标签
- **播放**：后台播放（`MediaSessionService` 前台服务）、通知栏 / 锁屏 / 耳机按键控制、随机播放、循环（关 / 列表 / 单曲）
- **全屏正在播放页**：封面主色渐变背景、可拖动进度条、播放队列弹层（点歌跳转 / 移出队列）
- **浏览与整理**：歌曲搜索与 5 种排序、专辑网格与详情、歌手列表与详情、我的收藏、最近播放、自建歌单（新建 / 重命名 / 删除 / 移除歌曲）
- **自适应布局**：宽度 ≥ 600dp 使用左侧 `NavigationRail`，窄屏使用底部 `NavigationBar`；底部常驻迷你播放条
- **深色模式**：Material 3 明暗两套配色，跟随系统深浅色自动切换
- **本地持久化**：收藏、最近播放、自建歌单保存在 SharedPreferences（JSON），不申请存储以外权限

## 下载安装

前往 [Releases](https://github.com/streesobrs/TabletMusicPlayer/releases/latest) 下载 `TabletMusicPlayer-vX.Y.Z-release.apk`，传到平板/手机后直接安装。

- 最低系统版本：Android 10（API 29）
- 首次启动会请求「读取本地音乐」权限（Android 13+ 为 `READ_MEDIA_AUDIO`）与通知权限（Android 13+，用于通知栏播放控制）

## 技术栈

| 项目 | 版本 / 说明 |
| --- | --- |
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose（BOM 2024.12.01）+ Material 3 |
| 播放 | AndroidX Media3 1.4.1（`ExoPlayer` + `MediaSessionService`） |
| 构建 | AGP 8.13.0、Gradle 8.13、JDK 17 |
| SDK | `compileSdk = 36`、`targetSdk = 36`、`minSdk = 29` |

## 本地构建

前置条件：JDK 17、Android SDK（platform 36，build-tools 35.0.0）。

```bash
# Debug 包
./gradlew :app:assembleDebug
# 输出：app/build/outputs/apk/debug/app-debug.apk

# Release 包（R8 混淆 + 资源压缩）
./gradlew :app:assembleRelease
# 输出：app/build/outputs/apk/release/app-release.apk
```

说明：

- 项目内**没有**写死 `org.gradle.java.home`。如果你的电脑默认 JDK 版本过高/过低（例如本机的 JDK 26 会导致 Kotlin 2.0.21 编译脚本报错），请写到**用户级** `~/.gradle/gradle.properties`：

  ```properties
  org.gradle.java.home=C:/Program Files/Java/jdk-17
  ```

- Release 包默认开启 `isMinifyEnabled` 与 `isShrinkResources`。未配置正式 keystore 时会**回退使用 debug 证书签名**，生成的 Release 包可以直接安装体验（体积约 5 MB，Debug 包约 68 MB）；正式分发请按下方「发布签名」配置自己的 keystore。

## 版本号管理

版本号的唯一来源是仓库根目录的 `version.properties`：

```properties
VERSION_NAME=2.0.0
VERSION_CODE=2
```

- `VERSION_NAME` 遵循语义化版本 `MAJOR.MINOR.PATCH`
- `VERSION_CODE` 每次发版自增 1，保证覆盖安装时能升级
- `app/build.gradle.kts` 直接读取它；临时覆盖可用 `-PversionName=... -PversionCode=...` 或同名环境变量

本地手动递增版本号（会同时更新 `VERSION_NAME` 与 `VERSION_CODE`）：

```bash
./gradlew bumpVersion                     # 默认 patch：2.0.0 -> 2.0.1
./gradlew bumpVersion -PbumpPart=minor    # 2.0.0 -> 2.1.0
./gradlew bumpVersion -PbumpPart=major    # 2.0.0 -> 3.0.0
./gradlew printVersion                    # 查看当前版本
```

> 推送到 `master` 后由 GitHub Actions 自动完成版本递增与发布，一般不需要手动执行 `bumpVersion`。

## 自动打包与发布（GitHub Actions）

### `release.yml`：推送到 master 即自动发版

每次推送到 `master` 分支（或合并 PR 后）自动执行：

1. 运行单元测试 `:app:testDebugUnitTest`
2. 调用 `./gradlew bumpVersion -PbumpPart=patch` 自增版本（patch +1，versionCode +1）
3. 构建开启 R8 混淆的 Release APK
4. 提交 `version.properties`（提交信息 `chore(release): vX.Y.Z [skip ci]`）并创建并推送 tag `vX.Y.Z`
5. 创建 GitHub Release，上传 `TabletMusicPlayer-vX.Y.Z-release.apk` 与 `SHA256SUMS.txt`，自动生成 Release Notes

也可以手动发版：在 GitHub 仓库页面 **Actions → Release → Run workflow**，选择递增方式：

- `patch`（默认）/ `minor` / `major`：按对应粒度递增后再发布
- `none`：保持当前版本号，仅重新打包并更新该 tag 的 Release

其他规则：

- 提交信息包含 `[skip ci]` 或 `[skip release]` 时不会触发自动发版（版本号提交自身即带 `[skip ci]`，不会循环触发）
- 工作流权限为 `contents: write`，使用内置 `GITHUB_TOKEN` 推送提交与 tag；如果 `master` 开启了分支保护，需要允许 GitHub Actions 推送，或改为在后台手动合并版本号提交
- 自动发版后，本地仓库会落后于远端一个版本号提交，继续开发前先执行 `git pull --rebase`
- 标签格式为 `vX.Y.Z`，与 `version.properties` 中的 `VERSION_NAME` 一一对应

### `ci.yml`：PR / 非主分支校验

在 PR 或非 `master` 分支推送时：运行单元测试 + 构建 Debug APK，并将 `app-debug.apk` 作为 Actions Artifact 上传（保留 14 天），供下载安装验证。不会改动版本号，也不会发布 Release。

### 发布签名（可选但推荐）

不配置也能自动发版（Release 包会用 debug 证书签名，可直接安装）。如果想使用自己的签名证书，在 GitHub 仓库 **Settings → Secrets and variables → Actions** 中添加以下 Repository secrets：

| Secret 名称 | 说明 |
| --- | --- |
| `SIGNING_KEYSTORE_BASE64` | keystore 文件的 Base64 编码 |
| `SIGNING_STORE_PASSWORD` | keystore 密码 |
| `SIGNING_KEY_ALIAS` | 密钥别名 |
| `SIGNING_KEY_PASSWORD` | 密钥密码 |

生成 keystore 并获取 Base64：

```bash
# 1. 生成 keystore（请妥善保存，丢失后无法升级已安装的应用）
keytool -genkeypair -v -keystore release.jks -alias tabletmusicplayer \
  -keyalg RSA -keysize 2048 -validity 10000

# 2. Linux / macOS 转 Base64
base64 -w 0 release.jks    # macOS 用：base64 -i release.jks
```

Windows PowerShell：

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.jks"))
```

> `release.jks`、`*.jks`、`*.keystore`、`keystore.properties` 已加入 `.gitignore`，不会被提交。

## 项目结构

```
app/src/main/java/com/streesobrs/tabletmusicplayer/
├── MainActivity.kt            # 入口 Activity（edge-to-edge + Compose）
├── TabletMusicApp.kt          # Application
├── data/
│   ├── MusicRepository.kt     # 扫描 MediaStore、专辑/歌手分组、收藏/最近/歌单持久化
│   └── model/Music.kt         # 歌曲模型与分组模型
├── playback/
│   ├── PlaybackService.kt     # Media3 MediaSessionService
│   └── PlayerManager.kt       # MediaController 封装、播放状态 StateFlow、队列/随机/循环
├── ui/
│   ├── App.kt                 # 导航结构、自适应导航栏、全局状态
│   ├── theme/Theme.kt         # Material 3 主题与配色
│   ├── components/            # 通用组件（封面、按钮、迷你播放条等）
│   └── screens/               # 首页 / 歌曲 / 专辑 / 歌手 / 歌单 / 设置 / 正在播放
└── util/
    ├── MusicUtils.kt          # 时长/文件名等格式化工具
    └── AlbumArtLoader.kt      # 专辑封面加载与缓存
```

```
.github/workflows/ci.yml       # PR 校验：单测 + Debug APK
.github/workflows/release.yml  # master 自动发版：递增版本 + Release APK + GitHub Release
version.properties             # 版本号唯一来源
```

## 权限说明

| 权限 | 用途 |
| --- | --- |
| `READ_MEDIA_AUDIO`（Android 13+）/ `READ_EXTERNAL_STORAGE`（≤ Android 12） | 扫描本地音频文件与读取内嵌封面 |
| `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PLAYBACK` | 后台播放前台服务 |
| `POST_NOTIFICATIONS`（Android 13+） | 展示通知栏播放控制 |
| `WAKE_LOCK` | 后台/息屏播放时保持唤醒 |

应用不联网、不上传任何数据，所有数据仅保存在本机。

## 后续可做

- 歌词显示（读取内嵌歌词 / `.lrc`）
- 均衡器
- 播放速度调节、定时关闭
- 平板双栏布局（列表 + 播放详情并排）
