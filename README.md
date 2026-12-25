# 月伴｜高校女生经期健康与生活智能辅助系统

本项目采用前后端分离结构，面向课程设计演示，围绕经期记录、周期统计与日常身心状态记录提供个人工作台。

## 技术栈
- 后端：Java 21、Spring Boot 3.5.7、Spring MVC、MyBatis
- 数据库：MySQL 8.0
- 前端：Vue 3、Vite、Axios
- 分层：Controller → Service → Mapper → Entity
- 页面切换：Vue 响应式状态 + URL hash，无需额外安装 Vue Router

## 项目目录
- `backend/`：Spring Boot 后端
- `frontend/`：Vue 3 前端
- `database/`：数据库建表和初始化 SQL
- `docs/`：项目说明文档

## 当前页面与功能
- **首页概览**：记录统计、最近经期、周期提示、最近身心状态和快捷入口。
- **经期日历**：月份切换、日期选择、经期记录/预测区间标记、日期详情、本月记录摘要。
- **周期分析**：平均/最短/最长周期、周期波动、历史周期图、下次经期估算、数据解读。
- **经期记录**：历史列表、关键词搜索、经量筛选、日期排序、记录详情展开、删除、CSV 导出。
- **添加记录**：开始日期、结束日期、经量、备注、日期校验和记录时长提示。
- **身心状态**：疼痛/头痛/疲劳等级、情绪、睡眠、运动记录；生活提示；近期均值、趋势图、情绪分布、筛选、删除和 CSV 导出。
- **系统说明**：功能介绍、使用流程、技术组成、数据管理方式和当前功能边界。

以上数据均来自本项目已有后端接口和数据库记录；图表与统计为前端根据已保存记录计算，不包含虚构的健康数据。周期预测和阶段判断属于估算，不构成医学诊断。

## 环境准备
建议安装 JDK 21、Maven 3.9.x、Node.js 20/22 LTS、MySQL 8.0。

## 数据库初始化
在 MySQL 中执行：
- `database/init.sql`
- `database/wellbeing.sql`

按本机 MySQL 配置设置后端环境变量 `DB_PASSWORD`，不要把数据库密码提交到 Git 仓库。

## 启动后端
在 PowerShell 中进入 `backend`：
```powershell
mvn spring-boot:run
```

## 启动前端
新开终端进入 `frontend`：
```powershell
npm install
npm run dev
```
浏览器打开 Vite 输出的本地地址，通常为 `http://localhost:5173/`。

## 主要接口
- `GET /api/period-records`
- `POST /api/period-records`
- `DELETE /api/period-records/{id}`
- `GET /api/dashboard/summary`
- `GET /api/period-records/analysis`
- `GET /api/wellbeing-records`
- `POST /api/wellbeing-records`
- `DELETE /api/wellbeing-records/{id}`
- `GET /api/wellbeing-records/summary`

## 当前限制与隐私提醒
当前版本未实现用户注册/登录、身份认证、多用户数据隔离、云端同步或医疗诊断功能。预测结果仅供记录参考。请勿录入真实个人健康数据，也不要部署到公网。
