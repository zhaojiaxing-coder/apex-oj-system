# 用户站内消息接口

所有接口位于 `oj-friend`，依赖网关已认证的用户上下文。服务端从 `ThreadLocalUtil` 获取接收用户 ID，客户端不能指定目标用户。

## 查询消息

`GET /user/message/list?pageNum=1&pageSize=10&read=false`

- `pageNum` 默认 1，最小为 1。
- `pageSize` 默认 10，范围 1 到 100。
- `read` 可省略表示全部，`false` 只返回未读，`true` 只返回已读。
- 列表按创建时间倒序，再按消息 ID 倒序。每条记录返回 `messageId`、标题、正文、创建时间和 `read` 状态。

## 未读数量

`GET /user/message/unread-count` 返回当前登录用户的未读消息数。

## 标记已读

- `POST /user/message/read?messageId={id}` 标记当前用户收到的指定消息。
- `POST /user/message/read-all` 将当前用户所有未读消息标记为已读。
- `POST /user/message/delete?messageId={id}` 从当前用户收件箱软删除一条消息。
- `POST /user/message/delete-all` 软删除当前用户收件箱中的全部消息。

单条更新使用接收用户 ID 和消息 ID 共同限制，重复标记不会覆盖首次阅读时间。删除只对当前用户隐藏投递记录，不物理删除消息正文；未读数与已读操作忽略已删除消息。消息正文和状态以 MySQL 为准，列表查询不依赖 Redis。

## 数据库升级

新建数据库使用 `deploy/init.sql`。已有数据库需先备份，再分别执行一次 `deploy/upgrade-message-read.sql` 与 `deploy/upgrade-message-delete.sql`，以增加已读/删除时间字段和查询索引。
