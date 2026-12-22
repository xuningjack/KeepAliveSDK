# Jack KeepAlive SDK (`com.jack.keepalive`)

> 面向现代 Android 生态（Android 5.0 ~ Android 16/17+，API 21 ~ API 36）的**纯 Kotlin 2.2 合规多级自适应保活与后台调度框架**，零闭源第三方依赖，融合 **Google Jetpack/FGS 合规规范**、**Meta (Facebook) 前后台自适应节流与解耦 SPI**、以及 **字节跳动（ByteDance）IPC 防 ANR 异步治理与 OS 分层策略矩阵** 最佳实践。

---

## 一、模块划分与版权合规

| 模块 | 类型 | 包名 / `namespace` | 职责说明 |
| :--- | :--- | :--- | :--- |
| `:keepalive` | Android Library (AAR) | `com.jack.keepalive` | 核心保活与多级调度引擎：统一门面 `KeepAlive`、自适应三通道 `JobManager`、合规 `dataSync` 前台服务 `KeepAliveForegroundService`、系统级 `JobScheduler`、自主长连接 SPI `ILongLinkClient` 与原生定位 SPI `ILocationKeepAliveProvider`、健康度遥测中心 `KeepAliveMetrics`。 |
| `:app` | Android Application (APK) | `com.jack.keepalive.demo` | 实时诊断与接入演示宿主：展示 Android 13+ `POST_NOTIFICATIONS` 动态授权、电池优化白名单检测、双路轮询任务启停、模拟长连接 SPI 协同与实时遥测面板。 |

---

## 二、2026 Android 系统市场占有率与兼容性数理模型

结合 2026 年 Android 活跃设备版本分布统计（Android Studio Active Devices Telemetry & StatCounter）与 Google Play Target API 强制合规政策，本工程确立如下构建基线：

- **`minSdk = 21` (Android 5.0)**、`compileSdk = 36` / `targetSdk = 36` (Android 16)
- **构建链**：Gradle `8.13` + AGP `8.13.2` + Kotlin `2.2.20` + JDK `17` 字节码目标 + AndroidX

### 2.1 设备覆盖率概率模型

设全球活跃 Android 设备在各 API Level 上的概率分布为 $p(\text{api})$，则本 SDK 的累计设备覆盖率满足：

$$P_{\text{cover}}(\text{minSdk}=21) = \sum_{\text{api}=21}^{37} p(\text{api}) \ge 99.9\%$$

| Android 版本 | API Level | 活跃占比参考 | 关键系统管控特性 | 本 SDK 合规适配机制 |
| :--- | :---: | :---: | :--- | :--- |
| Android 17 | 37 | ~1.0%–10.9% | 前向兼容 FGS 配额与后台限制 | 无私有 API 反射，全面兼容 `ServiceCompat` 与 `onTimeout` |
| **Android 16** | **36** | **~25.4%–31.9%** | Google Play 强制 `targetSdk >= 36` 基线 | 完整 `compileSdk = 36` / `targetSdk = 36` 编译验证 |
| Android 15 | 35 | ~14.7%–16.0% | `dataSync` FGS 6 小时超时强杀 (`onTimeout`) | 显式重写 `onTimeout(startId, fgsType)` 主动停机并无损移交 `JobScheduler` |
| Android 14 | 34 | ~11.1%–15.3% | 强制 `foregroundServiceType`、精确闹钟默认拒绝、动态广播导出标志 | `ServiceCompat.startForeground` 声明 `dataSync`；精确闹钟自动降级；`ContextCompat.registerReceiver` |
| Android 13 | 33 | ~10.6%–11.8% | 新增 `POST_NOTIFICATIONS` 运行时权限 | 权限探测 `hasPostNotificationsPermission()` + Demo 动态申请示范 |
| Android 12 | 31–32 | ~6.9%–9.6% | 禁止后台启动 FGS (`ForegroundServiceStartNotAllowedException`)、`PendingIntent` 强制不可变 | 后台启动自动挂起排队至回前台补拉起；`PendingIntentCompatHelper` 统一 `FLAG_IMMUTABLE` |
| Android 10–11 | 29–30 | ~10.5%–11.7% | 后台启动 Activity 拦截（BAL）、后台定位独立权限 | API 29+ 自动熔断禁用 1 像素 Activity；定位严格校验 `ACCESS_BACKGROUND_LOCATION` |
| Android 5.0–9.0 | 21–28 | ~5%–8% | 原生支持 `JobScheduler` 与基础 Doze 模式 | 向下兼容至 API 21，旧设备支持按需开启 1 像素透明保活 |

