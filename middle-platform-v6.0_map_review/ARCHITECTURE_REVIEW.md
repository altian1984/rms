# RMS 中间平台（middle-platform v6.0）架构分析与调度系统重构设计

> 分析对象：`D:\personal\middle-platform-v6.0_map_review`
> 工程规模：1204 个 Java 文件，单模块 Spring Boot 应用（`com.dao:middle-platform:6.0.1-SNAPSHOT`）
> 本文目的：沉淀现状架构事实 → 识别可复用设计与关键问题 → 给出新调度系统的目标架构、领域模型与演进路线。

---

## 0. 结论摘要（TL;DR）

**现状本质**：一个"单进程 + 全内存状态 + 多轮询线程 + 单体服务"的 AGV/AMR 仓储机器人调度平台（RMS/WCS）。业务覆盖订单池、自定义任务编排、任务分配打分、A* 路径规划、CBS/MAPF 交通优化、几何锁格、车辆适配器接入、地图/载具/储位/站点主数据、告警与 WebHook 推送。

**核心调度链路**：

```
外部订单/API
  → TaskOrder（订单池）
  → VehicleTask（任务池/pipeline）
  → 选车打分（TaskHoursStrategy 权重）
  → 资源预占（目标点/储位/载具/区域/充电桩）
  → 路径规划（A* + 分支路径 + CBS 重算）
  → 逐格锁格（几何锁，按优先级）
  → 下发车辆（VDA5050 Order/Action，经 Adapter SPI）
  → 车辆回执/节点到达事件
  → 步骤推进 → 任务完成/取消/异常
```

**主要架构问题**：

| # | 问题 | 影响 |
|---|------|------|
| 1 | 调度状态只存在 JVM 内存（`CommonSiteMemory` 4951 行），DB 只是写后历史 | 无法水平扩展；重启恢复慢且脆弱；单点故障 |
| 2 | 单活部署（Mongo `DaoLock` 抢锁，50s 轮询） | 无真正 HA；故障切换靠重启；资源利用率低 |
| 3 | 轮询驱动（锁格 5ms、准备 10ms、执行 100ms），而非事件驱动 | CPU 空转、尾延迟不可控、吞吐上限低 |
| 4 | 上帝类：`TaskService` 2856 行、`TaskPathService` 2217、`AbstractTaskHandler` 2260、`AbstractTaskPoolHandler` 2058、`TrafficLockHandler` 1869 | 难理解、难测试、改动风险高 |
| 5 | 状态隐式分散：任务状态、锁状态、车辆状态被多处直接改写 | 状态机不闭合，异常分支多，难审计 |
| 6 | 通过 `SpringUtil.getBeanByName("vehicleTask"+item)` 约定式查找策略 | 编译期不可见，插件/扩展容易静默降级 |
| 7 | `TaskOrder` 与 `VehicleTask` 两套任务概念并存、职责重叠 | 语义混乱，链路长，性能与一致性成本高 |
| 8 | 通信面混合：STOMP/WebSocket、WebHook、REST、RabbitMQ 依赖残留 | 消息无持久化/无幂等/无投递保证 |
| 9 | 测试极少（`src/test` 仅 10 个文件，多为示例/main），核心算法无回归保护 | 重构不敢动，技术债累积 |
| 10 | Java 8 + Spring Boot 2.2（已 EOL）+ Vert.x 4.2 | 安全补丁、生态与人才约束 |

**重构建议一句话**：以"**站点分区 + 显式状态机 + 事件驱动（叠加确定性 tick）+ 资源预约（Reservation/Lease）+ 可插拔策略 + 可靠命令通道**"为核心，按限界上下文拆分服务，用绞杀者模式（Strangler Fig）分阶段替换，而不是在原单体上继续加线程。

---

## 1. 工程现状

### 1.1 技术栈

| 层 | 选型 | 说明 |
|----|------|------|
| 语言/运行时 | Java 8 | `pom.xml` 中 `java.version=1.8` |
| 应用框架 | Spring Boot 2.2.6 | Web / Actuator / Freemarker / AOP / Cache / AMQP / Mail |
| 异步/网络 | Vert.x 4.2.7 | core / web / web-client / stomp / mqtt；所有站点循环跑在 Verticle 上 |
| 持久化 | MongoDB（Spring Data Mongo 3.11 驱动） | 主数据、任务、历史、统计、锁记录 |
| 时序/指标 | InfluxDB（influxdb-client + dropwizard metrics） | 性能指标、日志上报 |
| 规则/脚本 | MVEL、Nashorn、Groovy | 任务参数替换、动作脚本、动态校验 |
| 设备接入 | Modbus4j、S7（moka7）、jssc 串口 | PLC/电梯/输送线/充电桩 |
| 内部依赖 | `entity-center`、`collision`、`mapf` | 领域实体、几何碰撞、A*/MAPF 图算法（`com.dao.mapc`、`com.dao.collision3`） |
| 分布式锁 | ShedLock（Mongo provider）+ 自研 Mongo 抢锁 | 定时任务锁 + 进程单活锁 |
| 缓存集群 | Hazelcast（仅单处使用） | 未形成体系 |
| 构建/部署 | Spring Boot fat jar + `PropertiesLauncher` + `./plugin`；K8s（单副本）；GitLab CI 目录热更 | 见根目录 `deployment.yml`、`.gitlab-ci.yml` |

### 1.2 包结构与规模

| 包 | 文件数 | 职责 |
|----|-------:|------|
| `traffic` | 126 | 锁格、交通策略、急停、逻辑区、热力图、CBS/MAPF、死锁检测/消解 |
| `sso` | 120 | 用户/角色/菜单/站点/多语言/认证授权 |
| `task` | 85 | 任务生命周期、任务池、策略、限流、快任务、路径历史 |
| `vehicle` | 82 | 车队、车辆状态、适配器 SPI、仿真 |
| `common` | 67 | 日志、线程池、定时任务、Topic、锁、注解 |
| `scene` | 55 | 自定义任务 DSL 运行时、充电/分拣场景 |
| `external` | 51 | 对外开放 API v1/v2（版本路由） |
| `webhook` | 43 | 事件注册、映射、推送（任务/车辆/告警/急停） |
| `charger` / `resource` / `statistic` | 40 / 39 / 36 | 充电、资源组与锁、统计报表 |
| `station` / `load` / `storage` | 29 / 26 / 16 | 站点、载具、储位 |
| `matrixMap` | 15 | 地图/Layout/矩阵图/作用域/缓存 |
| `init` | 15 | 进程抢锁、内存恢复、启动编排 |
| `memory` | 10 | `CommonSiteMemory`（站点内存态）、`GlobalMemory` |
| `vertx` | 13 | Verticle 轮询框架、STOMP over WebSocket |
| `plugin` / `classloader` | 4 / 9 | 插件热加载、自定义类加载、代码保护 |
| 其他 | — | alert、device、estop、sfe4j（日志浏览器）、simulator、metrics 等 |

