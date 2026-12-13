# Apex OJ

<p align="center">
  <b>隔离执行不可信代码并回传可信判题结果</b><br/>
  <sub>微服务在线判题 · 提交 → 网关鉴权 → RabbitMQ 异步 → Docker 沙箱判题 → 结果回查 → 赛后排名</sub>
</p>

<p align="center">
  <a href="https://gitee.com/have-a-cup-of-java11/apex-oj-system"><img src="https://gitee.com/have-a-cup-of-java11/apex-oj-system/badge/star.svg?theme=dark" alt="Gitee Star"></a>
  <a href="https://gitee.com/have-a-cup-of-java11/apex-oj-system"><img src="https://gitee.com/have-a-cup-of-java11/apex-oj-system/badge/fork.svg?theme=dark" alt="Gitee Fork"></a>
  <br/>
  <img src="https://img.shields.io/badge/Java-21-FF9900?style=flat-square&logo=openjdk&logoColor=white" alt="Java">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.0.13-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring%20Boot">
  <img src="https://img.shields.io/badge/Spring%20Cloud-2022.0-6DB33F?style=flat-square" alt="Spring%20Cloud">
  <img src="https://img.shields.io/badge/MySQL-8-4479A1?style=flat-square&logo=mysql&logoColor=white" alt="MySQL">
  <img src="https://img.shields.io/badge/Redis-7-DC382D?style=flat-square&logo=redis&logoColor=white" alt="Redis">
  <img src="https://img.shields.io/badge/RabbitMQ-3.x-FF6600?style=flat-square&logo=rabbitmq&logoColor=white" alt="RabbitMQ">
  <img src="https://img.shields.io/badge/Elasticsearch-8.x-005571?style=flat-square" alt="Elasticsearch">
  <img src="https://img.shields.io/badge/Docker-Sandbox-2496ED?style=flat-square&logo=docker&logoColor=white" alt="Docker">
  <img src="https://img.shields.io/badge/Nacos-2-1E90FF?style=flat-square" alt="Nacos">
  <img src="https://img.shields.io/badge/XXL-JOB-2.4-000000?style=flat-square" alt="XXL-JOB">
</p>

<p align="center">
  <sub><code>1 个网关</code> · <code>4 个业务服务</code> · <code>9 个公共组件</code> · <code>Java 21</code> · <code>竞赛型判题</code></sub>
</p>

---

## 流程

```mermaid
flowchart LR
  C["客户端"] --> G["oj-gateway<br/>JWT + Redis 会话 + 角色隔离"]
  G -->|"/system/**"| SY["oj-system<br/>管理员端"]
  G -->|"/friend/**"| F["oj-friend<br/>用户端"]
  F -->|"OpenFeign 同步判题"| J["oj-judge<br/>判题服务"]
  F -->|"RabbitMQ 异步判题"| MQ[("oj-work-queue")]
  MQ --> J
  J --> P["Docker 沙箱<br/>eclipse-temurin:21-jdk"]
  SY --> DB[("MySQL 8")]
  F --> DB
  J --> DB
  JOB["oj-job<br/>XXL-JOB"] --> DB
  F --> ES[("Elasticsearch + IK")]
  G --> R[("Redis")]
  N["Nacos<br/>注册 / 配置中心"] -.-> G
  N -.-> SY
  N -.-> F
  N -.-> J
  N -.-> JOB
```

---

## 项目简介

Apex OJ 是一个面向算法竞赛与教学场景的微服务在线判题系统，覆盖题库管理、竞赛报名、代码提交、隔离评测、结果回查与赛后排名。

它不是把 `javac` 包进 `try-catch` 的增删改查项目。判题系统真正要处理的是三个问题：

- **用户代码不可信**：死循环、无限申请内存、读文件、连外网，都要被容器边界挡住；
- **判题耗时长**：不能占住 HTTP 线程，否则一次突发提交就可能把连接与线程打满；
- **中文题干难检索**：`LIKE '%关键词%'` 没有分词，也做不了关键词与难度的组合过滤。

