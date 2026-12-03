# 指定屏幕投屏改版

基于 NuoRan/GameScrcpy v2.3.0（42ae7c9d），分支 feature/display-picker。

## 使用

连接设备后，打开设备卡片的设置，在“投屏画面 / Mirrored picture”下找到“显示屏 / Display”下拉框，选择要投屏的显示屏。主屏为 0，其他屏幕按 Android 当前分配的 ID 和分辨率显示。设置只对当前设备生效。选择后如尚未应用，请重新启动该设备的投屏会话。

显示列表仅包含设备内屏和可投屏的虚拟屏，不列出实体外屏。默认“自动（优先 RedmiKPad 虚拟屏）”在每次配置投屏时查找当前的 `RedmiKPad-Extended`，找不到唯一匹配项时使用内屏。手动选“主屏”则始终使用内屏。画面和控制共用同一个实际显示 ID。

拔插后请重开投屏会话；自动模式无需记住旧编号，不保证投屏中无缝恢复。旧版保存的实体屏 ID 若仍可识别，将尝试匹配同尺寸的 `RedmiKPad-Extended`，否则使用内屏；建议把旧设置显式改为“自动”。

## 修改

- 在设备快捷设置中复用上游已有的 VideoDisplaySetting，增加屏幕选择入口。
- 监听设备详情/状态变化，刷新打开中的设置面板的显示列表。
- 修复 Android 服务端将所有同 shell UID 的虚拟屏都当成自己创建的屏幕而过滤的问题。现在仅过滤同 UID 且名为 GameScrcpy / gamescrcpy 的内部虚拟屏，保留 RedmiKPad-Extended 等其他扩展屏。
- 保持上游二进制协议不变，使用已有 video.displayId 设置与 ConfigureVideo.displayId。
- 添加界面测试、虚拟屏过滤单元测试和便携包构建任务。

## 构建

GitHub Actions：Display picker portable build。成功运行后，Artifacts 中的 GameScrcpy-2.3.0-display-picker-portable 包含便携 zip。

本地构建与测试见 CONTRIBUTING.md。需要 MSVC、Qt 6.12.1、JDK17 和 Android SDK。

当前验证结果：源码规则检查通过；本机改版服务端 release APK 构建成功；目标设备握手成功并返回显示 ID 0、2、20；指定 ID 20（虚拟扩展屏）成功编码 21 帧 2560×1440 H.264，指定 ID 2（实体外屏）成功编码 82 帧 2560×1440 H.264。Windows 便携包已由 GitHub Actions 构建成功，并已下载到 dist/GameScrcpy-2.3.0-portable.zip；压缩包包含 1507 个文件且完整性测试通过。由于本机离线 JUnit 缓存和 Maven TLS 下载受限，完整 JUnit 测试未能在本机完成；云端 Android 构建、Windows 编译、界面测试和 QML lint 均已通过。
