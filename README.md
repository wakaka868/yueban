# 月伴｜高校女生经期健康与生活智能辅助系统

这是一个可运行的课程项目起始版本，采用前后端分离结构。

## 技术栈
- 后端：Java 21（可先用已安装的 JDK 25 运行）、Spring Boot 3.5.7、Spring MVC、MyBatis
- 数据库：MySQL 8.0
- 前端：Vue 3、Vite、Axios
- 架构：Controller → Service → Mapper → Entity

## 目录
- `backend/`：Spring Boot 后端
- `frontend/`：Vue 3 前端
- `database/`：建库、建表和基础初始化 SQL

## 启动前准备
1. 安装并配置 JDK、Maven、Node.js、MySQL。
2. 在 MySQL Workbench 或命令行中执行 `database/init.sql`。
3. 修改 `backend/src/main/resources/application.yml` 中的数据库用户名和密码。
4. 启动后端：
   ```powershell
   cd backend
   mvn spring-boot:run
   ```
5. 新开一个终端启动前端：
   ```powershell
   cd frontend
   npm install
   npm run dev
   ```
6. 浏览器打开 Vite 输出的本地地址（通常是 `http://localhost:5173`）。

## 当前版本已有功能
- 首页工作台
- 经期记录新增、列表查看、删除
- 基础周期统计接口
- MySQL 持久化
- Vue 前端调用真实后端接口

## 当前版本尚未实现
用户注册/登录、角色权限、症状记录、周期预测算法、健康知识库问答、管理员功能、隐私授权与数据导出/删除流程。这些应在后续迭代中实现并测试。当前接口暂未加入身份认证，**不要存入真实个人健康数据，也不要部署到公网**。

## 接口
- `GET /api/period-records`：记录列表
- `POST /api/period-records`：新增记录
- `DELETE /api/period-records/{id}`：删除记录
- `GET /api/dashboard/summary`：基础统计

## 说明
本项目是课程作业开发起点，不是医疗产品，不能用于诊断或替代医生建议。