### 1.3 运行时拓扑

```
                       ┌──────────────────────── K8s / VM ────────────────────────┐
 浏览器/PDA ──HTTP──▶  │  middle-platform (单副本, 8088)                          │
 外部 WMS/ERP ─HTTP─▶  │   ├─ Spring MVC（87 个 Controller，/dao/**、/dao/interface/**）
                       │   ├─ Vert.x EventLoop + Worker（每站点多条周期任务）
                       │   ├─ 调度内存：CommonSiteMemory（siteId → 全量状态）
                       │   ├─ CBS/MAPF Worker Verticles（路径/优先级/热力/死锁）
                       │   ├─ STOMP over WebSocket（UI/Adapter 消息总线）
                       │   └─ Adapter SPI → 车辆/充电桩/PLC/电梯/输送线
                       └───────┬──────────────────────┬─────────────────────────┘
                               │                      │
                        MongoDB（主数据+任务+历史）   InfluxDB（指标）
```

**启动与单活选举**（`init/SiteLockService.java`）：

1. `MongoDataInit`（`CommandLineRunner`）调用 `startSiteLock()`。
2. 后台线程每 50s 通过 Mongo `DaoLock` 抢 `SITE_LOCK`（租约 70s，key 为本机 URL）。
3. 抢锁成功 → `lockSuccessInit()` → 全量恢复各 site 内存（任务/订单/站点任务/告警/车辆/地图/几何锁）→ `initThread()` 启动周期线程。
4. 抢锁失败 → `systemLock=false`，仅提供只读/管理界面，所有调度循环直接空转。
5. 其他实例始终待命，主实例释放租约后由下一实例接管（无状态复制、无热备内存）。

### 1.4 站点循环（每 site 一组 Verticle，`SiteLockService#initThread`）

| 线程 Key | 周期 | 作用 |
|----------|-----:|------|
| `LOCK` | **5 ms** | 交通锁格 + 下发（`TrafficManager.doTaskLoop`） |
| `TASK_PREPARE_LOOP` | 10 ms | 任务池预分配/选车打分（`TaskManager.doPrepareLoop`） |
| `TASK_EXECUTE_LOOP` | 100 ms | 执行池任务执行/路径构建（`TaskManager.doExecuteLoop`） |
| `TASK_ORDER_PREPARE_LOOP` | 100 ms | 订单池准备 |
| `TASK_ORDER_EXECUTE_LOOP` | 100 ms | 订单池执行 |
| `ADAPTER_TASK_HANDLE_LOOP` | 50 ms | 按车辆分发适配器计算（`AdapterTaskDistributeHandler`） |
| `STATION` / `STATION_TASK` | 100 / 500 ms | 站点代理与站点任务 |
| `DEVICE_STATUS` | 500 ms | 设备状态推送 |
| `SYSTEM_ACTION` | 100 ms | 系统动作 |
| `VEHICLE_UI` / `ALERTCENTER_PUSH` / `WEBHOOK_VEHICLE_PUSH` | 100 / 1000 / 300 ms | UI 与告警推送、WebHook 变化检测 |

> 实现方式：`VerticleService#addVerticle` 注册一个 Worker Verticle，并用 `vertx.setPeriodic` 向 EventBus 投递时间戳；`VerticleAbstractHandler` 通过 `localConsumer` + `isRunning` 防重入执行（`vertx/VerticleAbstractHandler.java:171-237`）。这是"伪定时任务 + 手写节流"，不是真正的事件驱动。

---

## 2. 调度核心链路（现状）

### 2.1 关键领域对象

| 对象 | 位置 | 语义 |
|------|------|------|
| `TaskOrder` | `orderpool/TaskOrder.java` | 客户/上游订单，含订单号、批次、优先级、目标、任务列表、状态 |
| `VehicleTask` | `task/entity/VehicleTask.java` | 调度任务（含 customCode、步骤、车辆、资源、状态、优先级） |
| `CustomTask` | `scene/custom/entity/CustomTask.java` | **任务模板 DSL**（开始/动作/前置动作/等待动作/执行序列/结束） |
| `PathActionTask` | `traffic/PathActionTask.java` | 路径动作任务（VDA5050 `OrderNode`/`OrderEdge`、分支路径、锁索引、状态） |
| `CommonSiteMemory` | `memory/CommonSiteMemory.java` | 站点运行时状态容器（任务池、执行池、锁、车辆、载具、站点、限流等 100+ 集合） |
| `Cell/Station/Storage/Load/Charger` | `matrixMap`、`station`、`storage`、`load` | 地图节点、站点、储位、载具、充电桩等资源 |
| `VehicleInfo/Vehicle/VehicleModel` | `vehicle`、内部依赖 | 车辆实时状态、车辆主数据、车型适配能力 |

### 2.2 任务状态（观测值）

`VehicleTask` / `PathActionTask` 使用内部依赖中的 `com.dao.entity.path.TaskStatus`，代码中实际出现：
`New → Prepare → Executing → Wait / Pause → Finished / Cancelled`，以及路径级的 `Cancel / Cancelling / ReLoad / ReLoading`。
状态并未由单一状态机驱动，而是分散在 `TaskService`、`AbstractTaskHandler`、`TaskDispatcher`、`TrafficLockHandler`、适配器回调中直接赋值。

### 2.3 主流程（8 个阶段）

```mermaid
sequenceDiagram
    autonumber
    participant EXT as 外部系统/UI
    participant API as External API / TaskController
    participant ORD as 订单池 TaskOrder
    participant SUB as 任务提交 CustomTaskService
    participant PRE as 准备循环(10ms)
    participant EXE as 执行循环(100ms)
    participant TRF as 锁格循环(5ms)
    participant VEH as 车辆/Adapter

    EXT->>API: sendOrderTasks / runCustomTask / carryLoad
    API->>ORD: 创建/校验订单，生成 TaskOrder
    ORD->>SUB: 订单转任务（build + submit + 限流）
    SUB->>PRE: 进入 pipelineTaskMap
    PRE->>PRE: 可用车辆筛选 + 资源快照
    PRE->>PRE: 候选(车×资源)打分 + 排序 + 资源预占
    PRE->>EXE: 转入 executeTaskMap（Executing）
    EXE->>EXE: 生成步骤路径（A*/分支/CBS）
    EXE->>TRF: 生成 PathActionTask 并申请锁格
    TRF->>TRF: 按优先级逐格加锁/冲突避让/死锁处理
    TRF->>VEH: 下发 VDA5050 Order（含 Actions）
    VEH-->>TRF: 节点到达/动作完成/取消回执
    TRF->>EXE: 推进 step / 结束任务
    EXE->>ORD: 任务完成 → 订单推进/关闭
```

