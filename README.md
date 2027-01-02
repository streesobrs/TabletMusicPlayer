# TabletMusicPlayer

[![Release](https://img.shields.io/github/v/release/streesobrs/TabletMusicPlayer?label=release)](https://github.com/streesobrs/TabletMusicPlayer/releases/latest)
[![Release Workflow](https://github.com/streesobrs/TabletMusicPlayer/actions/workflows/release.yml/badge.svg)](https://github.com/streesobrs/TabletMusicPlayer/actions/workflows/release.yml)
[![Debug Workflow](https://github.com/streesobrs/TabletMusicPlayer/actions/workflows/debug.yml/badge.svg)](https://github.com/streesobrs/TabletMusicPlayer/actions/workflows/debug.yml)
[![CI](https://github.com/streesobrs/TabletMusicPlayer/actions/workflows/ci.yml/badge.svg)](https://github.com/streesobrs/TabletMusicPlayer/actions/workflows/ci.yml)

为平板打造的本地音乐播放器，使用 **Jetpack Compose + Material 3 + Media3** 编写。界面自适应平板与手机，播放本地音频文件；除检查更新外不访问网络。

## 功能

- **本地曲库**：基于 MediaStore 扫描设备音频（Android 10+ 分区存储，无需 `DATA` 路径），支持读取内嵌专辑封面与 ID3 标签
- **播放**：后台播放（`MediaSessionService` 前台服务）、通知栏 / 锁屏 / 耳机按键控制、随机播放、循环（关 / 列表 / 单曲）、断点续播（重启后恢复上次队列与进度，可在设置中关闭）、切歌 / 暂停淡入淡出、A-B 重复
- **全屏正在播放页**：封面主色柔和渐变背景、可拖动进度条、播放队列弹层（点歌跳转 / 移出队列 / 上移下移 / 清空）；平板宽屏下放大标题、显示同步歌词预览卡片（点击展开完整歌词）与队列位置，减少留白与信息重复
- **歌词显示**：自动读取音频内嵌歌词（MP3 ID3 USLT / FLAC VORBIS_COMMENT）、同目录同名 `.lrc`，也可手动选择本地 `.lrc` 关联到歌曲；支持同一时间戳双语翻译行、歌词偏移微调（±0.5 秒）、对齐方式与行距设置；按播放进度高亮并自动滚动，点击歌词行可跳转
- **播放增强**：定时关闭（15 / 30 / 45 / 60 分钟或播完当前歌曲）、播放速度 0.5x–2.0x、系统音效均衡器（预设与多频段调节，设备不支持时自动降级）
- **浏览与整理**：歌曲搜索与 5 种排序、长按进入多选批量操作（批量收藏 / 添加到歌单 / 下一首播放）、按文件夹浏览、全局搜索（歌曲 / 专辑 / 歌手 / 歌单）、专辑网格与详情、歌手列表与详情、我的收藏、最近播放、自建歌单（新建 / 重命名 / 删除 / 移除歌曲）
- **自适应布局**：宽度 ≥ 600dp 使用左侧 `NavigationRail`，窄屏使用底部 `NavigationBar`；底部常驻迷你播放条；宽度 ≥ 960dp 的「歌曲」页采用左侧列表 + 右侧常驻播放面板的双栏布局（复用播放页全部功能）
- **深色模式与外观**：Material 3 明暗两套配色，支持主题模式（跟随系统 / 浅色 / 深色）、Android 12+ 动态取色（Material You）与 OLED 纯黑深色模式，在「设置 → 外观」切换并持久化
- **设置页**：顶部应用信息与音乐库统计卡（歌曲 / 专辑 / 歌手 / 歌单 / 收藏）、音乐库（重新扫描、按文件夹浏览、全局搜索、扫描最短时长 5/15/30 秒、清除最近播放带确认）、播放与音效（播放速度、定时关闭、均衡器、后台播放、淡入淡出、启动恢复上次播放）、歌词（字号 / 对齐 / 行距 / 偏移 / 来源）、文件与存储（音乐 / 下载 / 根目录 / 应用专属目录 / 应用存储与缓存跳转）、听歌数据、数据与备份（导出 / 恢复 JSON 备份、M3U 歌单导入导出）、外观、反馈与帮助、关于（检查更新、更新渠道、通知权限状态与快捷设置）；平板宽屏下自动切换双栏布局
- **听歌数据**：后台播放期间连续统计每首歌的播放次数、累计收听时长、完整收听次数与首次/最近播放时间，并按天保存按歌曲细分的记录，为月度 / 年度总结预留数据；「设置 → 听歌数据与年度排行」可按年份查看收听时长、播放次数、收听天数与最常收听排行
- **数据备份与歌单迁移**：通过系统文件选择器导出 / 恢复包含收藏、最近播放、歌单、全部设置与听歌数据的 JSON 备份；支持将自建歌单导出为 M3U，并导入 M3U / M3U8 歌单（按标题与歌手或文件名匹配本地曲库）
- **意见反馈页**：选择反馈类型（问题反馈 / 功能建议 / 界面体验 / 其他）并填写内容，可附带设备型号、系统版本、应用版本与曲库规模；支持一键复制反馈文本，或在浏览器中打开 GitHub Issues 预填标题与正文；页内附常见问题自查
- **应用内更新**：启动时静默检查 GitHub Releases，发现新版本弹窗展示更新日志，前台服务后台下载 APK（息屏不中断、进度通知、断点续传）并调起系统安装（需允许一次「安装未知应用」），也可在「设置 → 检查更新」手动检查
- **本地持久化**：收藏、最近播放、自建歌单、播放速度、均衡器设置、`.lrc` 关联、主题模式、动态取色、歌词字号 / 对齐 / 行距 / 偏移、歌曲排序、播放队列会话、扫描规则等保存在 SharedPreferences；听歌数据保存在应用内部文件 `play_stats.json`

## 下载安装

前往 [Releases](https://github.com/streesobrs/TabletMusicPlayer/releases/latest) 下载 `TabletMusicPlayer-vX.Y.Z-release.apk`，传到平板/手机后直接安装。

- 最低系统版本：Android 10（API 29）
- 首次启动会请求「读取本地音乐」权限（Android 13+ 为 `READ_MEDIA_AUDIO`）与通知权限（Android 13+，用于通知栏播放控制）
- 从 v0.0.1 起，安装过一次后即可在应用内「设置 → 检查更新」直接下载并安装后续版本

## 技术栈

| 项目 | 版本 / 说明 |
| --- | --- |
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose（BOM 2024.12.01）+ Material 3 |
| 播放 | AndroidX Media3 1.4.1（`ExoPlayer` + `MediaSessionService`） |
| 更新 | GitHub Releases API（`HttpURLConnection` + `org.json`）+ FileProvider 调起系统安装 |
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

- Release 包默认开启 `isMinifyEnabled` 与 `isShrinkResources`（约 5 MB，Debug 包约 68 MB）。
- Release 包优先使用环境变量 / Secrets 提供的私有签名证书；未配置时使用仓库内置的默认发布证书 `signing/tabletmusicplayer-release.jks`（详见「发布签名」）。

## 版本号管理

版本号的唯一来源是仓库根目录的 `version.properties`，遵循 **Android 官方版本规范**：

```properties
VERSION_NAME=0.0.1
VERSION_CODE=1
```

- `VERSION_CODE`：正整数，作为内部版本号用于安装包升级判断，**每次发版必须比上一版大**（每次递增 1）
- `VERSION_NAME`：展示给用户的版本名，采用语义化版本 `MAJOR.MINOR.PATCH`；当前 `0.0.1` 表示早期开发版本，`1.0.0` 起表示正式版
- `app/build.gradle.kts` 同时读取两者写入 `defaultConfig`；临时覆盖可用 `-PversionName=... -PversionCode=...` 或同名环境变量
- 应用内更新通过比较 `VERSION_NAME`（解析 `vX.Y.Z` 的 tag）判断是否有新版本，因此 **tag、VERSION_NAME、VERSION_CODE 三者必须同步递增**，`bumpVersion` 与发布流程已保证这一点
- `version.properties` 始终保存**下一个待发布版本**：Debug 构建基于它生成 `X.Y.Z-debug.N`，正式发布直接发布当前 `X.Y.Z`，发布完成后再推进到 `X.Y.(Z+1)` 供后续 Debug 使用。因此版本顺序固定为 `0.0.3-debug.1 → 0.0.3-debug.2 → 0.0.3 → 0.0.4-debug.1 → 0.0.4 → 0.0.5-debug.1`，不会出现正式版与同主版本测试版先后错乱

本地手动递增版本号（同时更新 `VERSION_NAME` 与 `VERSION_CODE`）：

```bash
./gradlew bumpVersion                     # 默认 patch：0.0.1 -> 0.0.2
./gradlew bumpVersion -PbumpPart=minor    # 0.0.1 -> 0.1.0
./gradlew bumpVersion -PbumpPart=major    # 0.0.1 -> 1.0.0
./gradlew printVersion                    # 查看当前版本
```

> 版本号的自动递增只发生在手动发布正式版时；日常推送到 `master` 只会构建 Debug 测试版，一般不需要手动执行 `bumpVersion`。

## 自动打包与发布（GitHub Actions）

日常提交和正式发版是分开的：

| 触发方式 | 工作流 | 做什么 |
|---|---|---|
| 推送到 `master`（日常） | `debug.yml` | 跑单测 + 构建 Debug 测试包，刷新滚动预发布 `debug-latest`；**不改版本号、不发正式版** |
| 手动触发 Release（真的要发新版时） | `release.yml` | 递增版本号 + 构建 Release 正式包 + 打 tag + 发 GitHub Release |
| PR / 推送非 `master` 分支 | `ci.yml` | 跑单测 + 构建 Debug APK 作为 Actions Artifact，仅作校验 |

### `debug.yml`：推送 master 只发 Debug 测试版

每次推送到 `master`（或手动触发）自动执行：

1. 读取 `version.properties` 里的 `VERSION_NAME`，并从上一次 `debug-latest` 正文读取序号拼出 `X.Y.Z-debug.N`：同一 `VERSION_NAME` 周期内递增，`VERSION_NAME` 变更时从 `1` 重新开始（如 `0.0.3-debug.1`、`0.0.3-debug.2`）
2. 运行单元测试 `:app:testDebugUnitTest`
3. 构建 Debug APK（与正式版共用同一签名证书）
4. 生成 `update.json`（`channel: debug`）、`TabletMusicPlayer-X.Y.Z-debug.N.apk`（每次构建唯一文件名，避免同名覆盖导致的 CDN/代理缓存）、`SHA256SUMS.txt`，先上传 APK 再上传 `update.json`，并清理旧版本 APK 资产
5. 强制移动标签 `debug-latest`，更新同名滚动预发布（prerelease，不占 Latest），作为应用内 **Debug 测试版渠道** 的更新源

提交信息带 `[skip ci]` / `[skip debug]` 时跳过（所以 Release 工作流提交的版本号 commit 不会触发它）。

### `release.yml`：只有手动触发才发正式版

在 GitHub 仓库页面 **Actions → Release → Run workflow**，选择递增方式后执行：

1. 运行单元测试 `:app:testDebugUnitTest`
2. 确定发布版本号：
   - 当前 `VERSION_NAME` 对应的 tag（如 `v0.0.5`）**尚不存在** → 直接发布当前版本（含此前所有 `X.Y.Z-debug.N` 构建）
   - tag **已存在**（兼容旧状态，或重复发布当前版本）→ 自动 patch +1 并 `VERSION_CODE` +1 后再发布
   - 也可用输入参数手动指定：
     - `auto`（默认）：同上面的规则
     - `patch` / `minor` / `major`：按对应粒度递增后再发布
     - `none`：保持当前版本号，仅重新打包并更新该 tag 的 Release（不推进下一版本）
3. 构建开启 R8 混淆的 Release APK
4. 生成 `update.json`（`channel: release`，含 `publishedAt` 发布时间）与 `SHA256SUMS.txt`
5. 提交 `version.properties`（提交信息 `chore(release): vX.Y.Z [skip ci]`，不会触发 Debug 构建）并创建并推送 tag `vX.Y.Z`
6. 创建 GitHub Release，上传 `TabletMusicPlayer-vX.Y.Z-release.apk`、`update.json` 与 `SHA256SUMS.txt`，自动生成 Release Notes，并自动将本次版本推送给正式版渠道的用户作为应用内更新源
7. 把 `version.properties` 推进到下一个 patch 版本（提交信息 `chore(release): 开启下一版本开发 vX.Y.(Z+1) [skip ci]`），后续 Debug 构建即为 `X.Y.(Z+1)-debug.1`，主版本号一定高于刚发布的正式版

其他规则：

- 提交信息包含 `[skip ci]` / `[skip release]` 时不会触发任何工作流（版本号提交自身即带 `[skip ci]`，不会循环触发）
- 工作流权限为 `contents: write`，使用内置 `GITHUB_TOKEN` 推送提交与 tag；如果 `master` 开启了分支保护，需要允许 GitHub Actions 推送，或改为在后台手动合并版本号提交
- 发版后，本地仓库会落后于远端一个版本号提交，继续开发前先执行 `git pull --rebase`
- 标签格式为 `vX.Y.Z`，与 `version.properties` 中的 `VERSION_NAME` 一一对应
- **草稿（draft）和预发布（prerelease）Release 不会推送给正式版渠道**；正式版只检查最新正式 Release。测试版渠道会同时比较 `debug-latest` 与最新正式版，按完整版本号取更高者推送

### `ci.yml`：PR / 非主分支校验

在 PR 或非 `master` 分支推送时：运行单元测试 + 构建 Debug APK，并将 `app-debug.apk` 作为 Actions Artifact 上传（保留 14 天），供下载安装验证。不会改动版本号，也不会发布 Release。

## 应用内自动更新

实现位于 `app/src/main/java/com/streesobrs/tabletmusicplayer/update/`，交互界面在 `ui/components/UpdateDialog.kt`：

1. **检查更新**：启动应用时静默检查；或在「设置 → 检查更新」手动触发。优先读取 Release 附件中的 `update.json`，读取失败再回退 GitHub API。拿到版本号与 `.apk` 地址后，用 `compareVersions()` 与当前版本比较
   - **更新渠道**（「设置 → 更新渠道」可切换，选择会持久化）：
     - **正式版 Release**（默认）：读取 `releases/latest/download/update.json`，对应 tag `vX.Y.Z` 与 `TabletMusicPlayer-vX.Y.Z-release.apk`
     - **测试版 Debug**：读取 `releases/download/debug-latest/update.json`，版本号为 `X.Y.Z-debug.N`，对应 `TabletMusicPlayer-X.Y.Z-debug.N.apk`；同时读取正式版清单，两者按完整版本号取更高者推送
   - 版本顺序与发布节奏一致：`0.0.2 → 0.0.3-debug.1 → 0.0.3-debug.2 → 0.0.3 → 0.0.4-debug.1`。即主版本号更高者优先；同一主版本下正式版与测试版按 `update.json` 的 `publishedAt` 发布时间判断谁更新（时间缺失时沿用正式版优先），测试版之间按序号数值比较。这样 `0.0.3-debug.2` 会收到随后发布的正式版 `0.0.3`，而 `0.0.4-debug.2` 不会被提示“更新”到更早构建的正式版 `0.0.4`；在正式版 `0.0.4` 上会收到 `0.0.5-debug.1`
2. **发现新版本**：弹出对话框显示当前版本 → 新版本、安装包大小与更新日志（由 GitHub Release Notes 生成）
3. **下载**：由 `UpdateDownloadService`（`foregroundServiceType="dataSync"`）在前台服务中把 APK 下载到 `cacheDir/update/TabletMusicPlayer-update.apk`，**息屏、锁屏、切到后台都会继续下载**；通知栏显示进度与「取消下载」按钮，对话框也实时同步进度。支持 HTTP Range 断点续传与网络波动自动重试（最多 3 次），完成后校验 `sha256`（若清单提供）并用 `PackageManager.getPackageArchiveInfo()` 确认是本应用的合法 APK
4. **安装**：通过 `FileProvider`（authority `${applicationId}.fileprovider`）把安装包交给系统安装程序。首次安装会跳转系统「安装未知应用」授权页，授权返回后自动继续安装；已授权时直接弹出系统安装确认
5. **新版本生效**：系统覆盖安装后保留所有本地数据（收藏、歌单、最近播放）；升级后的应用继续按同样流程检查下一版本

注意事项：

- **签名必须一致**：从应用内更新覆盖安装要求新旧 APK 使用同一签名证书。仓库内置的 `signing/tabletmusicplayer-release.jks` 正是为此准备（无需任何配置即可让各版本签名一致）。如果改用 Secrets 中的私有证书，已经在用默认证书的用户需要**卸载重装一次**，之后固定使用私有证书
- **Debug 包同样使用内置证书**：CI 每次运行生成的默认 debug 证书都是随机的，无法覆盖安装；因此 `debug` 构建类型也指向同一签名配置。这样正式版与测试版同包名同签名，在设置页切换渠道后可以直接互相覆盖安装。此前用本地默认 debug 证书装过的旧包需卸载一次
- 仓库名或用户名变更时，需同步修改 `UpdateManager.kt` 中的 `REPOSITORY` 常量
- **检查更新优先读取 Release 附件中的 `update.json`**（`releases/latest/download/update.json` 与 `releases/download/debug-latest/update.json`），走 `github.com` 下载跳转（CDN），不消耗 GitHub API 的匿名配额；只有清单不存在（旧版本 Release）时才回退 API。这样开着加速器 / 代理（共享出口 IP 容易把 API 60 次/小时限流打满）也能正常检查更新
- 启动时的静默检查最多弹一次更新提示，点「稍后」后可在设置页再次打开；应用不申请忽略电量优化等额外权限
- 下载期间若应用进程被系统回收，重新打开时会根据已保存的下载信息恢复状态：已完成则提示安装，未完成则允许重新下载

## 发布签名

### 默认行为（零配置）

仓库内置了一个公开的默认发布证书：

| 项 | 值 |
| --- | --- |
| 文件 | `signing/tabletmusicplayer-release.jks`（PKCS12） |
| 别名 / 密码 | `tabletmusicplayer` / `tabletmusicplayer` |
| 证书主题 | `CN=TabletMusicPlayer, O=TabletMusicPlayer, C=CN` |

- 本地 `./gradlew :app:assembleRelease` 与 CI 自动发版都会优先使用它，保证所有发布包签名一致、应用内更新可覆盖安装
- 它是**公开证书**（仓库内所有人可见），仅适合个人/侧载分发；不要在应用商店或对安全性有要求的场景使用

### 使用自己的私有证书（可选，推荐）

如果不想使用仓库内置证书，在 GitHub 仓库 **Settings → Secrets and variables → Actions** 添加以下 Repository secrets，之后工作流的签名会自动切换为你的证书：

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

> `release.jks`、`*.jks`、`*.keystore`、`keystore.properties` 已加入 `.gitignore`（仅 `signing/tabletmusicplayer-release.jks` 例外被跟踪），不会被误提交。
> 切换证书后，旧安装包无法直接覆盖升级：需要用户卸载重装一次；若想彻底回到默认证书，删除 GitHub Secrets 即可。

## 项目结构

```
app/src/main/java/com/streesobrs/tabletmusicplayer/
├── MainActivity.kt            # 入口 Activity（edge-to-edge + Compose）
├── TabletMusicApp.kt          # Application（持有 Repository / PlayerManager / UpdateManager）
├── data/
│   ├── MusicRepository.kt     # 扫描 MediaStore、专辑/歌手分组、收藏/最近/歌单持久化
│   ├── LyricsRepository.kt    # 内嵌歌词 / 同目录 .lrc / 手动关联 .lrc 的读取与缓存
│   ├── AppSettings.kt         # 主题模式、动态取色、歌词字号等全局偏好设置
│   └── model/Music.kt         # 歌曲模型与分组模型
├── playback/
│   ├── PlaybackService.kt     # Media3 MediaSessionService
│   ├── PlayerManager.kt       # MediaController 封装、播放状态 StateFlow、队列/随机/循环/定时/倍速
│   ├── SleepTimer.kt          # 定时关闭纯状态模型
│   ├── EqualizerController.kt # 系统 Equalizer 封装与持久化
│   └── EqualizerState.kt      # 均衡器界面状态与 MediaSession 命令常量
├── update/
│   ├── UpdateManager.kt       # GitHub Release 检查、APK 下载校验、调起安装、状态流
│   ├── UpdateDownloadService.kt # 前台服务后台下载 APK 与进度通知
│   └── VersionUtils.kt        # 语义化版本比较（有单元测试覆盖）
├── ui/
│   ├── App.kt                 # 导航结构、自适应导航栏、全局状态
│   ├── theme/Theme.kt         # Material 3 主题与配色
│   ├── components/            # 通用组件（封面、迷你播放条、歌词视图、定时/倍速/均衡器弹层等）
│   └── screens/               # 首页 / 歌曲 / 专辑 / 歌手 / 歌单 / 设置 / 正在播放
└── util/
    ├── MusicUtils.kt          # 时长/文件名等格式化工具
    ├── AlbumArtLoader.kt      # 专辑封面加载与缓存
    ├── AudioFilter.kt         # 录音等非音乐音频过滤
    ├── LrcParser.kt           # LRC 时间轴解析与当前行定位
    └── EmbeddedLyricsReader.kt # ID3 USLT / FLAC VORBIS_COMMENT 内嵌歌词读取
```

```
.github/workflows/ci.yml       # PR / 非 master 校验：单测 + Debug APK Artifact
.github/workflows/debug.yml    # 推送 master 自动构建：单测 + Debug 测试包 + 更新 debug-latest 预发布
.github/workflows/release.yml  # 手动触发正式发版：递增版本 + Release APK + GitHub Release
signing/tabletmusicplayer-release.jks  # 默认发布证书（公开，保证自更新签名一致）
version.properties             # 版本号唯一来源
```

## 权限说明

| 权限 | 用途 |
| --- | --- |
| `READ_MEDIA_AUDIO`（Android 13+）/ `READ_EXTERNAL_STORAGE`（≤ Android 12） | 扫描本地音频文件与读取内嵌封面 |
| `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PLAYBACK` | 后台播放前台服务 |
| `FOREGROUND_SERVICE_DATA_SYNC` | 后台下载更新包的前台服务 |
| `POST_NOTIFICATIONS`（Android 13+） | 展示通知栏播放控制与更新下载进度 |
| `WAKE_LOCK` | 后台/息屏播放时保持唤醒 |
| `MODIFY_AUDIO_SETTINGS` | 设置系统音效均衡器 |
| `INTERNET` | 仅用于检查更新与下载新版本 APK（GitHub Releases） |
| `REQUEST_INSTALL_PACKAGES` | 安装应用内下载的新版本 APK（首次需用户在系统设置中授权） |

除检查更新外不联网、不上传任何数据，所有播放数据仅保存在本机。

## 后续可做

- 桌面小组件与锁屏歌词
- 按文件夹浏览与批量管理
- Chromecast / DLNA 投送播放
