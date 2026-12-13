# 专题题单与学习进度

管理员手工选择已有题目并排列顺序。用户加入后逐题标记学习状态，系统按题单的当前顺序返回第一道未完成题。学习状态独立于判题结果，不影响竞赛积分。

## 接口和示例

以下地址包含网关前缀，沿用已有登录请求头。管理员登录后调用 `/system/learning/collections`，普通用户登录后调用 `/friend/learning/collections`。两端分别检查会话身份，用户 ID 从登录上下文获取。大整数 ID 以字符串返回。

| 管理端相对路径 | 用途 |
| --- | --- |
| GET 根路径 | 分页查看全部题单，包括草稿 |
| GET /{id} | 读取元数据和按编排顺序排列的 questionIds |
| POST 根路径 | 新建草稿，data 返回题单 ID |
| PUT /{id} | 完整替换元数据和有序题目列表，保留发布状态 |
| PUT /{id}/publish/1 | 发布非空题单 |
| PUT /{id}/publish/0 | 下架，成员可继续查看已有进度 |

新建和编辑示例，使用目标库中存在的题目 ID。

```json
{"title":"动态规划入门","description":"先练线性状态，再做区间转移","sortOrder":10,"questionIds":["7","5","9"]}
```

标题去除首尾空白后限 1 到 100 个字符，简介限 1000 个字符。sortOrder 默认 0。questionIds 必传，最多 500 道，不允许重复。空数组可保存为草稿。已发布题单的修改立即生效，要清空题目需先下架。

| 用户端相对路径 | 用途 |
| --- | --- |
| GET 根路径 | 查看已发布题单，按 sortOrder、题单 ID 升序 |
| GET ?mine=true | 查看已加入题单，含下架题单，最近加入的排在前面 |
| GET /{id} | 查看已发布题单或自己已加入的下架题单 |
| POST /join/{id} | 加入，重复请求保留首次加入时间 |
| DELETE /join/{id} | 退出，保留学习记录 |
| GET /{id}/progress | 仅成员可读的个人进度和逐题详情 |
| PUT /progress | 更新已加入且仍发布的题单中的一道题 |

列表接收 pageNum、pageSize，默认第 1 页每页 20 条，每页最多 100 条。返回 rows 和 total，越界页保留总数。详情返回 items，含题目 ID、标题、难度、从 0 开始的顺序、个人状态和完成时间。

更新进度时将 collectionId 换成创建接口的返回值。

```json
{"collectionId":"123","questionId":"7","status":2}
```

0 表示未开始，1 表示进行中，2 表示已完成。首次标记完成写入 completedTime，重试保留原值，回退后清空。未记录的题目按未开始统计。列表和详情返回 questionCount、notStartedCount、inProgressCount、completedCount 和 progressPercent，百分比按完成数除以当前题数向下取整，空题单为 0。详情中 nextQuestionId 指向第一道未完成题，未加入、下架或全部完成时为空。

例如按上例加入并标记第 7 题完成，进度为 33%，下一题为 5。移出第 7 题后显示 0/2，重新放回后恢复 1/3。退出后个人记录隐藏，重新加入时恢复。

## 数据与一致性

- tb_learning_collection 保存元数据和发布状态。tb_learning_collection_item 对题单内题目和位置分别设唯一键。编辑在事务中锁定题单、校验题目并整批替换，同一题单并发编辑以最后一次成功写入为准。
- tb_user_collection 唯一标记加入关系。tb_user_collection_progress 用用户、题单、题目三列作主键。分页后只聚合当前页的题单，按当前题目和成员关系关联进度。
- 加入和标记进度时对题单加共享锁，避免与下架或改序交错。标记进度时锁定当前成员行，与退出串行。题库删除先锁定题目，仍被任何题单引用时返回 3503。
- 创建时使用项目统一的 IdWorker 逐条分配 ID。无定时任务、推荐模型或额外运行时依赖。

## 升级与验证

新库用 deploy/init.sql。旧库备份后执行一次 deploy/upgrade-learning-collections.sql，已创建四张表的环境无需重复执行。先建表再更新 System 和 Friend。旧版 Friend 的 /learning/collections/admin 写入口已迁移到 System，列表改用分页响应，进度从零散记录改为包含 items 的详情对象。

定向验证覆盖角色隔离、空草稿发布、题目合法性、进度前置条件、状态汇总和 Mapper 注册。

```sh
mvn -pl oj-modules/oj-system,oj-modules/oj-friend -am \
  -Dtest=CollectionAdminTest,LearningCollectionTest,FriendMapperTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```
