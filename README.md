# Apex OJ · 微服务在线判题平台

> Spring Cloud 微服务架构的在线编程判题（OJ）系统，覆盖题目管理、代码提交、自动判题与排名展示全链路。

## 项目简介

基于 **Spring Cloud** 微服务架构构建的在线判题平台：按职责拆分网关、业务模块与公共组件，评测链路独立部署，面向算法竞赛与教学场景提供稳定、可扩展的判题服务。

## 🏗️ 架构设计

```
oj-gateway ───── 统一网关（路由 / 鉴权）
   │
   ├── oj-api ────────── 对外接口层
   │
   ├── oj-modules ────── 业务模块
   │     ├── oj-system   系统管理 / 题目管理
   │     ├── oj-judge    判题评测（核心链路）
   │     ├── oj-friend   用户社交 / 互动
   │     └── oj-job      定时任务
   │
   ├── oj-common ─────── 公共组件（工具 / 通用模型）
   │
   └── deploy ────────── 部署脚本 + 初始化 SQL
```

## ✨ 核心特性

- **微服务拆分**：网关 / 业务 / 公共三层解耦，独立演进；
- **独立评测链路**：判题模块职责单一，便于横向扩展；
- **完整业务闭环**：题目管理 → 代码提交 → 自动判题 → 排名展示；
- **开箱部署**：`deploy/` 提供初始化 SQL 与部署配置。

## 🚀 快速开始

```bash
# 1. 初始化数据库
mysql -u root -p < deploy/init.sql

# 2. 依次启动模块（网关优先）
./mvnw -pl oj-gateway spring-boot:run
./mvnw -pl oj-modules/oj-system spring-boot:run
./mvnw -pl oj-modules/oj-judge spring-boot:run
```

> 开发环境部署细节见 `deploy/` 目录。
