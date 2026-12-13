# 用户站内消息接口

所有接口位于 `oj-friend`，依赖网关已认证的用户上下文。服务端从 `ThreadLocalUtil` 获取接收用户 ID，客户端不能指定目标用户。

## 查询消息

`GET /user/message/list?pageNum=1&pageSize=10&read=false&keyword=排名&from=2026-12-01&to=2026-12-31`

- `pageNum` 默认 1，最小为 1。
- `pageSize` 默认 10，范围 1 到 100。
- `read` 可省略表示全部，`false` 只返回未读，`true` 只返回已读。
- `deleted` 默认 `false`，筛选个人回收站时设为 `true`。
- `keyword` 在标题和正文中匹配，最多使用前 100 个字符。
- `from`、`to` 使用 `yyyy-MM-dd`，按闭区间日期筛选。开始日期晚于结束日期时返回空列表。
- 列表按创建时间倒序，再按消息 ID 倒序。每条记录返回 `messageId`、标题、正文、创建时间和 `read` 状态。

## 未读数量

`GET /user/message/unread-count` 返回当前登录用户的未读消息数。

## 查看消息详情

`GET /user/message/detail?messageId={id}` 仅能读取当前用户收到且尚未删除的消息。首次打开时会标记为已读并返回最新状态；消息不存在、属于其他用户或已在回收站时返回失败。

## 标记已读

- `POST /user/message/read?messageId={id}` 标记当前用户收到的指定消息。
- `POST /user/message/read-all` 将当前用户所有未读消息标记为已读。
- `POST /user/message/delete?messageId={id}` 从当前用户收件箱软删除一条消息。
- `POST /user/message/delete-all` 软删除当前用户收件箱中的全部消息。
- `POST /user/message/restore?messageId={id}` 从个人回收站恢复消息。
- `POST /user/message/batch/read`、`/batch/delete`、`/batch/restore` 分别批量已读、软删除和恢复。JSON 请求体格式为 `{"messageIds":[123,456]}`，每次须提供 1 到 100 个不同的正整数 ID。

单条更新使用接收用户 ID 和消息 ID 共同限制，重复标记不会覆盖首次阅读时间。删除只对当前用户隐藏投递记录，不物理删除消息正文；未读数与已读操作忽略已删除消息。恢复操作只恢复该用户自己的投递记录。消息正文和状态以 MySQL 为准，列表查询不依赖 Redis。

批量操作同样以当前接收用户作为 SQL 条件，不属于该用户的 ID 不会被修改。响应数据为实际受影响的记录数，已处于目标状态的消息不重复计数。

## 数据库升级

新建数据库使用 `deploy/init.sql`。已有数据库需先备份，再分别执行一次 `deploy/upgrade-message-read.sql` 与 `deploy/upgrade-message-delete.sql`，以增加已读/删除时间字段和查询索引。