关键代码入口：

- 提交分发：`task/TaskDispatcher.java:51-89`（按 `vehicleTask.item` 找 `TaskHandlerBase`，找不到回退 `CUSTOM`）。
- 任务提交：`scene/custom/CustomTaskHandler.java:76-150`（限流 → 预处理 → 指定车/选车 → `prepare`）。
- 准备循环：`task/AbstractTaskPoolHandler.java:162-440`（车辆筛选、资源快照、逐任务预分配）。
- 打分：`task/AbstractTaskPoolHandler.java:743-884`。
- 执行：`task/AbstractTaskPoolHandler.java:713-729`（`vertx.executeBlocking`）。
- 锁格：`traffic/TrafficManager.java:38-58` → `traffic/TrafficLockHandler.java:163+`。
- 结束：`task/AbstractTaskHandler.java:289-329`（步骤推进/释放资源/落历史）。

### 2.4 分配算法（现状）

`AbstractTaskPoolHandler#computeTaskScore`（763-877）的核心公式：

```
score = taskPriorityCoef × jobPriority
      + createTimeCoef  × (now − createTimeMs)
      + batteryCoef     × battery
      + vehicleGroupScore
      + distanceScore(vehicle → 首个动作资源点的 A* 路径代价)
      − waitVehicleTimeCoef × waitTime
```

- 权重来自 `TaskHoursStrategy`（按站点/时段生效）：优先级、创建时间、距离、等待时间、电量、是否使用工作车/休息车、等待出车时间等。
- 候选空间：可用车辆 × 资源候选（储位/目标点/载具/资源组/站点），逐个计算后排序，取最优组合预占。
- 车辆筛选条件：车型存在、状态非 Connecting/Error、工作车/休息车策略、充电策略（最短充电时长、打断电量阈值、满充不可打断）、最低电量/电压、指定车约束。
- 限流：`TaskLimiter`（按任务/资源/时间窗）在提交与准备阶段两次校验。
- 排序：任务优先级 + 创建时间 + 车辆组优先级（`sortVehicleGroup`、`sortTask`）。

**特点**：贪心 + 线性打分，无全局最优；无公平性/饥饿保护（仅创建时间系数）；候选空间大时 CPU 开销随"任务数 × 车辆数 × 资源数"增长。

### 2.5 任务模板（CustomTask DSL）

`CustomTask` 本质是一个**版本化的工作流配置**（存 Mongo `DaoCustomTask`）：

- `customStart`：指定车辆/资源组、限速、回程区、约束。
- `customActions`：有序动作节点。每个节点包含：目标资源（Cell/Storage/Load/Station/Group）、路径编程（`VehicleAction`）、前置条件（`CustomCheckParam`）、参数替换（MVEL/脚本）、资源确认与释放时机（`LockTime`）、锁时机、动作优先级、是否可打断、插件/脚本/程序片段。
- `customPreActions` / `customWaits`：前置原子动作、等待动作（如等待电梯/输送线/站点就绪）。
- `customExecuteSequenceMap`：步骤分组与并发/串行序列。
- `customEnd`：结束动作与回程。
- `customPodStatus` / `globalParam`：载具状态与全局参数。

运行时由 `CustomTaskHandler` + `AbstractResourceService` + `CustomTaskDispatcher` 解释执行；资源选择、锁时机、脚本均由配置驱动。

### 2.6 交通管制与锁格（现状）

- **锁的对象**：几何占用（车身/载具的矩形/圆形投影）+ 逻辑节点，锁级别如 `FROCK`、目标点、储位、载具、区域、充电桩、站点。
- **锁粒度**：`PathActionTask.orderNodes` 上逐节点推进，维护 `startIndex/endIndex`、`arriveCurrentCellTime`、`branchOrderNodes`（预生成分支路径）。
- **优先级**：`CBSData.lockPriorityMap` 给出车辆优先级；`TrafficLockHandler` 每轮按优先级排序（`getPriorityByPathActionTask`）。
- **冲突处理**：
  - 抢锁失败 → 等待/换分支路径/重算路径。
  - 车辆上报 `nochange`（前方被堵）→ `TaskDispatcher.reExecute` 记录路径历史并重规划。
  - 死锁：`DeadLockCheckVerticle` 检测、`DeadLockResolveVerticle` 消解。
  - 急停：`EStop` 区域内的车辆停止锁格并等待安全信号。
- **CBS/MAPF**：`traffic/cbs/CBSManager` 启动多组 Worker Verticle：`AStarPlanner`/`CBS`/`ConflictDetector`（算法）、`CBSPathActionVerticle`、`CBSRecalculatePathVerticle`、`LockPriorityVerticle`、`CellHeatVerticle`、`VehiclePathOptimizerVerticle`、`TimeEstimateVerticle`、`SortRecalculatePathVerticle`、死锁检测/消解。用于多车路径冲突搜索、动态代价、热力图与优先级计算。
- **锁记录**：`TrafficLockRunningLogDTO`、`DaoLog`/`LockLogRecordInfo`，用于审计与回放。

> 这是本系统最有价值、也最复杂的部分：**"路径规划"与"锁格准入"分离**，锁格是最终仲裁者。重写时应保留这个边界，但把"逐格抢锁"升级为"时空预约（Reservation/Lease）"。

### 2.7 车辆接入与协议

- **协议模型**：VDA5050（`OrderNode`、`OrderEdge`、`VehicleAction`、`ActionState`、`NodeState`），路径即 Order。
- **适配器 SPI**：`vehicle/adapter/AdapterTaskBuildInter`、`AdapterTaskFeedbackInter`、`AdapterVehicleStatusInter`、`AdapterInfoInter`、`AdapterInter`、`AdapterFileHandlerInter`；实现按 `adapterType` 从 Spring 容器按名获取（`TaskBuildService#getAdapterTaskBuild`）。
- **下发通道**：`TaskBuildService#sendPath/cancelTask` → Adapter → 车辆；消息面为 STOMP over WebSocket（`MessagePub#sendString` → `STOMPoverWebsocket.sendToTopic`），并同步触发 WebHook 推送。
- **状态回传**：车辆注册/心跳/状态/任务反馈经 Adapter 回调进入 `VehicleService`、`TrafficLockService`、`TaskDispatcher`；`WebHookPushService` 做变化检测后推送外部。
- **其他设备**：PLC（S7/Modbus）、电梯、输送线、充电桩、分拣机，均有独立 Adapter/Service。

### 2.8 持久化与恢复