对应地，系统把**执行、时间、检索**三条边界，分别交给 Docker 沙箱、RabbitMQ 与 Elasticsearch。

## 项目亮点

- **隔离评测**：每次提交独立 Docker 容器，禁用网络、只读根文件系统、丢弃 Linux capabilities、禁止新增权限、以非 root 用户运行，限制进程数与内存 / CPU / 单用例运行时长。
- **判题护栏**：服务端校验代码、用例与资源上限，限制输出体积；容器在提交结束后无论成败都会销毁。
- **提交防刷**：按用户 / 题目 / 竞赛做提交冷却、重复代码拦截与每日限额，计数存 Redis，阈值通过 `submit.limit.*` 配置。
- **提交历史**：每次新提交永久留存代码、判题状态和逐用例结果；旧的 `tb_user_submit` 继续保存每题最新结果，保证现有题目状态和竞赛榜单口径不变。
- **[专题题单](docs/LEARNING_COLLECTIONS_PLAN.md)**：管理员手工编排和发布学习题单，用户加入后逐题记录未开始、进行中或已完成状态，并查看个人学习进度。
- **[竞赛社区](docs/COMMUNITY_DESIGN.md)** 支持赛后复盘和按最新回复追踪订阅。报名选手可在比赛中私下提问，裁判可另写公开澄清，管理员可审核内容和处理举报。
- **异步判题**：RabbitMQ 解耦提交与执行，判题服务可独立扩容；同时保留 OpenFeign 同步链路，便于即时回显。
- **可撤销会话**：JWT 负责“你是谁”，Redis 负责“你还在不在”；登出、封禁等会话失效立即生效。
- **中文检索**：Elasticsearch + IK 分词，支持关键词、难度与组合过滤。
- **离线结算**：XXL-JOB 在赛后统一计算排名、回填成绩、生成站内消息。
- **微服务骨架**：网关 / 管理端 / 用户端 / 判题 / 定时任务职责分离，公共能力沉到 9 个公共组件。

---

## 为什么这么设计

判题系统的第一约束是「不可信代码不能影响可信结果」。执行、时间、身份三条边界都是围绕这一条展开的。

**完整判断过程：每条决策的理由、否决的替代方案、付出的代价与代码证据，见 [`docs/DESIGN_DECISIONS.md`](docs/DESIGN_DECISIONS.md)。**

---

## 系统架构

```mermaid
flowchart TB
  Client["客户端"] --> Gateway["oj-gateway<br/>JWT + Redis 会话 + 角色隔离"]

  Gateway -->|"/system/**"| System["oj-system<br/>管理员端"]
  Gateway -->|"/friend/**"| Friend["oj-friend<br/>用户端"]

  Friend -->|"OpenFeign 同步判题"| Judge["oj-judge<br/>判题服务"]
  Friend -->|"RabbitMQ 异步判题"| MQ[("oj-work-queue")]
  MQ --> Judge

  Judge --> Pool["Docker 沙箱<br/>eclipse-temurin:21-jdk"]

  System --> MySQL[("MySQL 8")]
  Friend --> MySQL
  Judge --> MySQL
  Job["oj-job<br/>XXL-JOB"] --> MySQL

  Friend --> ES[("Elasticsearch<br/>idx_question + IK")]
  Gateway --> Redis[("Redis")]
  System --> Redis
  Friend --> Redis
  Job --> Redis

  Friend --> OSS[("阿里云 OSS")]
  Friend --> SMS["阿里云短信"]

  Nacos["Nacos<br/>注册中心 / 配置中心"] -.-> Gateway
  Nacos -.-> System
  Nacos -.-> Friend
  Nacos -.-> Judge
  Nacos -.-> Job
```

