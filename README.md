# WallFlip

[![License](https://img.shields.io/github/license/XiaoZhi/WallFlip)](LICENSE)
[![Android](https://img.shields.io/badge/Android-13%2B-green)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.20-blue)](https://kotlinlang.org)

一款 Android 自动换壁纸应用，支持定时切换、跟随系统深浅色模式自动更换壁纸。

## ✨ 功能

- **定时换壁纸** — 设定具体时间（如 08:00、18:00）自动切换壁纸
- **深浅色模式联动** — 跟随系统浅色/深色模式自动应用对应壁纸
- **多规则管理** — 创建多条换壁纸规则，早晨/中午/傍晚/夜间各一套
- **多壁纸源** — 支持本地图片、网络图片、纯色/渐变
- **动态壁纸** — 支持视频壁纸（静音慢放，iOS 风格）
- **双裁切编辑器** — 锁屏/桌面独立裁切，支持跨模式绑定
- **即时预览** — 一键预览并应用壁纸
- **HyperOS 设计语言** — 基于 MIUIX 组件库，毛玻璃效果、平滑圆角

## 📱 系统要求

- Android 13 (API 33) 及以上
- 仅支持 arm64-v8a 架构

## 🛠 技术栈

| 类别 | 技术 |
|------|------|
| 语言 | Kotlin |
| UI | Jetpack Compose + MIUIX（HyperOS 设计） |
| 架构 | MVVM，单 Activity + Compose Navigation |
| 数据库 | Room |
| 调度 | AlarmManager + WorkManager |
| 图片加载 | Coil 3 |
| 毛玻璃 | miuix-blur + Haze 2.0 |
| 平滑圆角 | miuix-shapes（G2 连续曲率） |
| 原生渲染 | OpenGL ES + EGL |

### MIUIX 组件库

本项目使用 [MIUIX](https://github.com/MIUI-Monet-Project/miuix) 作为 UI 组件库，提供 HyperOS 设计规范的组件和视觉效果：

- `miuix-ui` — 核心 UI 组件（Scaffold, TopAppBar, Card, Button, Dialog 等）
- `miuix-blur` — 毛玻璃纹理模糊
- `miuix-shapes` — G2 连续平滑圆角
- `miuix-preference` — 设置页组件
- `miuix-icons` — 扩展图标库

## 🚀 构建

### 环境要求

- Android Studio Hedgehog (2024.1) 或更高
- JDK 17+
- Android SDK 37
- NDK 30.0.14904198

### 构建步骤

```bash
# 1. 克隆仓库
git clone https://github.com/XiaoZhi/WallFlip.git
cd WallFlip

# 2. 配置 local.properties（指定 SDK/NDK 路径）
echo "sdk.dir=/path/to/Android/Sdk" > local.properties

# 3. 构建 Debug APK
./gradlew assembleDebug

# 4. 构建 Release APK（需要签名）
# 设置环境变量后构建：
#   WALLFLIP_RELEASE_STORE_FILE=/path/to/keystore.jks
#   WALLFLIP_RELEASE_STORE_PASSWORD=***
#   WALLFLIP_RELEASE_KEY_ALIAS=***
#   WALLFLIP_RELEASE_KEY_PASSWORD=***
./gradlew assembleRelease
```

## 🔧 权限说明

| 权限 | 用途 |
|------|------|
| `SET_WALLPAPER` | 设置系统壁纸 |
| `SCHEDULE_EXACT_ALARM` | 精确定时切换壁纸 |
| `POST_NOTIFICATIONS` | 通知权限（Android 13+） |
| `INTERNET` | 加载网络壁纸 |

## 📂 项目结构

```
app/src/main/java/com/xz/wallflip/
├── MainActivity.kt              # 单 Activity 入口
├── WallFlipApp.kt               # Application 类
├── data/
│   ├── model/                   # 数据模型
│   ├── local/                   # Room 数据库
│   └── repository/              # 数据仓库
├── domain/
│   ├── scheduler/               # 定时调度
│   └── wallpaper/               # 壁纸设置
├── navigation/                  # Compose 导航
└── ui/
    ├── theme/                   # 主题
    ├── home/                    # 首页
    ├── editor/                  # 规则编辑
    ├── picker/                  # 壁纸选择
    ├── settings/                # 设置页
    ├── about/                   # 关于页
    ├── welcome/                 # 欢迎页
    ├── components/              # 通用组件
    │   └── liquid/              # 液态玻璃交互组件
    └── demo/                    # 组件演示
```

## 📄 许可证

本项目基于 [MIT License](LICENSE) 开源。

本项目使用了以下第三方库：
- [MIUIX](https://github.com/MIUI-Monet-Project/miuix) — Apache 2.0
- [Haze](https://github.com/chrisbanes/haze) — Apache 2.0
- [Coil](https://github.com/coil-kt/coil) — Apache 2.0