- **Mongo 集合（部分）**：`DaoVehicleTask`、`DaoPathActionTask`、`DaoTaskOrder`、`DaoTaskOrderDetail/History`、`DaoCustomTask`、`DaoStationTask`、`DaoLock/DaoLockDetail`、`DaoTaskLog/History`、`DaoAlertCenter/History`、`DaoMatrixMapHistory`、`DaoTaskHoursStrategy`、`DaoTrafficStrategy`、`DaoTaskLimiter`、`DaoChargeRecord`、`DaoRegisterMessage` 等 60+。
- **内存为主、DB 为辅**：运行期以 `CommonSiteMemory` 为准；每次状态变化异步/同步落库；启动时 `SiteLockService#allCommonSiteMemoryInit` 从 DB 恢复活动任务、订单、站点任务、锁、告警，并重建几何锁系统与地图缓存。
- **归档**：`DataPeriodService` 定时备份/清理历史（`ScheduleTaskService` 30 分钟巡检）。
- **指标**：Dropwizard Metrics → InfluxDB；`DaoMetricsTime`、`DaoLog` 记录线程与锁耗时。

### 2.9 对外集成面

| 面 | 入口 | 说明 |
|----|------|------|
| 外部业务 API | `external/V1`、`external/V2`（`/dao/interface/{version}`） | 下单、取消、恢复、释放、查任务/车辆/载具/储位/站点、更新主数据 |
| 平台管理 API | 87 个 Controller 文件（`/dao/task`、`/dao/traffic`、`/dao/vehicle`、`/dao/matrixMap`、`/dao/memory`…） | 配置、监控、运维、调参 |
| 实时推送 | STOMP over WebSocket Topic（`ui_monitor_vehicle.*` 等） | UI 大屏、地图、车辆实时状态 |
| 事件回调 | WebHook 注册/映射 + `MessagePushInterface` SPI | 任务状态、车辆、告警、急停、设备 |
| 快速接口 | `FastApi`/`DataApi` | 可配置的快捷查询/导入接口 |
| 插件 | `plugin` + `classloader`（`CustomClassLoader`、`CoreLoader`） | 现场定制逻辑热加载 |
| 动态脚本 | Nashorn/Groovy/MVEL | 任务参数、校验、动作编排 |

---

## 3. 现状评估

### 3.1 值得保留/借鉴的设计

1. **路径与准入分离**：规划产生 `PathActionTask`，交通层决定能否下发；这是多车安全调度的正确边界。
2. **策略可插拔（概念正确，实现待改）**：任务策略、交通策略、适配器、资源服务、插件均有 SPI/Bean 扩展点。
3. **配置驱动的工作流 DSL**：`CustomTask` 把"业务步骤"从代码中抽象出来，现场可配置，方向正确。
4. **VDA5050 协议抽象**：路径/动作模型与车辆厂商解耦。
5. **站点分区内存**：`siteId → CommonSiteMemory` 天然支持多仓隔离；新架构应保留"按站点/区域分区"的思路，但改为**可独立部署的分区**。
6. **完整的可观测/审计素材**：任务日志、路径历史、锁日志、车辆报告、指标，为重建与回放提供数据基础。

### 3.2 关键问题与证据

| 问题 | 证据 | 后果 |
|------|------|------|
| 内存即真相 | `CommonSiteMemory` 4951 行、100+ 并发集合；`CommonSiteMemoryManager` 仅按 siteId 持有 | 无法多实例；恢复依赖全量扫描；OOM 风险 |
| 单活 | `SiteLockService#startSiteLock` 每 50s 抢 Mongo 锁；`systemLock` 关闭即空转 | 无毫秒级故障切换；主备不同步 |
| 轮询风暴 | 锁格 5ms、准备 10ms、执行/订单 100ms、适配器 50ms（`SiteLockService:1467-1491`） | 空转 CPU、抖动、延迟不可控 |
| 上帝类 | `TaskService` 2856、`TaskPathService` 2217、`AbstractTaskHandler` 2260、`AbstractTaskPoolHandler` 2058、`TrafficLockHandler` 1869 | 认知与变更成本极高 |
| 隐式状态 | 多处直接 `setTaskStatus`；`TaskSyncAspect` 仅对带注解方法做 `synchronized(taskId)`（`task/TaskSyncAspect.java:48-70`） | 竞态与不一致；异常路径漏释放资源 |
| 约定式扩展 | `SpringUtil.getBeanByName(Constant.VEHICLE_TASK+item)`（`TaskDispatcher.java:51-61`） | 配置错误静默回退，难排查 |
| 双任务模型 | `TaskOrder` 与 `VehicleTask` 职责重叠，链路需两次状态推进 | 复杂度与延迟翻倍 |
| 无可靠消息 | STOMP 主题、WebHook 均无持久化/重试语义；`needAck` 仅在内存 | 断连丢事件；车辆/UI 状态漂移 |
| 配置分散 | yml + Mongo `FormTemplate` + JSON 模板 + 代码常量 | 环境漂移、难版本化 |
| 测试缺失 | `src/test` 仅 10 个文件，其中 DAG/CBS 为示例 | 重构无回归保护 |
| 技术栈老化 | Java 8 + Boot 2.2（2021 年停止维护） | 安全与生态风险 |

### 3.3 性能与容量观察

- 单站点循环固定开销：`1/5ms + 1/10ms + 3/100ms + 1/50ms ≈ 235 次/秒` 的空轮询（不含 CBS 内部定时器与 1000ms 级推送）。
- 准备阶段复杂度：`O(任务数 × 可用车辆 × 资源候选)`，且每次候选都要跑 A* 距离（虽有缓存，仍随规模放大）。
- 锁格阶段对全量 `PathActionTask` 排序并逐节点几何计算；站点车辆数上百时是主要 CPU 热点。
- 历史数据全量落 Mongo 且定期归档，缺少冷热分层与查询模型。

---

## 4. 目标架构（新调度系统）

### 4.1 设计原则

1. **分区自治**：以 `Site`（必要时 `Area/Floor`）为调度分区，每个分区由**唯一 Leader 调度器**拥有；分区之间无共享内存，只有事件与主数据。
2. **状态显式化**：所有聚合（Job/Step/Assignment/Reservation/Command/Vehicle）都有**显式状态机 + 版本号（乐观并发）**；禁止跨服务直接改状态。
3. **事件驱动 + 确定性 tick 混合**：外部事件即时触发；规划/分配以固定节拍（如 100–200ms）批量执行，兼顾实时性与全局优化。
4. **规划与准入分离**：Routing 只"提议"路线；Traffic 通过**时空预约**"准入"；Vehicle Gateway 只负责"可靠送达命令"。
5. **策略即插件**：分配打分、路由代价、交通优先级、适配器、工作流节点都通过**版本化 SPI + 配置**注入，编译期可见、可回放。
6. **可回放/可对账**：事件日志 + 快照；重启后通过"期望状态 vs 车辆上报状态"对账恢复。
7. **渐进替换**：用 ACL（防腐层）包住旧系统，双写/影子运行，按站点灰度切换。