---

## 三、核心架构数理模型

### 3.1 多通道并联冗余可靠性模型（Google + ByteDance 实践）

将调度与保活拆解为 4 个互补层级集合 $\mathcal{S} = \{\text{Coroutine}, \text{JobScheduler}, \text{Alarm}, \text{FGS}\}$。在给定系统版本 $\text{API}$ 与应用状态 $S_{\text{app}} \in \{\text{FG}, \text{BG}\}$ 下，若各通道在观测周期 $t$ 内的有效触发概率为 $R_i(t \mid \text{API}, S_{\text{app}})$，则多通道并联后的综合调度到达可靠性为：

$$R_{\text{sys}}(t) = 1 - \prod_{i \in \mathcal{S}} \Big(1 - R_i(t \mid \text{API}, S_{\text{app}})\Big)$$

### 3.2 前后台自适应指数退避节流函数（Meta 能耗平衡模型）

为避免应用进入后台或 Doze 模式后高频轮询导致系统限流、耗电告警甚至被 OEM 查杀，设请求周期为 $T_{\text{req}}$、前台下界 $T_{\min}^{\text{fg}}$、后台基础下界 $T_{\min}^{\text{bg}}$、后台连续触发次数为 $k \ge 0$、退避因子 $\beta \ge 1.0$、后台上界 $T_{\max}^{\text{bg}}$，则实际生效调度周期 $T_{\text{poll}}(k, S_{\text{app}})$ 定义为：

$$T_{\text{poll}}(k, S_{\text{app}}) = \begin{cases} \max\big(T_{\text{req}},\ T_{\min}^{\text{fg}}\big), & S_{\text{app}} = \text{FOREGROUND} \\[6pt] \min\Big(T_{\max}^{\text{bg}},\ \max\big(T_{\text{req}},\ T_{\min}^{\text{bg}}\big) \cdot \beta^{k}\Big), & S_{\text{app}} = \text{BACKGROUND} \end{cases}$$

当应用由后台切回前台时，立即复位 $k \leftarrow 0$ 并唤醒协程高精度节拍器。

### 3.3 多通道幂等去重时间窗约束

为防止协程、系统 `JobScheduler` 与 `AlarmManager` 在相近时刻并发唤醒同一 `jobId` 造成业务回调重复执行，定义去重阈值系数 $\alpha = 0.5$，仅当距上次有效派发的时间间隔满足以下不等式时才放行回调：

$$\Delta t_{\text{trigger}} = t_{\text{now}} - t_{\text{last}}(j) \ge \alpha \cdot T_{\text{poll}}(k, S_{\text{app}})$$

窗口内重复到达的通道事件被自动吸收并记入 `KeepAliveMetrics.deduplicatedTriggers`。

### 3.4 Android 15/16 `dataSync` 前台服务配额守恒

在 Android 15/16 (API 35/36) 上，`dataSync` 类型前台服务在任意 24 小时滚动窗口内总运行时长受系统上限 $T_{\text{quota}} = 6\text{ h}$ 约束：

$$\sum_{m} \Delta t_{\text{FGS}, m} \le T_{\text{quota}}$$

当系统下发 `Service.onTimeout(startId, fgsType)` 回调时，`KeepAliveForegroundService` 立即执行 `ServiceCompat.stopForeground` + `stopSelf(startId)` 释放配额，并无损交由 `JobScheduler`（`PollingJobService`）续接后续轮询，确保零 `RemoteServiceException` 崩溃。

---

## 四、总体分层架构与核心时序

### 4.1 分层架构图

