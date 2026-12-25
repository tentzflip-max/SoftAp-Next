# SoftAp Next

[English](README.md) · Android 11 及以上 · Modern Xposed API 102

[下载签名 APK](https://github.com/tentzflip-max/SoftAp-Next/releases/latest) · [更新记录](CHANGELOG.md)

通过 LSPosed 为 Wi-Fi 热点、USB、蓝牙、以太网和 Wi-Fi Direct 分别设置 IPv4 网关。

<img src="docs/light.png" width="280" alt="Light"> <img src="docs/dark.png" width="280" alt="Dark">

基于 [XhyEax/SoftApHelper](https://github.com/XhyEax/SoftApHelper/tree/331f17a5215e8f3e3e3414e512c9fa4aded3b10b) 的独立衍生项目。为不同共享类型配置网关，客户端地址由 Android DHCP 分配。

在 Galaxy Z Flip5（Android 17，LSPosed 2.2.3）上已验证热点网关、冲突回退、随机 MAC 轮换和 P2P GO 地址。USB、蓝牙、以太网及 DHCP 计费提示的实际报文仍待验证。截图展示未连接框架时的界面。

## 使用方法

1. 安装签名 APK，停用旧模块。新旧包的配置相互独立。
2. 在支持 API 102 的 LSPosed 中启用 Next，勾选系统框架和设备实际使用的 Tethering 包，重启设备。
3. 从桌面或 LSPosed 进入，选择共享类型，保存网关后手动重新开启对应共享。
4. 如需回退，停用 Next，恢复旧模块及其作用域并重启。

Wi-Fi、USB、蓝牙、以太网和 P2P GO 的默认网关依次为 192.168.43.1、192.168.42.1、192.168.44.1、192.168.45.1 和 192.168.46.1。RNDIS 与 NCM 共用 USB 配置。所有网段固定 /24，支持末位为 1–254 的私有地址。只检查本机其他活动接口，遇到冲突保留系统分配，不检查远端路由。

MAC 替换、5 GHz 信道与带宽锁定、阻止 IPv6 通告、隐藏 DHCP 计费标记均默认关闭。实际支持取决于硬件、地区、系统配置和厂商实现。Wi-Fi Direct 仅覆盖系统 Tethering 管理的 GO 路径。未提供 DHCP 地址保留功能。

全局开关用于隐藏系统 DHCP 服务发送的 DHCPv4 选项 43 中的 ANDROID_METERED 提示。适用于使用该服务的各种共享模式。重新开启共享并让客户端重新获取租约后，客户端仍可自行判断网络是否计费。随机 MAC 的轮换依赖系统发送热点关闭广播。

## 构建和兼容性

使用 JDK 21、Android SDK 37.0 和 Build Tools 37.0.0，设置 ANDROID_HOME 或 local.properties。

```sh
./gradlew testDebugUnitTest lintDebug assembleRelease
./gradlew installDebug
```

CI 输出未签名 APK。使用 apksigner 和自己的密钥签名，升级时沿用同一密钥。实机验证平台为 Android 17，其他 ROM 需逐一核对。模块不需要独立 root 守护。配置由 LSPosed 保存，最近接口地址仅为历史记录，框架连接不代表网关已经生效。

许可和来源见 [NOTICE](NOTICE)。