### 4.2 限界上下文（Bounded Contexts）

```mermaid
flowchart LR
    subgraph 接入
      API[Order Intake API<br/>REST/WebHook]
      VG[Vehicle Gateway<br/>VDA5050/Adapter SPI]
    end
    subgraph 调度核心
      ORC[Job Orchestrator<br/>模板/步骤/状态机]
      ALLOC[Allocation Service<br/>候选/打分/优化]
      ROUTE[Routing Service<br/>A*/CBS/代价模型]
      TRAF[Traffic Control<br/>预约/死锁/急停]
    end
    subgraph 主数据与控制面
      MD[Fleet & Master Data<br/>车辆/载具/储位/站点]
      MAP[Map & Topology<br/>版本化地图]
      CP[Control Plane<br/>策略/模板/插件/RBAC]
    end
    subgraph 数据与观测
      EV[(Event Log)]
      DB[(State Store)]
      TS[(Telemetry)]
    end

    API --> ORC
    ORC --> ALLOC --> ROUTE --> TRAF --> VG
    VG --> ORC
    MD --> ALLOC
    MAP --> ROUTE
    MAP --> TRAF
    CP --> ORC & ALLOC & ROUTE & TRAF
    ORC & ALLOC & TRAF & VG --> EV
    ORC & ALLOC & TRAF --> DB
    EV --> TS
```

| 上下文 | 职责 | 关键聚合 |
|--------|------|----------|
| Order Intake | 接单、校验、幂等、订单→Job 分解 | `Order`, `OrderLine` |
| Job Orchestrator | 作业模板实例化、步骤依赖、超时/补偿、优先级/抢占 | `Job`, `Step`, `JobTemplate` |
| Allocation | 候选生成、约束过滤、打分、全局/局部优化、资源预占 | `Assignment`, `AllocationBatch` |
| Routing | 路网、A*/CBS/MAPF、动态代价、重规划 | `Route`, `RouteSegment`, `RoutePlan` |
| Traffic Control | 时空预约/租约、优先级、死锁检测与消解、急停、区域管制 | `Reservation`, `TrafficLease`, `ZonePolicy` |
| Vehicle Gateway | 命令下发/回执/超时/重试/对账、适配器隔离、仿真 | `VehicleCommand`, `VehicleState` |
| Fleet & Master Data | 车辆/车型/能力、载具、储位、站点、充电桩 | `Vehicle`, `Load`, `Storage`, `Station` |
| Map & Topology | 地图版本、节点/边、区域/作用域、坐标系 | `MapVersion`, `Node`, `Edge`, `Area` |
| Control Plane | 策略权重、模板版本、Feature Flag、插件、租户/权限 | `StrategyConfig`, `TemplateVersion` |
| Telemetry | 指标、跟踪、事件回放、KPI、审计 | `TelemetryEvent` |

### 4.3 新领域模型（核心）

```text
Site 1─* Area 1─* Node/Edge                 （Map & Topology，版本化）
Site 1─* Vehicle 1─* VehicleCapability
Site 1─* Resource（Cell/Storage/Station/Charger/Load/Group）

Order 1─* Job 1─* Step 1─* StepDependency
JobTemplate 1─* StepTemplate（版本化 DSL，替代 CustomTask）

Assignment: Job/Step ↔ Vehicle（含 score、约束快照、决策依据）
Route: Step → List<RouteSegment(Node/Edge)>
Reservation: (ResourceId, TimeWindow, Owner) + Lease(TTL, Priority, Version)
VehicleCommand: (CommandId, VehicleId, Order/InstantAction, State, Retry, Ack)
```

**与旧模型映射**：

| 旧 | 新 | 说明 |
|----|----|------|
| `TaskOrder` | `Order` + `Job` | 订单与作业解耦；一个订单可拆多个 Job |
| `VehicleTask` | `Job` / `Step` | 任务与步骤显式分层，替代 `currentStepId` 隐式推进 |
| `CustomTask` | `JobTemplate` / `StepTemplate` | 版本化、可校验、可回放；DSL 保留但收敛语义 |
| `PathActionTask` | `RoutePlan` + `VehicleCommand` | 规划结果与下发命令分离，命令可重试/幂等 |
| `CommonSiteMemory` | `State Store` + `Cache` | 分区内存只做缓存，真相在事务存储 + 事件日志 |
| 锁格 | `Reservation` | 几何锁保留为冲突检测实现，准入抽象为时空预约 |

### 4.4 状态机（必须闭合）

**Job**：

```
CREATED → VALIDATED → QUEUED → ALLOCATING → ALLOCATED → ROUTING → READY
   → DISPATCHED → EXECUTING → (WAITING | PREEMPTED) → COMPLETED
   ↘ (任意阶段) FAILED / CANCELLED
```

**Step**：`PENDING → READY → ASSIGNED → ROUTED → RESERVED → EXECUTING → DONE / FAILED / SKIPPED`

**Reservation**：`REQUESTED → GRANTED → ACTIVE → RELEASED`；异常分支：`DENIED / EXPIRED / PREEMPTED`

**VehicleCommand**：`PENDING → SENT → ACKED → SUCCEEDED`；异常：`TIMEOUT → RETRYING → FAILED`（幂等键 = `commandId`）

**Vehicle**：`OFFLINE → CONNECTING → IDLE → ASSIGNED → MOVING → WORKING → CHARGING`；异常：`ERROR / E_STOP`

规则：
- 每次迁移写事件（含 `aggregateId`、`version`、`cause`）；
- 迁移前置条件在聚合内校验；跨聚合用 Saga/补偿；
- 所有外部命令带 `idempotencyKey`；重复请求返回同一结果；
- 状态机定义集中管理（代码或表驱动），禁止业务代码散落 `setStatus`。

### 4.5 调度运行时（新）

```mermaid
sequenceDiagram
    autonumber
    participant API as Order API
    participant ORC as Job Orchestrator
    participant BUS as Event Bus
    participant ALLOC as Allocation
    participant ROUTE as Routing
    participant TRAF as Traffic
    participant VG as Vehicle Gateway
    participant VEH as Vehicle

    API->>ORC: CreateOrder(idempotencyKey)
    ORC->>BUS: OrderCreated / JobCreated
    BUS->>ALLOC: JobQueued
    ALLOC->>ALLOC: 每 tick 批量：过滤→候选→打分→优化
    ALLOC->>BUS: AssignmentProposed / ReservationRequested
    BUS->>ROUTE: AssignmentConfirmed
    ROUTE->>BUS: RoutePlanned
    BUS->>TRAF: RoutePlanned → Reserve(time-window)
    TRAF->>BUS: ReservationGranted / Denied
    TRAF->>VG: Dispatch(Command{idempotencyKey})
    VG->>VEH: VDA5050 Order
    VEH-->>VG: NodeState/ActionState
    VG->>BUS: CommandAcked / StepProgress / StepCompleted
    BUS->>ORC: StepCompleted → next Step / JobCompleted
    ORC->>BUS: JobCompleted → 释放预约
```

