# 为什么这么设计：apex-oj-system 的六条决策

> 本文回答一个问题：**判题链路的边界为什么这样划，哪些方案被代码本身否决过。**
> 机制细节见 README，本文只讲判断与代价。

---

## 先给结论

判题系统的第一约束是：**不可信代码的执行不能影响可信结果，判题结果的产生不能依赖业务服务的存活。**

由此推出三条边界——执行边界（沙箱）、依赖边界（judge 单向）、时间边界（同步/异步）。下文六条决策都围绕这一条展开。

---

## D1 依赖边界：判题上下文由 DTO 全量携带，judge 不回头查库

**决策**：提交入口 `oj-friend` 的 `buildJudgeSubmitDTO` 一次性备齐判题所需上下文——题目（ES 命中直接用，未命中查 MySQL 并回填 ES）、用例、限制、拼好 main 函数的完整代码。judge 只消费 DTO。

**理由**：judge 的 pom 只依赖 oj-api、oj-common-rabbitmq、mysql-connector-j、docker-java——**全仓库唯一 @FeignClient 方向是 oj-friend→oj-judge**，判题服务可以不带业务模块独立部署。

**否决**：judge 自己查 MySQL/ES——把判题链路反向耦合进题库，每次判题多一次数据库往返；judge 通过 Feign 回调 oj-friend 取题目——双向依赖，业务服务不可用会直接卡住判题。

**代价**：DTO 契约变宽（题目、用例、限制、代码全在里面），契约变更需要两端同步。

---

## D2 结果通道：judge 直接覆盖写库，currentTime 作提交代次水位线

**决策**：`saveUserSubmit` 用 judge 自己的 Mapper 按 (userId, questionId, examId) delete+insert，只留最新一次结果；前端回查用 `(create_time >= currentTime or update_time >= currentTime)` 过滤，未命中返回 IN_JUDGE。

**理由**：判题服务写完结果即完成职责，**结果落库不经过业务服务**——业务挂了判题照常完成。currentTime 是提交代次的水位线：异步判题期间库里可能还是上一次提交的旧结果，按提交时刻过滤才能只认本次之后落库的数据。

**否决**：judge Feign 回调 oj-friend 保存结果——反向依赖，业务不可用会阻塞结果落库；保留全部提交历史按 submit_id 取最新——与当前「只留最新」模型冲突，「提交历史」已在 README 已知边界声明不做。

**代价（不美化）**：覆盖写不是原子的——delete+insert 无 `@Transactional`（全仓库无此注解），极端时序下查询可能看到中间态；由 currentTime 水位线 + IN_JUDGE 兜住，而不是事务。

---

## D3 异常兜底：任何判题异常都转成确定性失败记录

**决策**：`doJudgeJavaCode` 用 try/catch 包住全过程，沙箱不可用、取容器超时等异常被转成一条失败结果（pass=0、score=0、exeMessage 记原因）落库。

**理由**：源码注释直说：不兜底则用户提交永远停在「判题中」，且 MQ 消费端会因异常**无限重投同一条消息**。一条失败记录同时解决用户可见状态与消费端重投两个问题。

**否决**：异常上抛交给 MQ 重试——无限重投；吞异常不落库——提交永久无终态。

**代价**：瞬时故障（容器暂时拿不到）被降级为「判题失败」，没有自动重试——用户需要手动重新提交。这是「必须有终态」换来的。

---

## D4 沙箱：容器池复用，仓库里留着被否决方案的对照代码

**决策**：`DockerSandBoxPool` 启动时预热 poolSize（默认 4）个容器放入 `ArrayBlockingQueue`；借出 poll(30s)，归还前先删代码文件防串。并发正确性靠局部化：容器 ID 与代码路径只放在请求局部变量（Service 是单例）。

**理由**：容器创建与镜像拉取是判题链路最贵的一步，池化把成本挪到服务启动期，单次判题只剩编译与执行。

**否决（有实物证据）**：仓库里真实存在 `SandboxServiceImpl`——一次提交一容器（create/start/stop/remove）、单例成员变量持有容器 ID、编译无超时、不检查 awaitCompletion 返回值、createExecCmd 误用常量。**全仓库 grep 确认它没有任何注入点**，实际只注入 `ISandboxPoolService`。它没有被删除，作为「这个方案的坑在哪」的活教材留在代码里。

**代价**：池化容器跨提交复用，隔离强度低于一提一容器；靠「归还前删文件 + 局部变量」约束，而不是容器生命周期约束。

---

## D5 时间边界：同步 + 异步双路径，判定逻辑只有一份

**决策**：`POST /user/question/submit` 走 OpenFeign 直连 judge，请求线程等结果；`POST /user/question/rabbit/submit` 投递持久化队列异步判。两条路径共用同一个 `doJudgeJavaCode`。

**理由**：同步便于调试与即时回显；异步把判题耗时从 HTTP 连接剥离，提交峰值先落队列削峰。判定逻辑单份，避免两套实现语义漂移。

**代价（诚实记账）**：队列仅 durable=true——**无死信、无重试、无 ACK**，消费者也无 try-catch（靠 D3 的兜底转成失败结果）。「服务挂了任务不丢」只由队列持久化支撑，消费失败本身没有补偿机制。

---

## D6 判定顺序：先比输出，再校资源；stdout 按 Frame 累加

**决策**：先逐行 `String.equals` 比对期望输出（长度不等直接 NOT_ALL_PASSED），通过后才校内存/时间；score = difficulty × 100；stdout 按 Frame 累加拼接。

**理由**：`CodeRunStatus` 的文案是「运行结果正确，但是超出空间/时间限制」——**资源超限只在答案本身正确时才有意义**，所以正确性比对在前。stdout 若每次 onNext 直接赋值，多行输出只剩最后一帧，会产生系统性误判。

**否决**：按通过用例比例给分——与「全通过才算过」模型冲突；先判资源再判输出——输出错误会被超时信息掩盖。

**代价**：不做部分正确判定，String.equals 精确比对对行尾空格等格式差异零容忍。

---

## 明确不写的（无证据，避免误导）

端到端不丢消息、Docker Remote API 的安全加固（仅文档建议未落地）、gVisor/Firecracker 替代方案、judge 独立扩容的容量结论、覆盖写的原子性保证、多租户强隔离——这些当前都没有代码或数据支撑，README 与本文均不做声称。
