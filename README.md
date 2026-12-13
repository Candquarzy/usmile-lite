# usmile lite

面向笑容加 P20 PRO 的非官方 Android 客户端，仅供个人学习。采用 Kotlin、Jetpack Compose 和 Material 3 Expressive，无账号、广告或联网权限。

**支持通过蓝牙直接读取和修改 P20 PRO 设置。** 连接时无需让官方 App 保持运行。

## 颜色

点首页右上角的调色板展开「颜色」，再点标题或按返回键收起。明暗模式可选自动、浅色、深色和纯黑。自动模式跟随手机，纯黑模式保留有层次的卡片。

横向滑动色板选择强调色。Android 12 起默认根据系统强调色生成配色，旧版默认薄荷绿。所有版本均提供八种预设色。主题即时生效并保存在本机，重置牙刷预览不会改变主题。

「色彩风格」提供九种方案。柔和、中性、鲜艳、表现力支持切换 2025 与 2021 两套标准。其余五种风格使用 2021，切回兼容风格时会恢复之前选择的标准。

## 连接与调节

1. 唤醒牙刷，点「连接牙刷」，允许附近设备权限。Android 11 及以下需要定位权限。
2. 核对蓝牙名称和地址末尾，选择自己的牙刷。若牙刷已与手机连接，可以直接选择带「手机已连接」标记的设备。
3. 等待顶部显示「设备控制」。此时卡片显示牙刷返回的电量、模式、扫振参数和偏好。用「刷新设置」可重新读取。
4. 每次调整后等待「已同步」。应用收到回执后会再向牙刷查询。若返回值不符，页面显示实际值并提示核对。

| 设置 | 操作 |
| --- | --- |
| 清洁模式 | 点呵护、日常或强效直接切换，随后加载该模式的两种牙面参数 |
| 扫动和振动 | 点「自定义调节」，选择咬合面或内外齿面，左右拖动弧线调扫动，上下拖动竖条调振动，或用加减号微调。确认两个数值后点「同步到牙刷」 |
| 刷牙时长 | 在 2 到 4 分钟之间按 30 秒一档选择，再点「同步到牙刷」 |
| 惯用手、旅行模式 | 点选左手、右手或切换开关即可同步 |

咬合面和内外齿面各有 **91 组扫振组合**。两条刻度均为 10 档，大号数字表示设备参数，下方小字表示档位。调节扫动时会尽量保留振动档位，同一档对应的数值可能随扫动变化。

| 扫动档位 | 可选振动档位 |
| --- | --- |
| 1–7 | 1–10 |
| 8 | 1–8 |
| 9 | 1–7 |
| 10 | 1–6 |

弧线上的红段表示继续增加扫动会自动调低振动，竖条上的红段不可选。如果没有手动改过振动，在同步前将扫动拖回原位即可恢复原来的振动档位。

每次只同步一个牙面。切换牙面前请先同步或撤销调整。拖动时只更新界面，点击「同步到牙刷」后才写入，应用不会发送试振指令。

应用进入后台会释放蓝牙连接。若未发现牙刷，请唤醒它，退出可能占用连接的其他应用再试。若同步中断，请重新连接检查实际设置。应用不会自动重发。

## 适用范围

- 已在 Android 16 和一支 P20 PRO 上实测。与设备名称、服务特征或响应格式不匹配时，不开放设置写入。其他机型及固件未经验证。
- 两个牙面的组合均通过实机回执核对，官方 App 红色预警区的 9 组组合未开放。若某个牙面原值尚未收录，保留原值并限制该牙面的写入。
- 未连接时可用相同的十档控件进行本地预览。预览值、示例报告和刷头状态不会写入牙刷。应用不读取真实刷牙历史或刷头寿命，不提供固件更新、解绑和恢复出厂操作。
- 具体通信流程、读回规则和实测范围见 [P20 PRO 蓝牙设置说明](docs/P20-PRO.md)。

## 构建

使用 JDK 17、Android SDK Platform 37.0 和项目内 Gradle Wrapper。通过 Android Studio 设置 SDK 路径，或配置环境变量 `ANDROID_HOME`。最低 Android 8.0。

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
```

调试包位于 `app/build/outputs/apk/debug/app-debug.apk`。应用 ID 为 `com.candquarzy.usmilelite`，可与官方 App 并存。

## 资料

[笑容加 P20 PRO 产品页](https://www.usmile.com/cn/electrictoothbrush/newinfo.html?id=27) · [Android BLE 指南](https://developer.android.com/develop/connectivity/bluetooth/ble/ble-overview) · [Material Expressive Theme](https://developer.android.com/reference/kotlin/androidx/compose/material3/MaterialExpressiveTheme.composable) · [Bluetooth SIG Assigned Numbers](https://www.bluetooth.com/specifications/assigned-numbers/)