**关键机制**：

1. **分区 Leader**：`siteId`（或 `siteId+area`）→ Scheduler 实例；用 Redis/etcd/K8s Lease 选主，租约 TTL + 心跳；Standby 消费事件流并维护只读快照，接管时回放未完成聚合。
2. **批量规划 tick**：`Allocation` 与 `Routing` 在 tick 内批量处理，输出确定性的决策集合；事件只入队，不直接触发昂贵的全局重算（防抖/合并）。
3. **聚合串行化**：同一 `JobId`/`VehicleId` 的处理器单线程（Actor/ mailbox 或分区键），避免 `synchronized` 与全局锁。
4. **背压**：队列长度、tick 超时、命令在途数作为背压信号；超过阈值降级为贪心/暂停接单。
5. **回放与对账**：定时将"期望状态"（DB/事件）与"车辆上报状态"对齐；重启后未完成 Job 从快照+事件恢复。

### 4.6 分配与优化（新）

**流水线**：

```
Eligibility Filter（车型/能力/电量/维护/区域/策略）
  → Candidate Generation（车 × 资源 × 时间窗）
  → Scoring（可插拔 Scorer SPI）
  → Constraint Check（限流/独占/危险品/站点容量）
  → Optimization（匈牙利/最小费用流/Auction，tick 内批量）
  → Reservation Request（预占，失败回滚）
  → Commit Assignment（事件）
```

**Scorer SPI（示例）**：`PriorityScorer`、`AgingScorer`（防饥饿）、`DistanceScorer`（A*/时间代价）、`BatteryScorer`、`QueueLengthScorer`、`FairnessScorer`、`AffinityScorer`（指定车/组）、`WaitTimeScorer`。权重来自版本化 `StrategyConfig`，支持按站点/时段生效。

**相比现状的改进**：
- 从"单任务贪心"升级为"批量 + 全局优化"（可配置窗口，如 100ms/500ms）；
- 打分输入显式化并可记录（决策审计、A/B、回放）；
- 饥饿保护与 SLO 约束进入一级目标；
- 候选距离用**时间代价**（考虑拥堵、转弯、速度、预约等待），而非纯几何距离。

### 4.7 交通管制（新）：从锁格到时空预约

**核心抽象**：`Reservation(resourceId, timeWindow, owner, priority, version, ttl)`

- **资源**：节点、边、区域、站点位、储位、充电桩、载具位。
- **申请**：Routing 提交 `RoutePlan` 的进入/离开时间估计；Traffic 按优先级/策略准入。
- **租约**：`GRANTED` 后有 TTL，车辆心跳/到达事件续租；超时自动 `EXPIRED` 并触发重规划。
- **抢占**：仅允许高优先级（急停/故障车/充电紧急）抢占，需补偿原任务。
- **死锁**：优先"预防"（资源排序、单向环、区域容量、预约窗口不交叠），辅以"检测 + 消解"（CBS/优先级回退）。
- **几何冲突**：保留现有 collision 库做车身/载具投影校验，但作为 Reservation 的**校验器**，而非状态载体。
- **急停/区域管制**：`ZonePolicy` 作为一等配置（禁入/限速/单向/容量），作用于预约准入。

**为什么优于逐格抢锁**：
- 预约是"时间维度"的，能提前发现冲突并换路，减少 5ms 轮询；
- 状态可持久化、可审计、可回放；
- 天然支持多实例（预约存储集中/分区）；
- 与路径规划解耦，策略可替换（几何锁、图锁、MAPF 均可作为实现）。

### 4.8 路径规划（新）

- **图模型**：版本化 `MapVersion`（节点/边/区域/楼层/坐标系），支持热更新与灰度。
- **算法**：A*（单车）→ 时间依赖 A*（拥堵/预约等待）→ CBS/MAPF（多车冲突）；保留现有 `mapf`/`collision` 能力，封装为 `RoutingEngine` SPI。
- **代价**：距离、时间、转弯、倒车、区域限速、拥堵热度、预约等待、能耗。
- **重规划**：`nochange`/预约失败/急停解除/地图变更 → 事件触发增量重算；支持分支路径预生成（保留现有 `branchOrderNodes` 思路）。
- **缓存**：按 `(mapVersion, start, goal, vehicleType, costProfile)` 缓存；地图变更失效。

### 4.9 车辆接入（新）

- **Gateway 职责**：协议适配（VDA5050/厂商私有）、连接管理、命令生命周期、幂等/重试/超时、状态对账、限流。
- **命令模型**：`VehicleCommand{commandId, vehicleId, type, payload, state, attempt, deadline}`；`send → ack → progress → done`。
- **可靠性**：
  - 至少一次投递 + 去重（`commandId`）；
  - 车辆侧 `orderId/orderUpdateId` 幂等；
  - 断线重连后 `state reconciliation`（拉取车辆当前 Order/NodeState）；
  - 超时策略：重发/取消/降级为人工。
- **适配器隔离**：每个 adapter 独立部署/线程池/熔断，避免单厂商阻塞全局。
- **仿真**：`Simulator` 作为一等适配器，支持回放与压测。

### 4.10 数据与一致性（新）

| 数据 | 存储 | 说明 |
|------|------|------|
| 聚合状态（Job/Step/Assignment/Reservation/Command） | PostgreSQL（事务）| 强一致、乐观锁 `version`；JSONB 存模板/扩展字段 |
| 事件日志 | Kafka（或 NATS JetStream） | 追加写、分区键 = siteId/jobId；保留期按审计要求 |
| 快照 | PostgreSQL/对象存储 | 定期快照，加速恢复 |
| 地图/主数据 | PostgreSQL + 对象存储（大图） | 版本化、灰度发布 |
| 热缓存/租约 | Redis | Leader 租约、分布式限流、热点缓存 |
| 遥测 | ClickHouse/InfluxDB/Prometheus | 指标、轨迹、锁等待、命令 RTT |
| 历史/报表 | 数据仓库（可选） | 任务历史、KPI、离线分析 |

**一致性模式**：
- **Outbox**：状态变更与事件同一事务写入 outbox，再由 relay 投递；
- **Saga**：跨聚合（Job→Assignment→Reservation→Command）用补偿；
- **幂等**：所有入口与命令带幂等键；
- **对账**：定时任务比对 DB 期望状态与车辆/预约实际状态。