```mermaid
flowchart TD
    Host["宿主应用 / :app 诊断控制台"] --> Facade["KeepAlive (统一门面)"]
    Facade --> Engine["KeepAliveEngine (IPC防ANR单线程隔离 + 生命周期协调)"]
    Facade --> JobMgr["JobManager (ConcurrentHashMap + 自适应退避 + 去重时间窗)"]
    Facade --> LongLink["LongLinkChannelManager (ILongLinkClient SPI)"]

    Engine --> Lifecycle["AppLifecycleMonitor (ProcessLifecycleOwner + 原子计数)"]
    Engine --> Legacy["KeepAliveActivity (API小于29生效 / API29+自动熔断)"]

    JobMgr --> L1["L1: Coroutines 进程内高精度节拍器"]
    JobMgr --> L2["L2: PollingJobService + PollingWakeUpJobService (JobScheduler)"]
    JobMgr --> L3["L3: AlarmManager (精确闹钟自动检测与Doze降级)"]
    JobMgr --> L4["L4: KeepAliveForegroundService (API34 dataSync + API35 onTimeout)"]

    L4 --> FgsHelper["ServiceForegroundHelper (API31后台挂起豁免 + ServiceCompat)"]
    L4 --> LocSpi["ILocationKeepAliveProvider (SystemLocationProvider SPI)"]
    JobMgr --> Metrics["KeepAliveMetrics (原子遥测指标中心)"]
```

### 4.2 前后台切换与 Android 15/16 FGS 超时移交时序

```mermaid
sequenceDiagram
    participant App as 宿主应用
    participant Facade as KeepAlive
    participant JobMgr as JobManager
    participant FGS as KeepAliveForegroundService
    participant Sys as Android System (API 35/36)

    App->>Facade: KeepAlive.init() & start(jobId, 5000ms)
    Facade->>JobMgr: 启动 L1 协程 + L2 JobScheduler + L3 Alarm
    JobMgr->>FGS: 前台豁免校验通过 -> startForeground(dataSync)
    Note over App,JobMgr: 应用退至后台 (k 递增触发指数退避)
    App-->>JobMgr: onAppForegroundChanged(false)
    JobMgr->>JobMgr: 切换后台退避间隔 T_poll(k, BG)
    Note over Sys,FGS: 达到 Android 15/16 6小时配额上限
    Sys->>FGS: onTimeout(startId, fgsType)
    FGS->>FGS: stopForeground + stopSelf(startId)
    FGS-->>App: onForegroundServiceTimeout(fgsType)
    Sys->>JobMgr: PollingJobService.onStartJob 持续无损续接轮询
```

---

## 五、快速接入指南（Kotlin）

```kotlin
val config = KeepAliveConfig(
    notificationTitle = "MyApp",
    notificationContent = "后台同步服务运行中",
    isReleaseMode = true,
    minForegroundIntervalMillis = 5_000L,
    minBackgroundIntervalMillis = 15_000L,
    backgroundBackoffMultiplier = 1.5,
    maxBackgroundIntervalMillis = 15 * 60 * 1_000L
)

val strategy = KeepAliveStrategy(
    enableForegroundService = true,
    enableJobSchedulerWakeUp = true,
    enableAlarmWakeUp = true,
    enableAdaptiveThrottling = true,
    enableOnePixelActivityOnLegacyOs = false,
    locationProvider = SystemLocationProvider()
)

KeepAlive.init(
    context = applicationContext,
    config = config,
    callback = object : IKeepAliveCallback {
        override fun onInitSuccess() {
            KeepAlive.start(applicationContext, jobId = 0, intervalMillis = 5_000L)
        }

        override fun onPollingJob(jobId: Int, intervalMillis: Long, triggerSource: String) {
            // 执行业务轮询或长连接心跳
        }
    },
    strategy = strategy
)
```

---

## 六、构建、单元测试与验证

```bash
# 运行核心数理模型与并发单元测试 + Android Lint + 生成 Debug/Release APK 与 AAR
./gradlew clean testDebugUnitTest lintDebug assembleDebug assembleRelease
```

构建产物位置：
- Debug APK：`app/build/outputs/apk/debug/app-debug.apk`
- Release APK：`app/build/outputs/apk/release/app-release-unsigned.apk`
- SDK AAR：`keepalive/build/outputs/aar/keepalive-release.aar`
