# 提交历史与判题复盘技术方案

## 目标

永久保存每次用户提交，提供当前用户的分页历史与单次提交详情，同时保持现有题目结果查询、竞赛计分和榜单读取“每题最新一次结果”的行为。

## 当前行为

`oj-friend` 生成 `submitId`，同步 Feign 与异步 RabbitMQ 共用判题 DTO。`oj-judge` 判题结束后调用 `saveLatest`，MySQL 通过 `(user_id, question_id, exam_scope, is_practice)` 唯一键覆盖 `tb_user_submit`。因此同一题后续提交会覆盖代码、结果、用例详情和时间。竞赛结算直接从这张表汇总分数。

## 数据模型

保留 `tb_user_submit` 作为最新结果投影，新增 `tb_user_submission` 作为永久提交记录：

- 主键使用客户端入口生成并沿用的 `submit_id`，消息重投只更新相同记录，不创建重复历史。
- 保存用户、题目、竞赛、语言、代码、判题状态、结果摘要、逐用例结果、分数、提交时间和判题完成时间。
- 新请求在 dispatch 前写入 `JUDGING`；判题结束后按 `submit_id` 更新成 `ACCEPTED`、`WRONG_ANSWER`、`COMPILE_ERROR`、`TIME_LIMIT_EXCEEDED`、`MEMORY_LIMIT_EXCEEDED` 或 `SYSTEM_ERROR`。
- 同一 `submit_id` 重复消费采用幂等更新。完成记录不可被较旧任务覆盖；入口生成的 ID 作为全局顺序键只用于同一用户、题目和竞赛作用域比较。
- 保留 `tb_user_submit` 的原唯一键与 upsert 行为，排名仍只按最新提交计分。

历史表索引覆盖用户与提交时间、用户与题目/竞赛/时间及竞赛/用户/题目的常用访问路径。历史列表只能按当前登录用户查询，可选题目、竞赛、状态、提交时间范围筛选，默认按提交时间倒序，分页大小设上限。单次详情同时校验 `submit_id` 和用户 ID。

## 请求与队列边界

提交入口先校验用户、题目和用例，再写入历史 `JUDGING` 行。同步判题或 MQ 投递失败时把对应行更新为 `SYSTEM_ERROR`，避免永久显示判题中。异步消息重投以相同 submitId 幂等完成。升级前队列中的缺失 submitId 消息仍由判题服务生成 ID 并维护旧的最新结果表，因为无法关联入口历史行，所以不写入提交历史。

这不是事务型 outbox。MySQL 插入成功而进程在 RabbitMQ 投递前崩溃时，任务可能没有入队。首版不会自动回收这类 `JUDGING` 记录；历史列表和详情会保留原状态与提交时间，调用方可以识别长时间未完成的记录。后续如需强投递保证，再单独引入 outbox 与补投任务。升级前队列中缺失 submitId 的旧消息无法安全去重，因此只维护旧最新结果，不伪造历史记录。

## 迁移

新库在 `deploy/init.sql` 建立历史表。已有库执行独立的 `deploy/upgrade-submission-history.sql`：创建历史表，并将 `tb_user_submit` 中当前保留的最新行回填为一条历史记录。旧行的状态只能按 `pass` 推导为通过或答案错误，编译失败、超时等原始状态已无法恢复。升级前已被覆盖的旧尝试无法恢复。迁移可在停止写入与备份后执行，回填使用原 submit_id 保持结果可追溯。

应用发布顺序为数据库迁移、Friend / Judge 服务升级。迁移期间旧服务仍可继续维护最新结果表；新版本判题开始写历史表后才开放历史查询入口。升级脚本会创建新表并执行回填，只对执行前备份后、处于维护窗口的目标库运行一次。

## 兼容与验收

- `tb_user_submit` 的字段、唯一键和比赛汇总 SQL 不变。
- 每个新提交在进入判题路径前都有唯一 `JUDGING` 记录。
- 同步成功、异步成功、编译失败、执行失败和沙箱异常均更新对应历史行。
- 相同 MQ 消息重投不会产生第二条历史记录。
- 用户不能查询他人提交，即使猜到 submitId 也不能读取代码。
- 历史列表的筛选、排序和分页稳定；最新结果查询与竞赛排名保持既有语义。
- 快速验证运行受影响模块编译和针对 mapper / DTO 的定向检查，不运行全量测试。

## 已实现接口

- `POST /user/question/submit` 同步响应增加 `submitId` 和 `submissionStatus`。
- `POST /user/question/rabbit/submit` 受理成功时返回 `submitId`。
- `GET /user/question/submissions` 分页列出当前用户历史，支持 `questionId`、`examId`、`status`、`fromTime` 和 `toTime` 筛选；状态值忽略大小写，时间为 ISO 本地日期时间。
- `GET /user/question/submissions/{submitId}` 查看提交代码与逐用例结果，仅当前用户可读。
- 可用状态为 `JUDGING`、`ACCEPTED`、`WRONG_ANSWER`、`COMPILE_ERROR`、`TIME_LIMIT_EXCEEDED`、`MEMORY_LIMIT_EXCEEDED`、`SYSTEM_ERROR`。

首次打开历史详情返回当前判题状态。处于 `JUDGING` 时可重复请求同一详情接口，判题完成后将返回终态和逐用例结果。

## 实施范围

本阶段新增数据模型、升级脚本、判题生命周期状态、Friend 历史查询接口、详情接口和文档。暂不加入代码差异视图、重新判题、排行榜历史快照、C++ / Go 执行器和 outbox。