### 4.11 并发与调度模型

- **分区键**：`siteId`（可继续细分为 `siteId+area`）；同一分区内单 Leader。
- **Actor/串行执行器**：按 `jobId`、`vehicleId`、`resourceId` 分区串行，消除共享可变状态。
- **规划 tick**：`Allocation`/`Routing` 固定节拍批量执行；`Traffic` 以事件为主 + 短周期校核（如 50–100ms，可配置），不再 5ms 空转。
- **虚拟线程（Java 21）**：适合大量 I/O（车辆/DB/HTTP）；计算密集（CBS）仍用固定 worker 池并限流。
- **背压与隔离**：每个 adapter/每个分区独立队列与熔断；tick 超时降级。

### 4.12 可观测性

- **Tracing**：OpenTelemetry，贯穿 `Order → Job → Step → Command → Vehicle`；日志带 `siteId/jobId/stepId/vehicleId/commandId`。
- **Metrics**：tick 耗时、队列深度、分配耗时/成功率、预约等待/拒绝率、重规划率、命令 RTT/超时率、死锁数、车辆在线率、任务 SLO。
- **审计**：任务/状态/命令/预约全链路事件，支持按 `jobId` 回放。
- **告警**：SLO 燃烧率、分区 Leader 切换、适配器熔断、预约死锁、队列积压。

### 4.13 部署与扩展

```
K8s:
  api-gateway (HPA, 无状态)
  order-service (HPA)
  job-orchestrator (按 site 分区, Leader)
  allocation-service (按 site 分区, Leader)
  routing-service (按 site 分区, CPU 密集)
  traffic-service (按 site 分区, Leader)
  vehicle-gateway (按 adapter/厂商分区)
  master-data / map-service / control-plane (无状态 + 缓存)
  Kafka/NATS, PostgreSQL, Redis, ClickHouse/InfluxDB
```

- **扩缩容**：API/网关水平扩展；调度按分区扩展（新增仓库→新增分区）；单分区内 Leader 单写，Standby 热备。
- **故障切换**：Lease 过期（秒级）→ Standby 接管 → 事件回放 + 对账 → 恢复调度；切换过程暂停下发，保证安全。
- **发布**：蓝绿/金丝雀；模板与策略版本化，可回滚；地图灰度。
- **多租户**：`siteId` 隔离数据与配额；Control Plane 统一配置下发。

### 4.14 技术选型建议

| 维度 | 建议 | 理由 |
|------|------|------|
| 语言/框架 | Java 21 + Spring Boot 3.x | LTS、虚拟线程、可观测生态、长期维护 |
| 服务通信 | REST（同步查询）+ gRPC（内部高频）+ 事件（Kafka/NATS） | 契约清晰、低延迟、解耦 |
| 事务存储 | PostgreSQL | 强一致、JSONB、成熟运维；替代"内存即真相" |
| 事件流 | Kafka（吞吐/回放）或 NATS JetStream（轻量） | 按规模选择；必须支持持久化与重放 |
| 缓存/租约 | Redis | Leader 选举、限流、热点 |
| 图算法 | 保留 `mapf`/`collision` 或迁移至成熟 MAPF 库 | 复用现场验证过的算法资产 |
| 可观测 | OpenTelemetry + Prometheus + Grafana + ClickHouse | 全链路与容量分析 |
| 部署 | Kubernetes + Helm/GitOps | 分区化、灰度、弹性 |

> 若团队短期无法升级 Java/Boot，也可先在 Java 8/11 上按本文的**领域边界与状态机**重构，再逐步替换基础设施；关键是先解耦，而不是先换语言。

---

## 5. 演进路线（Strangler Fig）

### Phase 0：基线与防腐（2–4 周）
- 冻结对外契约（`/dao/interface/**`、WebHook、STOMP Topic），建立契约测试。
- 在旧系统前加 **ACL/事件旁路**：把订单、任务、状态、车辆事件镜像到事件总线（只读）。
- 建立指标基线（tick 耗时、任务时长、锁等待、失败率）与回放数据集。
- 输出 `TaskStatus`/`CustomTask` DSL 的完整语义清单（当前部分枚举在内部依赖中，需要确认）。

### Phase 1：抽取低风险上下文（4–8 周）
- **Vehicle Gateway**：统一适配器、命令幂等/重试/对账；旧系统通过 ACL 调用。
- **Master Data + Map/Topology**：版本化地图、车辆/载具/储位/站点；提供查询与订阅。
- 收益：隔离厂商差异、地图可灰度、为后续服务提供稳定依赖。

### Phase 2：新调度核心影子运行（8–12 周）
- 实现 `Order → Job → Allocation → Routing → Traffic` 新链路，但只**产出决策**，不实际下发。
- 用历史事件/实时镜像做 **shadow mode**：对比新旧分配、路径、锁结果；建立差异归因。
- 先在单站点、小车队灰度；保留一键回旧。

### Phase 3：按站点切换（4–8 周/站点）
- 以站点为单位切换下发权；双跑期只允许一个"执行者"（Lease 保证）。
- 逐项切流：订单 → 分配 → 路由 → 交通 → 命令。
- 回滚策略：Feature Flag + 事件重放 + 预约释放。

### Phase 4：退役与数据治理
- 旧系统转只读/归档；清理内存态与重复模型。
- 历史数据入仓；建立 KPI 与容量模型；沉淀运维手册。

### 迁移风险与对策

| 风险 | 对策 |
|------|------|
| 语义丢失（DSL/锁/充电策略） | Phase 0 做语义清单 + 差异回放；关键路径专家评审 |
| 双写不一致 | 单一执行者（Lease）+ 对账任务 + 幂等 |
| 性能回退 | tick 预算、批量优化、压测（仿真车队）、灰度 |
| 现场定制（插件/脚本） | 插件 SPI 版本化 + 沙箱；保留兼容层 |
| 数据迁移 | 事件回放 + 快照校验；只迁活动态，历史归档 |

---

## 6. 关键设计决策（ADR 摘要）

