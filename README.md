# UM FloodWatch · Phase 1
解压后使用 Android Studio 的 Open 选择包含 settings.gradle.kts 的 UMFloodWatch 目录。使用 JDK 17、Android SDK Platform 35，接受 Gradle Sync。最低系统 Android 8.0（API 26）。首次同步需要联网下载 Android 插件与依赖。
Windows PowerShell 下运行 `.\gradlew.bat :app:assembleDebug`。macOS 或 Linux 下运行 `./gradlew :app:assembleDebug`。成功后在 Android Studio 选择模拟器或真机，点击 Run。
预期首页显示 UM FloodWatch 和 Development build · No live flood data。若编译失败，保留 Build Output 第一条错误。未配置 Firebase、Maps、登录、举报、AI 或推送，无需填写云端密钥。
本包不含 Git 历史。首次协作时在解压后的目录初始化 Git，确认 .gitignore 生效后再提交。不要提交凭据或个人资料。
