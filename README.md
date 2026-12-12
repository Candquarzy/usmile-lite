# usmile lite

面向笑容加 P20 PRO 的非官方 Android 客户端，仅供个人学习。采用 Kotlin、Jetpack Compose 和 Material 3 Expressive，无账号、广告或联网权限。

**当前版本支持真实 BLE 只读连接和本地交互预览。还不能把参数写入牙刷。**

## 试用

- 未连接时可直接体验调节。分别选择呵护、日常、强效，再点「自定义调节」。每种模式有咬合面、内外齿面两套参数。弧线调扫动，竖条调振动，点加减号可以微调。
- 预览支持设置刷牙时长、惯用手、旅行模式，查看示例报告和模拟更换刷头。0–100 是演示刻度，预览仅保留在当前界面会话内。点击「重置预览设置」可恢复示例。
- 唤醒牙刷，点击「连接牙刷」并授予附近设备权限。Android 11 及以下需要定位权限。先看名称匹配的候选项，必要时查看完整列表。请核实设备名称和地址尾号后再连接。
- 若系统已连接牙刷，即使牙刷停止广播，也可以选择带「手机已连接」标识的设备。连接后点「查看蓝牙服务」查看本机发现的服务，或点「预览调节」继续体验。应用切到后台时释放自己的连接。
- 固件升级、恢复出厂和设备解绑请继续使用官方 App。此版本不包含这些操作。

## 实机验证范围

在 Android 16 手机上验证过 P20 PRO 的连接与服务发现。在该设备上，Android 返回了 5 个服务，未包含标准设备信息服务（0x180A）或电量服务（0x180F）。因此不能直接读取标准型号、固件和电量。其他固件的结果可能不同。公开的服务标识和属性不能证明控制指令的含义。

实机只读取已知的标准字段。未读取时不填充示例值。预览状态与蓝牙回调隔离。

## 构建

使用 JDK 17、Android SDK Platform 37.0 和项目内 Gradle Wrapper。通过 Android Studio 设置 SDK 路径，或配置环境变量 `ANDROID_HOME`。最低 Android 8.0。

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
```

调试包位于 `app/build/outputs/apk/debug/app-debug.apk`。应用 ID 为 `com.candquarzy.usmilelite`，可与官方 App 并存。

## 资料

[笑容加 P20 PRO 产品页](https://www.usmile.com/cn/electrictoothbrush/newinfo.html?id=27) · [Android BLE 指南](https://developer.android.com/develop/connectivity/bluetooth/ble/ble-overview) · [Material Expressive Theme](https://developer.android.com/reference/kotlin/androidx/compose/material3/MaterialExpressiveTheme.composable) · [Bluetooth SIG Assigned Numbers](https://www.bluetooth.com/specifications/assigned-numbers/)
