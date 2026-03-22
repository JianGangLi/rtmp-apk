# Owncast 推流 APP

将手机屏幕 + 声音通过 RTMP 推流到 Owncast 服务器。

## 内置配置

| 参数 | 值 |
|------|----|
| 推流地址 | `rtmp://192.168.100.1:1935/live/abc123` |
| 分辨率 | 1280×720 |
| 帧率 | 30fps |
| 视频码率 | 2500 kbps |
| 音频码率 | 128 kbps |

## 构建 APK（用 Android Studio）

### 环境要求
- **Android Studio** Hedgehog（2023.1.1）或更新版本
- **JDK 17**（Android Studio 自带）

### 步骤

1. 打开 Android Studio → `File → Open` → 选择本项目文件夹
2. 等待 Gradle 同步完成（首次会自动下载依赖，需要科学上网约 2 分钟）
3. 点击顶部菜单 `Build → Build Bundle(s) / APK(s) → Build APK(s)`
4. 完成后点弹出提示的 **"locate"** 找到 APK 文件
   - 路径：`app/build/outputs/apk/debug/app-debug.apk`
5. 将 APK 传到手机安装（需要开启「允许安装未知来源应用」）

### 或者 直接运行到手机

1. 用 USB 连接手机，开启「USB 调试」
2. Android Studio 顶部选择设备 → 点击 ▶ Run

## 使用方法

1. 打开 APP
2. 授权「录音」权限
3. 点击绿色大按钮「▶ 开始推流」
4. 系统弹出「屏幕录制」授权提示 → 点允许
5. 推流开始，状态栏显示通知
6. 点「⏹ 停止推流」或通知栏「停止推流」结束

## 依赖库

- [RootEncoder by pedroSG94](https://github.com/pedroSG94/RootEncoder) — RTMP 推流核心

## 修改推流参数

编辑 `app/src/main/java/com/owncast/streamer/StreamService.kt`，修改 `companion object` 中的常量：

```kotlin
const val RTMP_URL   = "rtmp://192.168.100.1:1935/live/abc123"
const val VIDEO_W    = 1280
const val VIDEO_H    = 720
const val VIDEO_FPS  = 30
const val VIDEO_KBPS = 2500
const val AUDIO_KBPS = 128
```

## 注意事项

- 最低支持 Android 8.0（API 26）
- 系统内部声音捕获需要 Android 10+，部分厂商可能有限制
- 推流时保持 APP 在前台或通知栏存在，防止系统杀掉服务
