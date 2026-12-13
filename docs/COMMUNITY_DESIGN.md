# 竞赛社区与交流中心技术设计

## 目标与边界

社区服务 Apex OJ 的组织型算法竞赛和教学场景。它围绕一场真实竞赛组织选手交流、向裁判提问、发布赛后复盘，并为帖子互动与内容治理提供完整闭环。现阶段交付后端 API 和持久化设计，复用已有用户身份、竞赛报名关系及站内收件箱，不新建 Maven 子模块，也不重复实现 CodeDojo 的个人刷题、题解共识和 AI 解题讨论。

首版包含通用讨论、赛后竞赛复盘、选手私有提问与经裁判编辑的公开澄清、标签搜索、分页评论与回复、点赞、收藏、帖子订阅、举报、后台审核与定时禁言。竞赛讨论依赖现有 `tb_exam` 和 `tb_user_exam`，不自行维护竞赛副本或参赛名单。内容以纯文本保存，前端必须按纯文本安全呈现，不把社区正文当作可信 HTML。

## 调研所得与本项目取舍

[DOMjudge Team Manual 的 Clarifications 章节](https://www.domjudge.org/docs/manual/main/team.html#clarifications) 将选手的提问与裁判回复作为正式竞赛沟通渠道。默认只有裁判可见提问，裁判可针对单个队伍答复，或将适用于所有人的回复公开。Apex OJ 因而把“原始问题”和“裁判专门撰写的公开澄清”保存到不同字段。公开澄清只展示裁判文本和答复时间，公开查询不选择原始问题、作者或私密答复字段。

[GitHub Discussions 的社区管理文档](https://docs.github.com/en/discussions/managing-discussions-for-your-community/moderating-discussions) 提供了锁定讨论、隐藏不当评论，以及临时或长期限制用户参与等治理手段。本模块采用锁帖、内容隐藏、举报处理与限期禁言，每次后台操作写入审计记录。没有必要照搬通用代码托管站的投票式答案或仓库管理语义。

调研日期为 2026-12-13。以上是公开产品行为的参考，不表示 Apex OJ 已具备对应的页面交互。

## 领域边界与调用链

沿用现有 Maven 模块。用户端 `oj-friend.community` 按 `post`、`comment`、`interaction`、`question` 聚合，每组内部保留 web、service、mapper 和 model。`access` 统一处理用户身份、社区写权限和写前锁。管理端 `oj-system.community` 使用一个 HTTP 入口，内容审核、举报、禁言、审计和答疑各有独立服务。

| 从哪里开始读 | 业务规则 | 持久化或下游 |
|---|---|---|
| `CommunityPostController.create` | `CommunityPostService.create` 校验分类和标签，`CommunityAccess.requireFinishedExam` 确认赛后窗口 | `CommunityPostMapper` 保存正文和标签 |
| `CommunityQuestionController.ask` | `CommunityQuestionService.ask` 检查写权限和正文 | `CommunityQuestionMapper.askDuringContest` 将报名、发布和时间条件放进同一条插入语句 |
| `CommunityModerationController.answerQuestion` | `CommunityQuestionAdminService.answer` 限制一次答复 | `CommunityQuestionAdminMapper` 锁定与更新，再写审计和通知 |
| `CommunityModerationController.resolveReport` | `CommunityReportService.resolve` 校验裁决，`CommunityContentModerationService` 复用直接审核规则 | 内容、举报状态、审计及消息在同一事务提交 |

`oj-common-core` 定义 `CommunityVocabulary` 和错误码。`CommunityInput` 沿用公共校验异常。`oj-common-mybatis` 提供 `InboxNotificationService` 和对应 Mapper，两个应用显式注册该服务，复用 `tb_message_text`、`tb_message`。消息投递要求已有事务，写入失败会中止相应的业务操作。

## 核心业务规则

### 帖子和竞赛窗口

- 用户可以发布普通讨论，分类由稳定枚举定义，标签是经过长度和数量校验的自由文本。
- 竞赛复盘必须关联存在且已发布的竞赛。竞赛结束时间到达之前，创建、列表、详情、评论与互动一律不可见，结束后供已登录用户查看。
- 复盘发布后可由作者修改标题、正文和标签，但不能迁移到另一场竞赛或将复盘改成普通讨论。作者只能软删除自己的内容。
- 普通帖子与复盘都保存纯文本，不渲染来自用户的 HTML。列表、详情和互动入口共享复盘可见条件。系统无法识别用户在普通讨论中手写的剧透，此类内容依靠举报与审核处理。

### 裁判问答和公开澄清

- 只有已报名选手可以在已发布竞赛的 `[start_time, end_time)` 内提问。赛中仅报名选手能访问问答。赛后仍能查自己的问题，查询始终限定竞赛和当前用户。赛前和下架后关闭访问。
- 管理员答复可含一段仅对提问者可见的答复，并可另行提供一段适用于所有人的公开澄清。公开澄清字段只存裁判审阅并主动撰写的内容。
- 竞赛过程中，公开澄清只对报名选手可见。竞赛结束后，所有登录用户可见公开澄清，原始问题仍只有提问者和管理员可以读取。
- 互动和答复通知使用固定文案和业务 ID，避免把正文、原始提问、私密答复或内部治理理由复制到收件箱。裁判需自行确认公开文字适合全场阅读。

### 评论、互动与治理

- 评论通过父评论 ID 支持分层回复。每次请求只读取某个父评论下的一页，避免一次性递归拉取整棵讨论树。回复的父评论必须属于同一帖子并且可见。
- 点赞、收藏和订阅都使用用户与目标复合主键，写入具幂等性。帖子作者与评论作者收到相应的点赞、评论或回复通知，同一用户不重复收到同一条回复通知。
- 用户可以举报帖子或评论。同一用户对同一对象至多有一个待处理举报，已结案后再次出现问题时可重新举报。管理员在锁定举报行的事务中记录裁决和动作。受理、驳回、隐藏、恢复、锁帖、置顶、精华与禁言均留有操作人与原因。
- 隐藏或删除的帖子从用户端消失。隐藏或删除的评论保留楼层、时间、状态及回复数，清空正文和作者信息，以便继续访问已有回复。楼层分页总数包含占位，帖子摘要的评论数只算可见评论。已锁帖子拒绝编辑、新评论和新增互动，仍可撤销互动、举报和删除本人内容。
- 禁言用户在发帖、评论、举报和其他社区写操作开始时被拒绝。管理员添加或解除禁言与用户写操作锁定同一用户行，避免检查禁言与提交内容之间的竞态。
- 读取比赛答疑采用当前数据库时间核验，更新用户时区或缓存竞赛列表不能绕过时间窗口。

## 持久化模型

新增表均使用 InnoDB、`utf8mb4`、雪花 ID 或复合主键，不加外键，延续仓库的既定表结构策略。领域状态在列中按枚举名称存为 `varchar`，Java 枚举作为唯一编码定义，禁止用状态数字分支或难懂的布尔组合。

| 表 | 用途 | 重要约束 / 索引 |
|---|---|---|
| `tb_community_post` | 普通讨论和赛后复盘 | 帖子 ID，`(post_status, is_pinned, is_featured, create_time, post_id)`，另有竞赛、分类和作者索引 |
| `tb_community_post_tag` | 帖子标签 | `(post_id, tag_key)` 唯一，按 `tag_key, post_id` 搜索 |
| `tb_community_comment` | 分层评论与软删除 | `(post_id, parent_comment_id, create_time, comment_id)`，另有可见活动时间和作者索引 |
| `tb_community_post_like` | 帖子点赞 | `(post_id, user_id)` 唯一，`user_id` 索引 |
| `tb_community_post_favorite` | 帖子收藏 | `(post_id, user_id)` 唯一，用户时间线索引 |
| `tb_community_post_subscription` | 帖子订阅 | `(post_id, user_id)` 唯一，用户时间线索引 |
| `tb_community_report` | 用户举报 | `(reporter_id, target_type, pending_target)` 唯一，生成列仅待处理时等于目标 ID，结案后为 NULL |
| `tb_community_user_mute` | 社区禁言记录 | `user_id` 主键，到期自动失效，空值代表无限期 |
| `tb_community_moderation_log` | 管理操作审计 | 目标、操作者、时间索引 |
| `tb_community_contest_question` | 私有提问、私有答复、单独编写的公开澄清 | 竞赛与提问者时间线索引，待答队列索引 |

标签最长 24 字符，每篇帖子至多 8 个，写入前 trim、按 `Locale.ROOT` 规范化去重，原标签文本保留用于展示。帖子标题、正文、评论、问题和答复分别设置固定长度上限，写入前校验，不截断用户内容。所有用户和比赛 ID 引用既有主键。

## HTTP API

所有用户端路由位于用户服务现有 `friend` 网关边界内，所有管理端路由位于现有 `system` 边界内。两端的 `TokenService.requireUser` 是唯一可信身份来源，忽略客户端提交的作者、提问者和管理员 ID。以下列出服务内路径。网关按配置添加 `/friend` 或 `/system` 前缀。分页使用 `pageNum` 和 `pageSize`，默认第 1 页、每页 20 条，每页限制为 1 到 100 条。返回 ID 使用十进制字符串。

| 路由 | 说明 |
|---|---|
| `GET /community/categories` | 返回帖子分类枚举和展示文案 |
| `GET /community/posts` | 分页搜索帖子，可按分类、比赛、标签、本人内容、已收藏或已订阅过滤 |
| `POST /community/posts` | 创建普通讨论或赛后复盘 |
| `GET /community/posts/{postId}` | 查询可见详情及当前登录用户的互动状态 |
| `PUT /community/posts/{postId}` / `DELETE ...` | 作者修改或软删除 |
| `GET/POST /community/posts/{postId}/comments` | 读取时传 `parentId`，创建时传 `content` 与可选的 `parentCommentId` |
| `DELETE /community/posts/{postId}/comments/{commentId}` | 作者删除自己的评论 |
| `PUT /community/posts/{postId}/like` | 幂等点赞开关 |
| `PUT /community/posts/{postId}/favorite` | 幂等收藏开关 |
| `PUT /community/posts/{postId}/subscription` | 幂等订阅开关 |
| `POST /community/reports` | 举报他人的帖子或评论 |
| `GET /community/reports` | 我的举报及处理时间，不含管理员身份或内部理由 |
| `POST /community/exams/{examId}/questions` | 报名选手提交竞赛中的私有问题 |
| `GET /community/exams/{examId}/questions` | 提问者查看自己的问题与私密答复 |
| `GET /community/exams/{examId}/clarifications` | 比赛进行时仅限参赛者，结束后提供裁判公开澄清 |
| `GET /community/moderation/reports` | 管理员查询待处理举报 |
| `GET /community/moderation/logs` | 管理员分页查询治理审计，可按目标筛选 |
| `PUT /community/moderation/reports/{reportId}` | 记录举报裁决并执行对应内容操作 |
| `PUT /community/moderation/posts/{postId}` | 锁定、置顶、精华、隐藏或恢复帖子 |
| `PUT /community/moderation/comments/{commentId}` | 隐藏或恢复评论 |
| `PUT /community/moderation/users/{userId}/mute` / `DELETE ...` | 添加或解除禁言 |
| `GET /community/moderation/questions` | 按 `examId` 和 `status` 过滤，默认 OPEN，支持 ANSWERED、ALL |
| `PUT /community/moderation/questions/{questionId}` | 私有答复和公开澄清至少填写一项，并提供审计原因 |

点赞、收藏和订阅均采用 `PUT { "active": true|false }` 的幂等请求。举报裁决和管理操作请求必须提供原因。用户端和管理员端返回项目现有的 `R` 或 `TableDataInfo` 结构。

### 联调样例

裁判由现有管理员身份承担，尚未引入按场次授权的裁判角色。各操作中的 ID 仅为示意。

```http
POST /friend/community/exams/201/questions
Content-Type: application/json

{"content":"输入范围是否包含零？"}

PUT /system/community/moderation/questions/701
Content-Type: application/json

{"privateAnswer":"你的理解正确。","publicClarification":"本题允许输入零。","reason":"补充输入范围"}

POST /friend/community/posts
Content-Type: application/json

{"type":"CONTEST_REVIEW","examId":"201","category":"STRATEGY","title":"如何安排读题时间","content":"先评估每题的实现成本。","tags":["时间分配","团队赛"]}

POST /friend/community/reports
Content-Type: application/json

{"targetType":"COMMENT","targetId":"801","reason":"SPAM","description":"重复发布广告"}

PUT /system/community/moderation/reports/901
Content-Type: application/json

{"decision":"RESOLVE","action":"HIDE","reason":"确认重复发布广告"}
```

- 普通讨论传 `DISCUSSION` 并省略 `examId`。编辑用 `PUT` 提交分类、标题、内容及完整标签列表。未提供标签时清空标签。分类从 `/community/categories` 获取。
- 帖子查询支持 `category`、`examId`、`tag`、`keyword` 组合过滤。关键词最多 100 字，使用字面包含匹配，百分号和下划线没有通配含义。标签按规范化键匹配。
- `scope` 可选 `PUBLIC`、`MINE`、`FAVORITES` 或 `SUBSCRIBED`。默认公开列表先按置顶、精华排序，再按创建时间及 ID 倒序。订阅页按最近可见评论时间倒序，无可见评论时使用发帖时间，返回 `lastActivityTime`。订阅依靠主动拉取，不逐条推送给所有订阅者。
- 举报类别有 `SPAM`、`ABUSE`、`OFF_TOPIC`、`PRIVACY` 和 `OTHER`。裁决 `REJECT` 只能搭配 `NO_ACTION`，`RESOLVE` 可搭配 `NO_ACTION`、`HIDE` 或针对帖子的 `LOCK`。
- 直接管理使用 `action`、`reason`。帖子支持 `LOCK/UNLOCK`、`PIN/UNPIN`、`FEATURE/UNFEATURE` 和 `HIDE/RESTORE`，评论限 `HIDE/RESTORE`。禁言传 `reason` 及可选的本地时间 `expiresAt`，解除禁言用查询参数 `reason`。审核原因最多 500 字。
- 写操作返回 `R`，成功码为 1000。新增业务错误码包括锁帖 3005、禁言 3006、状态冲突 3007。不可见资源按 3003 处理，重复待处理举报返回 3004。分页返回 `TableDataInfo`。

## 一致性、并发和滥用控制

帖子、评论、点赞、收藏、订阅、提问、举报、举报裁决和管理操作均由 Service 开启事务。标签与帖子使用同一事务写入。发通知与互动动作使用同一事务写入已有消息表，不能出现“互动成功但通知事务失败却返回成功”的状态。不存在用户间“批量广播”路径，避免单个比赛答复同步插入上万消息，公开澄清通过分页接口拉取。

复合主键防止并发重复点赞/收藏/订阅。举报处理先 `SELECT ... FOR UPDATE` 锁定举报行，再校验待处理状态、应用唯一动作、写入审计、更新裁决。裁判答复通过条件更新保证仅在 `OPEN` 状态提交一次。作者编辑/删除均带作者 ID 和当前内容状态条件。时间窗在写入或读取事务内按数据库时间再次检查。

首版限制单次请求规模。帖子正文最多 10,000 字，评论和私有提问最多 2,000 字，裁判答复/澄清最多 2,000 字，每页最多 100 项，每帖至多 8 标签，每批次只处理一个帖子。数字常量集中为有名称的校验常量，业务状态使用枚举。限流设施如有需要后续复用公共 API 网关能力，本次不新建一套 Redis 限流规则。

## 迁移和运行

1. 备份数据库后执行 `deploy/upgrade-community.sql`。该脚本在已选择的目标库中一次性创建十张新表，不改动既有表及数据，禁止重复执行。
2. 新库初始化脚本 `deploy/init.sql` 包含同样的社区表结构，供新部署直接使用。
3. 检查十张新表、主键、唯一键和查询索引后再部署 friend 与 system 服务。
4. API 路由必须落在现有已认证网关边界，社区接口不加入匿名白名单。
5. 回滚时先停止社区写流量，保留审计及讨论数据，另行备份后删除新表，不自动删除任何生产数据。

执行数据库迁移属于有后果的外部操作，必须在目标环境由管理员确认。本次代码实现和自动化验证不连接生产数据库。

## 验收矩阵

| 场景 | 预期 |
|---|---|
| 未报名用户在竞赛中读取私有问题或公开澄清 | 被拒绝且无数据泄露 |
| 报名选手读取另一选手的私有问题或私密答复 | 查询不返回数据 |
| 非报名用户在比赛中访问公开澄清 | 不返回内容 |
| 竞赛结束后查看公开澄清 | 只返回裁判公开文字，不包含原始问题和身份 |
| 比赛结束前创建/搜索/评论赛后复盘 | 拒绝或不可见 |
| 同一用户并发创建两次点赞/收藏/订阅 | 数据库唯一键保证单行，返回结果稳定 |
| 非作者修改或删除帖子 | 影响零行，作为不存在处理 |
| 已锁帖子添加评论或互动 | 写入被拒绝 |
| 被禁言用户与管理员并发写入/禁言 | 用户行锁序列化后，新写入被拒绝 |
| 重复裁决同一举报或回复已答问题 | 条件检查失败，不重复执行治理动作/消息 |
| 标签含 SQL 通配符、超长文本、重复大小写标签 | 参数绑定安全，超限拒绝，规范化去重 |
| 回复其他帖子内评论或已隐藏评论 | 拒绝 |

### 定向验证

在 JDK 21 环境下可以单独运行社区单元测试。普通测试入口不自动执行下方的数据库集成测试。

```sh
mvn -pl oj-modules/oj-friend,oj-modules/oj-system -am -Dtest='Community*Test' -Dsurefire.failIfNoSpecifiedTests=false test
```

集成测试仅接受 `127.0.0.1` 上名为 `apex_community_test_数字` 的专用空库。先在隔离 MySQL 8 实例中将 `deploy/init.sql` 的默认库名替换成该专用库名并初始化，设置 `COMMUNITY_TEST_DB`、`COMMUNITY_TEST_PORT`、`COMMUNITY_TEST_USER`、`COMMUNITY_TEST_PASSWORD`。不要使用业务库。两个测试调用 Service 与真实 MyBatis Mapper，模拟登录身份，在独立 JDBC 事务中写入样例并回滚。网关、真实登录以及 Spring 事务代理另行联调。

```sh
mvn -pl oj-modules/oj-friend,oj-modules/oj-system -am -Dtest='Community*IT' -Dsurefire.failIfNoSpecifiedTests=false test
```
