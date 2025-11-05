# Health Assistant Android 客户端

本仓库为 Health Assistant 的 Android 原生客户端，使用 Gradle（Kotlin DSL）构建，已适配网络与媒体读取权限，支持从启动页进入主界面，并包含登录、注册、个人信息、文章详情与收藏等页面。

- 前端仓库：[healthassistant_frontend](https://github.com/chenjunxixi/healthassistant_frontend)
- 后端仓库：[healthassistant_backend](https://github.com/chenjunxixi/healthassistant_backend)

## 功能概览（依据现有 Activity）

- 启动与导航：`SplashActivity`、`MainActivity`
- 账户体系：`LoginActivity`、`RegisterActivity`
- 个人中心：`PersonalInfoActivity`
- 内容浏览：`WebViewActivity`、`ArticleDetailActivity`
- 收藏夹：`FavoritesActivity`

Manifest 关键权限与特性（节选）：
```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
<uses-permission
    android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32" />

<application
    android:usesCleartextTraffic="true" ...>
    <!-- FileProvider 已配置 -->
</application>
```

说明：
- `usesCleartextTraffic="true"` 便于开发阶段访问 `http://` 后端；生产环境建议改为 HTTPS 并关闭明文流量
- Android 13+ 使用 `READ_MEDIA_IMAGES` 替代读存储权限；兼容旧版本时保留 `READ_EXTERNAL_STORAGE (maxSdkVersion=32)`

## 环境要求

- Android Studio（最新稳定版）
- Android SDK & 构建工具（版本以项目 `build.gradle.kts` 为准）
- 建议 JDK 17（随 Android Studio 安装）

## 本地运行

1. 克隆仓库并使用 Android Studio 打开
2. 同步 Gradle（首次会自动下载依赖）
3. 配置后端接口地址
   - 项目中通常会有 `BASE_URL` 或网络层配置（如 `ApiService`、`Retrofit` 或常量类）
   - 请在代码中搜索 `BASE_URL` 或相关配置，并修改为你的后端地址（开发环境常为 `http://10.0.2.2:8080` 供模拟器访问宿主机）
   - 如需通过构建字段传入，可在 `app/build.gradle.kts` 的 `buildConfigField` 中设置
4. 连接设备或启动模拟器，选择 `app` 运行 `Run 'app'`

提示（模拟器访问本机后端）：
- Android Emulator 访问宿主机：`http://10.0.2.2:<port>`
- 物理机真机调试：确保与后端在同一网络，或通过端口映射/内网穿透

## 构建

- Debug 构建
  ```bash
  ./gradlew assembleDebug
  ```
- Release 构建（需签名配置）
  ```bash
  ./gradlew assembleRelease
  ```

## 与后端联调

- 后端默认端口 `8080`，前后端接口建议以 `/api` 为前缀
- 开发期可使用明文 `http` 便于调试，生产请切换到 `https` 并移除明文流量许可
- 注意 Android 9+ 的明文流量限制（已通过 Manifest 放开开发期限制）

## 存储与文件访问

- 已配置 `FileProvider`，用于安全地在应用间共享文件 URI
- 如涉及拍照/相册选图，请处理 Android 10+ 存储权限与分区存储差异

## 目录结构（简要）

- `app/src/main/java/.../activity/` 各业务 Activity
- `app/src/main/AndroidManifest.xml` 权限与组件注册
- `app/src/main/res/` 资源（布局、图片、字符串等）
- 根目录 `build.gradle.kts`、模块 `app/build.gradle.kts` 构建脚本
- `gradle.properties`、`gradlew*` 构建配置与包装器

## 常见问题

- 模拟器无法访问本机后端：使用 `http://10.0.2.2:<port>` 而非 `localhost`
- 网络请求失败：检查 `BASE_URL`、后端是否启动、是否跨域/明文流量受限
- 权限相关崩溃：确认运行时权限是否在 Android 13+ 动态申请
