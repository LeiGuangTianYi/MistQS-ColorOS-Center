# 雾屿控制中心 · MistQS

给澎湃 OS（HyperOS）的**经典控制中心**换成 ColorOS 15 那种分区排版：左边网络卡片、右边两根竖条、下面一排快捷开关，下拉再展开四列三行的分页网格。LSPosed 模块，只作用于系统界面，不改系统 APK。

[![build](https://github.com/LeiGuangTianYi/MistQS-ColorOS-Center/actions/workflows/build.yml/badge.svg)](https://github.com/LeiGuangTianYi/MistQS-ColorOS-Center/actions/workflows/build.yml)

| 亮屏状态（Wi-Fi 关、移动数据开） | 全开状态 |
| --- | --- |
| ![panel-off](docs/screenshots/panel-off.png) | ![panel-on](docs/screenshots/panel-on.png) |

展开页的四列三行分页（1.1 时期截图，布局与现在一致）：

![grid](docs/screenshots/grid.png)

## 这个模块解决什么

澎湃 OS 的经典控制中心是「一行五个小开关 + 下面一堆磁贴」，卡片大小不统一、下拉后容易互相遮挡。MistQS 在 `QSContent` 之上画了一层自绘面板，按 ColorOS 15 的思路重排：

- 两张网络卡片（Wi-Fi / 移动数据）固定在左侧，高度可分别调整，也能一键等高；
- 两根竖向滑条固定在右侧，分别控制屏幕亮度和媒体音量；
- 下方五个快捷开关，短按直接调用系统磁贴，长按或点卡片箭头走磁贴自身的长按操作；
- 继续下拉进入分页网格，每页四列三行，按系统磁贴顺序自动分页，页码跟着手势渐变。

面板是自己用 Canvas 画的，磁贴状态、点击、长按全部交回系统原有对象处理，所以不会出现「模块自己记一套状态、和系统对不上」的问题。

## 功能（1.9.1）

| 模块 | 说明 |
| --- | --- |
| 自定义行高 | Wi-Fi 卡片、移动数据卡片、首屏开关、展开三行、三处图标尺寸共 9 项，独立调节并保存 |
| 分区排版 | 网络卡片共用左右边界，按压时只缩放内部内容，不整块跳 |
| 展开动效 | 展开进度取自 `MiuiQSContainer`，首行位置插值、分行淡入、页码渐变跟随手势；翻页用 `ValueAnimator` 减速；回弹只作用于按压反馈 |
| 原生区域不动 | 状态栏、通知列表、锁屏保持系统原样，只替换 QS 面板部分 |
| 深色模式 | 跟随系统 `uiMode` 切换按钮、卡片、滑条配色 |
| 相对滑动滑条 | 按下时读取当前值，上下滑动超过 3 dp 后按位移调整，一根滑条高度的有效位移对应满量程；到达上下限可立即反向；轻点或按住不动不写入 |
| 长按详情 | 长按网络卡片或双竖条约 450 ms 打开详情，拖动超过 3 dp 取消长按；新网络密码交给系统 WLAN 设置 |
| 滑条联动 | 长按亮度进详情后，主面板与详情共用同一进度，每帧合并写入系统亮度，松手提交最后一帧 |
| 亮度预览 | 拖动时调用小米的 `MiuiBrightnessMirrorController`，在原画面上显示竖向亮度条；松手、取消、面板隐藏、超时后恢复，锁屏时不启用 |
| 网络卡片图标 | 开启时只在图标后面画蓝色圆底（沿用蓝牙启用态颜色），关闭时移除；颜色与卡片底色随深色模式 |
| NFC / 定位同步 | 同时接收原生磁贴更新与系统广播（NFC 适配器状态、定位模式变化），只读开关状态，不读位置坐标；点击仍交给系统原生开关 |
| 亮度真实量程 | 亮度条零刻度对齐设备允许的最低显示亮度，一级/二级滑条共用同一对读写换算，最低档附近的读数误差归零；自动亮度仍由系统控制 |
| 双卡流量栏 | 快捷开关下方显示移动数据用量，双卡按卡槽分列，取 Android 按订阅统计的收发总量（不含 Wi-Fi）；今日从本地零点、本月从 1 日零点算；查询间隔至少 30 秒，系统计量本身可能有延迟 |
| 微信会话通知清理 | 从系统通知点开微信消息后，若原通知已撤下、微信已进前台，撤下点击前收到的同会话通知；限定 `message_channel_new_id` 渠道，核对用户、UID、跳转入口、快捷方式标识与标题，排除分组摘要/常驻/点击后新发；只撤通知不碰聊天记录 |
| 紧凑流量栏 | 快捷开关与流量间距、流量与首条通知间距、上方分隔线粗细、下方短横条长度与粗细共 5 项可调；分隔线粗细或短横条长度调到 0 即隐藏且不占位；折叠面板不画白条，展开面板保留分页圆点 |

设置页在应用里，一共 14 个滑块 + 「仅重置图标大小」「仅恢复流量栏紧凑布局」「两张网络卡片等高并保存」「保存并应用」「恢复全部默认尺寸」。

默认值：网络卡片 70 dp、首屏开关 74 dp、展开三行 88 dp、图标 24 dp；快捷开关与流量间距 6 dp、流量与首条通知间距 5 dp、分隔线粗细 0（隐藏）、短横条长度 0（隐藏）、短横条粗细 4 dp。

范围：卡片 52～112 dp、首屏开关 56～112 dp、展开行 74～112 dp、图标 16～36 dp、开关与流量 0～24 dp、流量与通知 0～40 dp、分隔线 0～4 dp、短横条长度 0～100 dp、短横条粗细 1～8 dp。

## 兼容性

| 项目 | 要求 |
| --- | --- |
| 机型 | 小米 2512BPNDAC（唯一实机验证机型） |
| 系统 | 澎湃 OS 3.0.312.0.WPACNXM / Android 16 |
| 控制中心样式 | **经典**控制中心，竖屏 |
| 框架 | LSPosed（或 Vector / JingMatrix fork），需 root + Zygisk |
| 作用域 | 只勾选 `com.android.systemui`（微信通知清理也不用给微信加作用域） |
| 最低 Android | minSdk 29（代码可用，但界面适配只在上述机型验证过） |

横屏仍沿用系统面板；其他系统版本、其他机型、其他改过面板结构的模块都可能不兼容。模块靠反射系统界面里的 `MiuiQSContainer`、`QSContent`、`MiuiQuickQSPanel`、`MiuiBrightnessMirrorController`、`StatusBarNotificationActivityStarter` 等类工作，系统更新把这些类改掉就会失效——失效时模块自动退回原生面板，不会黑屏。

## 编译需要的东西

| 依赖 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 17 | 源码用 Java 17 语法（`sourceCompatibility 17`） |
| Gradle | 8.5 | 仓库自带 wrapper，首次构建会自动下载 |
| Android SDK Platform | 34 | `compileSdk 34` / `targetSdk 34` |
| Android Build-Tools | 34.x | AGP 8.2.2 配套 |
| Android Gradle Plugin | 8.2.2 | 根 `build.gradle` 里声明 |
| Xposed API | `de.robv.android.xposed:api:82` | `compileOnly`，从不打进 APK，运行时由 LSPosed 提供 |
| 磁盘 | 约 2 GB | Gradle 缓存 + SDK + 构建产物 |
| 网络 | 能访问 `dl.google.com`、`repo.maven.apache.org`、`api.xposed.info` | 只用来拉依赖；`settings.gradle` 已把阿里云镜像排在前面 |

不需要 Android Studio，命令行就够。

## 编译

```bash
# 1. 指向 Android SDK（platform 34 已装好）
export ANDROID_HOME=/path/to/android-sdk     # Windows: setx ANDROID_HOME D:\apkbuild\android-sdk

# 2. 在仓库根目录
./gradlew :app:assembleDebug                  # Windows: gradlew.bat :app:assembleDebug

# 3. 产物
# app/build/outputs/apk/debug/app-debug.apk
```

也可以直接推送到 GitHub，Actions 会自动编译并把 `MistQS-debug` 传成构建产物（见 `.github/workflows/build.yml`）。

本地没有 wrapper 时，用系统 Gradle 8.5 生成一次：

```bash
gradle wrapper --gradle-version 8.5 --distribution-type bin
```

纯逻辑的手势与布局测试不依赖 Android 设备，源码在 `tests/`：

```bash
javac -d test-out tests/DragTest.java app/src/main/java/dev/mist/qs/RelativeDrag.java
java -cp test-out dev.mist.qs.DragTest

javac -d test-out tests/RangeTest.java tests/DragTest.java app/src/main/java/dev/mist/qs/LightRange.java app/src/main/java/dev/mist/qs/RelativeDrag.java
java -cp test-out dev.mist.qs.RangeTest
java -cp test-out dev.mist.qs.DragTest

javac -d test-out tests/StripTest.java app/src/main/java/dev/mist/qs/StripLayout.java
java -cp test-out dev.mist.qs.StripTest
```

## 部署到手机

1. 手机已 root，装好 LSPosed（Android 16 建议用 Vector / JingMatrix 维护版）。
2. 安装 APK：`adb install -r outputs/MistQS-1.9.1.apk`，或直接把 APK 拷到手机点安装。
3. 打开 LSPosed 管理器 → 模块 → 勾选「雾屿控制中心」→ **作用域只勾 `系统界面`（com.android.systemui）**，其他应用一个都不要勾。
4. 重启「系统界面」：LSPosed 里对该作用域点重启，或直接重启手机。状态栏和下拉面板会短暂消失，属正常。
5. 下拉通知栏，面板应该已经变成雾屿布局。想改尺寸或流量栏间距就打开「雾屿控制中心」应用，拖滑块 → 保存并应用 → 重新下拉查看。
6. 想退回原生：在 LSPosed 里停用模块 → 重启系统界面。

## 目录结构

```
app/src/main/java/dev/mist/qs/
├── Entry.java          入口，判断进程、挂 MiuiQSContainer / QSContent 的 hook，装载微信通知清理
├── Board.java          自绘面板：布局、绘制、手势分发、展开进度、磁贴状态、亮度量程换算
├── Details.java        长按详情页（Wi-Fi 列表、亮度、四路音量、静音定时）
├── ChatDismiss.java    微信会话通知清理（hook StatusBarNotificationActivityStarter）
├── UsageStrip.java     双卡移动数据用量（NetworkStatsManager 按订阅统计）
├── StripLayout.java    流量栏与分页圆点的 dp 几何（可脱离 Android 单测）
├── LightRange.java     亮度真实量程换算（可脱离 Android 单测）
├── LightPreview.java   MiuiBrightnessMirrorController 亮度预览代理
├── TileSync.java       NFC / 定位 状态同步（磁贴监听 + 系统广播）
├── RelativeDrag.java   滑条相对位移计算（可脱离 Android 单测）
├── Prefs.java          ContentProvider，向系统界面暴露 14 项尺寸与布局配置
└── Main.java           设置页（14 个滑块 + 保存 / 重置）
app/src/main/assets/xposed_init   声明入口类 dev.mist.qs.Entry
tests/                            不依赖设备的手势、量程、流量栏布局测试
```

## 已知限制

- 自绘控件没有逐项读屏支持，TalkBack 只能读到整块面板。
- 长按详情依赖系统接口，个别机型/版本可能点了没反应。
- 只在小屏竖屏验证；平板、折叠屏展开态、分屏未适配。
- 系统版本或别的模块改了 QS 面板结构时不兼容，需要重新适配。
- 流量栏只能读系统计量，无法按套餐扣费或免流规则修正；取不到分卡数据时显示横线，不拿整机流量顶替。
- 微信通知清理依赖渠道 ID、跳转入口等字段，微信改版后匹配不上的通知会保留。
- 应用没有自带启动图标资源（用的系统默认图标），后续可以补。

## 版本记录

| 版本 | 内容 |
| --- | --- |
| 1.0 | 首屏五开关 + 四列三行分页，行高可调，亮度/音量竖条 |
| 1.1 | 展开动效、翻页减速、按压回弹 |
| 1.2 | 深色模式配色、卡片边界对齐、一键等高 |
| 1.3 | 相对滑动滑条、图标尺寸独立可调 |
| 1.4 | 长按详情页 |
| 1.5 | 滑条联动、亮度每帧合并写入 |
| 1.6 | 深色网络卡片、NFC 双来源同步、亮度预览 |
| 1.7 / 1.7.1 | 网络图标蓝色圆底、定位服务状态同步与深色修正 |
| 1.8.1 | 亮度零刻度对齐设备最低亮度、快捷开关下方双卡流量栏 |
| 1.9 | 折叠面板去掉流量栏下方白条、微信会话通知清理 |
| 1.9.1 | 流量栏五项紧凑参数可调（间距、分隔线、短横条），隐藏后不占位 |

## 预编译产物

`outputs/` 目录只保留最新版本的安装包与源码包：

| 文件 | 说明 |
| --- | --- |
| `outputs/MistQS-1.9.1.apk` | 1.9.1 安装包（versionCode 13，包名 `dev.mist.qs`） |
| `outputs/MistQS-1.9.1-source.zip` | 1.9.1 完整源码包，含工程、测试与文档 |

## 免责声明

改系统界面有风险：可能导致下拉面板异常、状态栏消失，极端情况下影响开机后的系统界面。请确保自己会用 ADB、能进 recovery 或安全模式停用 LSPosed 模块，再动手。仅供个人折腾，本模块不对任何设备损坏或数据丢失负责。

MIT License