| ID | 决策 | 备选 | 结论/理由 |
|----|------|------|-----------|
| ADR-1 | 调度状态以事务存储 + 事件日志为准 | 继续内存为主 | 可扩展、可恢复、可审计；内存仅缓存 |
| ADR-2 | 按 site/area 分区，单 Leader | 全局单活 / 无状态多活 | 兼顾隔离、扩展与安全；避免全局锁 |
| ADR-3 | 规划与准入分离，准入用时空预约 | 逐格抢锁 | 提前发现冲突、可持久化、可回放 |
| ADR-4 | 事件驱动 + 固定 tick 批量规划 | 纯事件 / 纯轮询 | 实时性与全局优化的平衡；避免事件风暴 |
| ADR-5 | 显式状态机 + 乐观锁 | 隐式状态 + synchronized | 闭合、可测、可审计；消除竞态 |
| ADR-6 | PostgreSQL 为事务真相，Mongo 可保留文档场景 | 纯 Mongo | 强一致/事务/查询；JSONB 保留灵活性 |
| ADR-7 | Kafka/NATS 二选一 | STOMP/WebHook 直连 | 持久化、重放、背压；STOMP 仅保留给 UI |
| ADR-8 | 策略/模板版本化 SPI | Bean 名约定 | 编译期可见、可灰度、可回滚 |
| ADR-9 | Java 21 + Boot 3（可分步） | 维持 Java 8 | 长期维护、虚拟线程、生态 |
| ADR-10 | 绞杀者迁移 + 影子模式 | 一次性重写 | 控制风险，可回退，可量化收益 |

---

## 7. 现状 → 目标映射（落地清单）

| 现状组件/文件 | 目标归属 | 处理方式 |
|---------------|----------|----------|
| `task/TaskService`、`TaskManager`、`TaskDispatcher` | Job Orchestrator | 拆分为模板实例化、步骤推进、命令编排 |
| `task/AbstractTaskPoolHandler`（准备/打分） | Allocation | 抽取 Scorer/Constraint/Optimizer SPI |
| `task/AbstractTaskHandler`（执行/结束） | Job Orchestrator + Vehicle Gateway | 状态机 + 命令生命周期 |
| `task/TaskPathService`、`matrixMap`、`mapf` | Routing | 封装 `RoutingEngine`，保留 A*/CBS |
| `traffic/*`、`cbs/*` | Traffic Control | 锁格 → Reservation/Lease；CBS 保留为策略 |
| `vehicle/adapter/*`、`TaskBuildService` | Vehicle Gateway | 命令幂等/重试/对账；适配器隔离 |
| `memory/CommonSiteMemory*` | State Store + Cache | 分区缓存，真相入库；去掉全局静态池 |
| `orderpool/*` | Order Intake + Job Orchestrator | 订单与作业解耦；保留批次/排序语义 |
| `scene/custom/*` | JobTemplate/StepTemplate | DSL 版本化 + 校验 + 回放；收敛脚本能力 |
| `webhook/*`、`message/*`、`vertx/STOMP*` | 事件出口 | 事件总线 + 订阅者；STOMP 仅做 UI 推送 |
| `init/SiteLockService` | 分区 Leader 选举 | 租约 + 快照 + 对账；去掉 50s 轮询抢锁 |
| `plugin/*`、`classloader/*` | Control Plane | 插件包版本化 + 沙箱 + 白名单 |
| `ScheduleTaskService` | 平台定时任务 | 独立 Scheduler（ShedLock 或 K8s CronJob） |

---

## 8. 附录

### 8.1 关键文件索引（阅读顺序建议）

| 主题 | 文件 |
|------|------|
| 启动/单活 | `src/main/java/com/dao/init/SiteLockService.java`（`startSiteLock` 407、`initThread` 1461） |
| 站点内存 | `src/main/java/com/dao/memory/CommonSiteMemory.java`、`CommonSiteMemoryManager.java` |
| 任务分发 | `src/main/java/com/dao/task/TaskDispatcher.java` |
| 准备/打分/执行 | `src/main/java/com/dao/task/AbstractTaskPoolHandler.java`（162/443/674/713/743） |
| 任务生命周期 | `src/main/java/com/dao/task/AbstractTaskHandler.java`（184/289/332） |
| 任务策略 | `src/main/java/com/dao/task/TaskStrategyService.java` |
| 自定义任务 DSL | `src/main/java/com/dao/scene/custom/entity/CustomTask.java`、`CustomAction.java`、`CustomStart.java` |
| 任务运行时 | `src/main/java/com/dao/scene/custom/CustomTaskHandler.java`、`CustomTaskService.java` |
| 交通锁格 | `src/main/java/com/dao/traffic/TrafficManager.java`、`TrafficLockService.java`、`TrafficLockHandler.java` |
| CBS/MAPF | `src/main/java/com/dao/traffic/cbs/CBSManager.java`、`arithmetic/*` |
| 路径构建/下发 | `src/main/java/com/dao/task/TaskBuildService.java`、`vehicle/adapter/*` |
| 订单池 | `src/main/java/com/dao/orderpool/TaskOrder.java`、`TaskOrderService.java`、`AbstractTaskOrderHandler.java` |
| 外部 API | `src/main/java/com/dao/external/V2/controller/ExternalInterfaceV2Controller.java` |
| 消息/推送 | `src/main/java/com/dao/message/MessagePub.java`、`webhook/service/MessagePushDispatcher.java` |
| Verticle 轮询 | `src/main/java/com/dao/vertx/VerticleAbstractHandler.java`、`VerticleService.java` |
| 部署 | `deployment.yml`、`ingress.yml`、`docker-compose.yml`、`.gitlab-ci.yml` |

### 8.2 术语表

| 术语 | 含义 |
|------|------|
| RMS/WCS | 机器人管理/仓储控制系统 |
| AGV/AMR | 自动导引车/自主移动机器人 |
| VDA5050 | 车辆与调度系统之间的标准通信协议（Order/Node/Edge/Action） |
| CBS | Conflict-Based Search，多智能体路径规划 |
| MAPF | Multi-Agent Path Finding，多智能体寻路 |
| Pipeline | 排程池（待分配任务） |
| Execute | 执行池（已分配任务） |
| 锁格 | 对路径上地图单元进行占用锁定，防止碰撞 |
| nochange | 车辆反馈前方路径不可用，请求重规划 |
| Site/Area | 仓库站点/逻辑区（楼层/区域） |

### 8.3 待确认问题（进入详细设计前）

1. `com.dao.entity.path.TaskStatus` 与 `entity-center` 中的完整枚举/语义（源码不在本仓库）。
2. 生产规模上限：站点数、单站点车辆数、峰值订单/分钟、地图节点数、允许的端到端时延。
3. 是否存在必须保留的现场插件/脚本（Nashorn/Groovy）？迁移策略需要逐项确认。
4. 是否允许引入 Kafka/PostgreSQL/Redis 等新基础设施（现场交付约束）。
5. 高可用目标（RTO/RPO）与是否接受秒级接管暂停下发。
6. CBS/MAPF 是否为强需求，还是可用"预约 + 时间依赖 A*"满足；这会影响 Routing 的复杂度与资源预算。
7. 多仓/多租户的隔离级别与合规要求（数据驻留、审计保留期）。

---

> 本文基于静态代码阅读与配置分析，未执行构建与运行验证；涉及内部依赖（`entity-center`/`collision`/`mapf`）的行为以其发布版本为准。