| 模块 | 职责 | 关键实现 |
|---|---|---|
| `oj-api` | 服务间契约：Feign 接口与跨服务 DTO | `RemoteJudgeService`、`JudgeSubmitDTO` |
| `oj-gateway` | 统一入口、JWT 验签、Redis 会话校验、路径级角色隔离 | `AuthFilter` |
| `oj-system` | 管理员端：管理员、用户、题目、竞赛、题单 | `AdminAccountController`、`QuestionController`、`ExamController` |
| `oj-friend` | 用户端：短信登录、题库检索、提交、竞赛报名、题单进度、收件箱、文件上传 | `SubmissionService`、`SubmissionQueryService`、`JudgeTaskPublisher` |
| `oj-judge` | 沙箱容器、编译执行、判题、结果落库 | `DockerJavaSandbox`、`JudgingService`、`VerdictRules` |
| `oj-job` | 竞赛列表刷新、赛后成绩与排名、站内消息 | `ExamScheduleHandler`、`ExamSettlementService` |
| `oj-common` | 9 个公共组件：core / security / redis / mybatis / rabbitmq / elasticsearch / file / message / swagger | — |

四个应用在现有 Maven 模块内按业务组织。以用户提交为例，从 `oj-friend` 的 `submission/web` 进入，写入与回查分别在 `submission/service` 的两个服务中处理，查询映射放在 `submission/mapper`，队列投递放在 `submission/dispatch`。题目搜索文档 `QuestionES` 保留原有全限定类名，避免改变存量索引的类型标识。

排查判题结果时，先看 `oj-judge/evaluation` 的 `VerdictRules`，再看 `result/mapper` 的写入条件。排查竞赛排名时，先看 `oj-job` 的 `ExamScoreMapper` 如何排序，再看 `ExamSettlementService` 如何确定名次和通知对象。调度入口负责单场事务，事务返回后才写缓存。

## 判题链路

```mermaid
sequenceDiagram
  autonumber
  participant C as 客户端
  participant G as oj-gateway
  participant F as oj-friend
  participant MQ as RabbitMQ
  participant J as oj-judge
  participant D as Docker Sandbox
  participant DB as MySQL

  C->>G: POST /friend/user/question/rabbit/submit
  G->>G: 验签 + Redis 会话 + 角色校验
  G->>F: 转发
  F->>F: 从 MySQL 取题<br/>拼接 main 函数
  F->>DB: 记录 JUDGING 和 submitId
  F->>MQ: 投递 JudgeSubmitDTO
  F-->>C: 返回 submitId
  MQ->>J: 消费 oj-work-queue
  J->>D: 创建容器 → javac → 逐用例 java
  D-->>J: stdout + 峰值内存 + 耗时
  J->>J: 逐用例比对 → 内存检查 → 耗时检查
  J->>DB: 按 submitId 更新最新结果及本次历史
  C->>G: GET /friend/user/question/exe/result
  G->>F: 转发
  F->>DB: 查询最近一次提交
  F-->>C: pass / exeMessage / 用例明细
```

提交有两条路径，共用同一个判题实现：

| 路径 | 传输方式 | 适用场景 |
|---|---|---|
| 同步 | OpenFeign 直连 `oj-judge` | 调试、需要立即拿到结果 |
| 异步 | RabbitMQ `oj-work-queue` | 正式提交、把判题从请求线程剥离 |
| 回查 | 查询 MySQL 最近一次提交 | 异步提交后的结果轮询 |

## 核心设计

### 执行边界：提交级容器 + 最小权限

一次判题依次经历：获取并发名额 → 创建独立容器 → 写入 `Solution.java` → `javac` → 逐用例执行 → 收集输出与资源占用 → 销毁容器与临时目录。并发名额由 30 秒超时的信号量控制，容器本身不跨提交复用。

容器的约束在创建时一次性收紧：**禁用网络、只读根文件系统、限制内存与 swap、限制 CPU 核数、进程数上限、单用例执行超时**，并以非 root 用户运行。宿主机的源码目录以只读方式挂载到容器内，提交结束后连同容器一并删除。

