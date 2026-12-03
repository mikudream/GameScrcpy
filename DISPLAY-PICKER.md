# 指定屏幕投屏改版

基于 NuoRan/GameScrcpy v2.3.0（42ae7c9d），分支 feature/display-picker。

## 使用

连接设备后，打开设备卡片的设置，在“投屏画面 / Mirrored picture”下找到“显示屏 / Display”下拉框，选择要投屏的显示屏。主屏为 0，其他屏幕按 Android 当前分配的 ID 和分辨率显示。设置只对当前设备生效。选择后如尚未应用，请重新启动该设备的投屏会话。

设备的显示列表由服务端握手提供。设备重新连接后，设置面板会响应详情变化并刷新列表。拔插外屏后如果 Android 重新分配了 ID，应重新连接设备并从刷新后的列表选择；此改版不会根据旧 ID 自动猜测屏幕身份，也不承诺投屏中热插拔自动恢复。

当前设备曾识别到：主屏 0、实体外屏 2（2560×1440）、RedmiKPad-Extended 虚拟扩展屏 6（2560×1440）。这些编号不是固定值。

## 修改

- 在设备快捷设置中复用上游已有的 VideoDisplaySetting，增加屏幕选择入口。
- 监听设备详情/状态变化，刷新打开中的设置面板的显示列表。
- 修复 Android 服务端将所有同 shell UID 的虚拟屏都当成自己创建的屏幕而过滤的问题。现在仅过滤同 UID 且名为 GameScrcpy / gamescrcpy 的内部虚拟屏，保留 RedmiKPad-Extended 等其他扩展屏。
- 保持上游二进制协议不变，使用已有 video.displayId 设置与 ConfigureVideo.displayId。
- 添加界面测试、虚拟屏过滤单元测试和便携包构建任务。

## 构建

GitHub Actions：Display picker portable build。成功运行后，Artifacts 中的 GameScrcpy-2.3.0-display-picker-portable 包含便携 zip。

本地构建与测试见 CONTRIBUTING.md。需要 MSVC、Qt 6.12.1、JDK17 和 Android SDK。

当前验证状态以 Actions 最近运行结果为准。源码规则检查已通过；本机 Java 编译已通过，本机完整测试受离线 JUnit 缓存缺失影响。Windows 构建和真实设备投屏验证尚待完成。
