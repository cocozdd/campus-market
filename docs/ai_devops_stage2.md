# AI + DevOps 计划：阶段二（性能回归检测）

本阶段目标：在 CI 中引入性能回归检测，避免接口延迟与吞吐退化，同时形成可量化的性能基线。

---

## 目标与范围

- **目标**：对关键接口进行基线压测，自动对比 P95/平均延迟、吞吐、错误率。
- **范围**：基于 JMeter 的非功能测试，默认手动触发（workflow_dispatch）。
- **定位**：不替代完整压测，仅作为回归保护网。

---

## 核心交付物

1. **CI 工作流**
   - 路径：`.github/workflows/perf-regression.yml`
2. **基线配置**
   - 路径：`performance/baselines/campus-market.json`
3. **分析脚本**
   - 路径：`scripts/perf-regression-check.py`

---

## 执行流程

1. GitHub Actions 手动触发 `Performance Regression`
2. 启动依赖：Postgres / Redis / Kafka / MinIO
3. 启动后端（Spring Boot）
4. 运行 JMeter 脚本：
   - `performance/jmeter/campus-market.jmx`
5. 生成 JTL 结果并与基线对比
6. 输出性能摘要并保存 artifacts

---

## 评估指标

- **P95 延迟**：95 分位响应时间
- **平均延迟**：平均响应时间
- **错误率**：失败请求 / 总请求
- **吞吐**：Requests/sec

---

## 基线与阈值

基线定义在：
`performance/baselines/campus-market.json`

可根据首次稳定跑出来的结果更新基线；阈值通过 tolerance 控制。

---

## 面试可用表述

“我把 JMeter 的基线压测接入 CI，自动对比 P95、平均延迟、吞吐和错误率，并把结果作为 artifacts 产出。这样每次发布前都能快速发现性能回归。”