**为什么每次提交独立容器？** 上一次判题的残留进程、临时文件和内存状态不会再影响下一次提交；超时或崩溃的容器会随提交一起销毁，不需要额外的隔离与补池逻辑。代价是每次判题都要承担一次容器创建开销，因此用信号量限制同时运行的容器数，避免高并发压垮宿主机。

**并发下的两个细节**：容器 ID 与临时目录只保存在请求的局部变量里，不放在单例 Service 的成员变量上；获取并发名额有 30 秒上限，编译另有 30 秒兜底。

> 另外，Docker 守护进程本身是特权面，Remote API 只应开在本机或受控内网。

### 时间边界：同步与异步并行

同步链路让请求线程直接等判题结果，实现简单，但会把判题耗时压到 HTTP 连接上；异步链路把提交投进 MQ，判题服务按自己的节奏消费，前端轮询结果。两条链路共用同一套沙箱与判定逻辑，差别只在传输方式。

异步链路的意义不止“解耦”：它让提交峰值可以先落到队列里，判题服务挂了也不会丢已经受理的任务（队列持久化）。代价是结果不再是即时的，需要客户端主动回查。

### 身份边界：JWT 负责身份，Redis 负责会话

Token 中只放用户 ID 与一个随机 `userKey`，真正的会话信息放在 Redis。网关先校验 JWT 签名，再确认 Redis 中的会话仍然存在，最后按路径判断角色：`/system` 只放管理员，`/friend` 只放普通用户。

**为什么不只用 JWT？** JWT 一旦签发就无法撤回，而登出、封禁、角色变更都需要“立刻失效”。Redis 提供这个开关，代价是每个请求多一次 Redis 查询。当前规模下这个代价可接受；更大规模可以换成短时效 JWT + refresh token，或用本地缓存加失效广播。

### 检索与结算：读模型与离线聚合

题库检索走 Elasticsearch：`title` / `content` 使用 IK 分词，`difficulty` 做精确过滤，支持“关键词 / 难度 / 关键词 + 难度”等组合。MySQL 仍是真相源，ES 为空时从 MySQL 回填；上一题 / 下一题则用 Redis 列表保存题目顺序，避免频繁查库。

缓存刷新采用“先清空、再重建”：数据库为空时也会清掉旧列表，避免已删除的题目 / 竞赛继续留在缓存里。分页参数统一经 `PageQueryDTO` 收口（页码至少为 1，每页最多 100），避免 `pageSize=0` 或负数导致 `PageRequest` 抛异常。

排名不放在读请求里。`oj-job` 通过 XXL-JOB 在赛后扫描竞赛提交，聚合分数、排序、回填 `tb_user_exam`，并批量生成站内消息。一次排名要扫竞赛内全部提交，放在请求里既慢又有并发竞态；离线批处理给的是一个稳定快照，代价是排名有结算延迟。

## 技术选型

| 层 | 选型 | 解决什么 |
|---|---|---|
| 接入 | Spring Cloud Gateway · Nacos · OpenFeign · LoadBalancer | 统一入口、服务发现、服务间调用 |
| 业务 | Spring Boot 3.0.13 · MyBatis-Plus · PageHelper | 分层业务、条件查询、分页 |
| 会话 / 缓存 | Redis · Spring Data Redis | 可撤销会话、题目 / 竞赛 / 消息缓存、验证码与限流计数 |
| 异步 | RabbitMQ · Jackson 消息转换 | 判题任务解耦、提交削峰 |
| 检索 | Elasticsearch 8 · IK 分词 | 中文题干全文检索、难度组合过滤 |
| 沙箱 | docker-java · `eclipse-temurin:21-jdk` | 隔离编译与执行、资源限制 |
| 调度 | XXL-JOB 2.4 | 竞赛列表刷新、赛后结算 |
| 存储 | MySQL 8 · 阿里云 OSS | 结构化数据、头像与图片 |
| 安全 | JWT（jjwt）· BCrypt · 阿里云短信 | 令牌、管理员密码、手机验证码登录 |
| 文档 | Springdoc OpenAPI | 接口文档 |
| 工具 | Hutool · Fastjson2 · TransmittableThreadLocal | 常用工具、JSON、线程上下文传递 |

## 项目结构

```text
apex-oj-system/
├── oj-api/                          Feign 契约与跨服务 DTO
├── oj-common/
│   ├── oj-common-core/              统一响应、常量、枚举、JWT 工具
│   ├── oj-common-security/          拦截器、ThreadLocal、全局异常
│   ├── oj-common-redis/             RedisTemplate 与 JSON 序列化
│   ├── oj-common-mybatis/           MyBatis-Plus 配置、审计字段填充
│   ├── oj-common-rabbitmq/          队列声明、JSON 消息转换
│   ├── oj-common-elasticsearch/     ES 依赖与配置
│   ├── oj-common-file/              阿里云 OSS
│   ├── oj-common-message/           阿里云短信
│   └── oj-common-swagger/           OpenAPI 文档
├── oj-gateway/                      统一入口、鉴权过滤器
├── oj-modules/
│   ├── oj-system/                   管理端：管理员 / 用户 / 题目 / 竞赛 / 社区治理
│   ├── oj-friend/                   用户端：登录 / 题库 / 提交 / 报名 / 社区 / 文件
│   ├── oj-judge/                    沙箱池 / 编译执行 / 判题
│   └── oj-job/                      XXL-JOB 任务
└── deploy/
    ├── init.sql                     表结构初始化
    ├── upgrade-submit.sql           已有库的提交表升级脚本
    ├── upgrade-community.sql        竞赛社区增量建表脚本
    └── dev/elasticSearch/           IK 分词插件
```

## 快速开始

**环境要求**：JDK 21、Maven 3.8+、MySQL 8、Redis、RabbitMQ、Elasticsearch 8（含 IK）、Nacos 2、Docker（开启 Remote API）。

```bash
# 1. 初始化数据库（脚本会创建 apex_oj 库并建表）
#    如 Nacos 数据源使用其他库名，请同步修改 deploy/init.sql 中的库名
mysql -uroot -p --default-character-set=utf8mb4 < deploy/init.sql

#    已有库升级：先备份并核对 deploy/upgrade-submit.sql 中的重复记录查询，再执行
#    mysql -uroot -p apex_oj < deploy/upgrade-submit.sql
#    提交历史：执行 deploy/upgrade-submission-history.sql；仅能回填旧表当前保留的最新一次提交
#    mysql -uroot -p apex_oj < deploy/upgrade-submission-history.sql
#    专题题单：执行 deploy/upgrade-learning-collections.sql 创建题单与学习进度表
#    竞赛社区执行 deploy/upgrade-community.sql 创建十张社区表

# 2. 启动中间件：MySQL / Redis / RabbitMQ / Elasticsearch / Nacos
#    判题服务还需要本机 Docker socket，或绑定在回环地址的 Docker Remote API

# 3. 在 Nacos 中创建各服务配置
#    Data ID 形如 oj-gateway-local.yaml、oj-system-local.yaml、
#    oj-friend-local.yaml、oj-judge-local.yaml、oj-job-local.yaml
#    数据源、中间件地址、JWT 密钥、沙箱参数等均在 Nacos 中维护

# 4. 构建
mvn -DskipTests clean install

# 5. 启动（顺序：判题 → 业务 → 网关；各开一个终端）
mvn -pl oj-modules/oj-judge  spring-boot:run
mvn -pl oj-modules/oj-system spring-boot:run
mvn -pl oj-modules/oj-friend spring-boot:run
mvn -pl oj-modules/oj-job    spring-boot:run
mvn -pl oj-gateway           spring-boot:run
```

> 仓库内只保留 `bootstrap.yml`（Nacos 地址与命名空间），运行配置全部外置。Docker 地址必须使用 `unix://...` 或 `tcp://127.0.0.1:2375`，程序会拒绝远程明文 Docker API。管理员账号与题库数据需要自行初始化。

## 与 CodeDojo 的边界

Apex OJ 聚焦组织型竞赛和教学评测，重点放在竞赛生命周期、中文题库检索、报名与赛后排名，以及 Java Docker 判题的容器租约、资源边界和结果回查。它不实现 CodeDojo 的题解社区、每日一题、多语言个人刷题和 AI 用例共识流程。两个项目可以分别展示竞赛组织能力和个人学习闭环，避免用同一套功能重复堆叠。

## 安全边界

判题服务接收的代码、输入和期望输出都按不可信数据处理。服务端会限制代码、用例数量、单用例大小、总输出和资源上限。Docker 容器启用无网络、只读根文件系统、capability drop、`no-new-privileges` 和进程数上限，并以非 root 用户运行；每次提交使用独立容器，提交结束后销毁，避免残留进程污染下一次判题。

### 提交频率配置

`oj-friend` 在同步判题和 RabbitMQ 异步判题分发前，共用 Redis 提交守卫。默认每个用户对同一道题（按练习或竞赛区分）至少间隔 5 秒，相同代码 60 秒内不能重复提交，每个用户每天最多提交 200 次。每日额度按用户累计，练习与竞赛共享。

可在 Nacos 的 `oj-friend-local.yaml` 中调整阈值，省略配置项时使用上述默认值：

```yaml
submit:
  limit:
    cooldown-seconds: 5
    duplicate-window-seconds: 60
    daily-per-user: 200
```

冷却与重复提交标记通过 Redis 原子占位，每日计数按服务本地自然日过期。多时区部署时应统一 JVM 时区。限制依赖 Redis 可用，阈值拒绝发生在任务进入判题队列之前。

完整的部署密钥、Docker Remote API、提交数据保留和生产环境检查说明见 [`docs/SECURITY.md`](docs/SECURITY.md)。

## 设计取舍

| 决策 | 选择 | 放弃的 |
|---|---|---|
| 沙箱 | 每次提交独立容器，结束后销毁 | 容器复用的低延迟，换来提交级隔离 |
| 沙箱并发 | 信号量限制并发数 + 30 秒获取超时 | 高峰期排队，换来不压垮宿主机 |
| 判题 | 同步 + 异步双路径 | 只保留一种会牺牲调试效率或吞吐 |
| 会话 | JWT + Redis | 纯 JWT 无法即时撤销 |
| 检索 | Elasticsearch + IK | MySQL `LIKE` 没有分词与相关性 |
| 分页 | `PageQueryDTO` 统一收口 | 失去“任意页大小”，换来不会因 0 / 负数崩溃 |
| 排名 | XXL-JOB 离线结算 | 实时聚合读放大、存在并发竞态 |
| 配置 | Nacos 集中管理 | 本地 `application.yml` 的“clone 即跑”便利 |

**当前边界**：

- 判题只实现 Java；`ProgramType` 里的 C++ / Go 仍是预留值。
- 题库写侧只落 MySQL，ES 是读侧索引；管理端编辑后不会实时更新 ES。
- 沙箱容器是单机方案；Docker Remote API 只应开在本机或受控内网。
- 运行配置全部在 Nacos，仓库里只有 `bootstrap.yml`；没有本地 `application.yml`。
- 管理员账号与题库数据需要自行初始化，仓库不附带种子数据。

## Roadmap

- 多语言判题：C++ / Go 的编译命令、运行镜像与资源模板
- 提交历史与重判：保留每次提交，支持时间线回看与批量重判
- 队列可靠性：死信、重试、消费积压监控
- 检索一致性：题目写路径发事件，异步重建 ES 索引
- 沙箱强化：接入 gVisor / Firecracker，或把判题调度扩展到多机

---

<p align="center">
  <sub>如果这个项目对你有帮助，欢迎点一个 Star。</sub>
</p>
