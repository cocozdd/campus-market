# Day 1-2 缓存监控功能测试指南

## 📋 测试前准备

### 1. 启动Docker依赖服务

```bash
# 在项目根目录执行
docker-compose up -d postgres redis kafka minio

# 等待服务启动（约30秒）
docker-compose ps

# 验证服务状态
docker ps | grep campus
```

预期看到4个容器：
- campus-postgres (端口15432)
- campus-redis (端口6379)
- campus-kafka (端口29092)
- campus-minio (端口9000, 9090)

### 2. 编译并启动后端

```bash
# 编译（如果之前未完成）
./mvnw clean compile -DskipTests

# 启动Spring Boot应用
./mvnw spring-boot:run
```

等待启动完成，看到日志：
```
Tomcat started on port(s): 8080 (http)
Started CampusMarketApplication in X.XXX seconds
```

---

## ✅ 测试步骤

### 测试1：验证缓存指标API

#### 步骤1.1 - 冷启动查询（预期命中率0%）

```bash
curl -s http://localhost:8080/api/metrics/cache | jq '.'
```

预期输出（所有命中率为0或NaN）：
```json
{
  "timestamp": "2026-01-07T00:15:30",
  "caches": {
    "goods_detail": {
      "hits": 0,
      "misses": 0,
      "total": 0,
      "hitRate": 0.0
    },
    "goods_list": {
      "hits": 0,
      "misses": 0,
      "total": 0,
      "hitRate": 0.0
    },
    "hot_goods": {
      "hits": 0,
      "misses": 0,
      "total": 0,
      "hitRate": 0.0
    },
    "chat_unread": {
      "hits": 0,
      "misses": 0,
      "total": 0,
      "hitRate": 0.0
    }
  }
}
```

#### 步骤1.2 - 触发缓存未命中

```bash
# 查询商品列表（第一次，缓存MISS）
for i in {1..10}; do
  curl -s http://localhost:8080/api/goods > /dev/null
  echo "请求 $i 完成"
done

# 查询商品详情（ID 1-3）
for id in {1..3}; do
  curl -s http://localhost:8080/api/goods/$id > /dev/null
  echo "商品详情 $id 查询完成"
done

# 查询热门商品
curl -s http://localhost:8080/api/goods/hot > /dev/null
echo "热门商品查询完成"
```

#### 步骤1.3 - 再次查询（预期命中率提升）

```bash
# 重复查询（应该命中缓存）
for i in {1..20}; do
  curl -s http://localhost:8080/api/goods > /dev/null
done

for id in {1..3}; do
  for j in {1..5}; do
    curl -s http://localhost:8080/api/goods/$id > /dev/null
  done
done

for i in {1..10}; do
  curl -s http://localhost:8080/api/goods/hot > /dev/null
done
```

#### 步骤1.4 - 查看缓存命中率

```bash
curl -s http://localhost:8080/api/metrics/cache | jq '.caches'
```

预期输出（命中率应显著提升）：
```json
{
  "goods_detail": {
    "hits": 15,        // 3个商品 × 5次
    "misses": 3,       // 首次查询
    "total": 18,
    "hitRate": 83.33   // ✅ 目标 >80%
  },
  "goods_list": {
    "hits": 20,        // 重复查询20次
    "misses": 10,      // 首次查询10次
    "total": 30,
    "hitRate": 66.67   // ✅ 合理范围
  },
  "hot_goods": {
    "hits": 9,         // 10次查询，首次MISS后9次HIT
    "misses": 1,
    "total": 10,
    "hitRate": 90.0    // ✅ 目标 >85%
  }
}
```

---

### 测试2：验证Prometheus指标导出

```bash
# 查询Prometheus metrics端点
curl -s http://localhost:8080/actuator/prometheus | grep cache_hits
```

预期输出（包含counter指标）：
```
# HELP cache_hits_total Goods detail cache hits
# TYPE cache_hits_total counter
cache_hits_total{cache="goods_detail",} 15.0
cache_hits_total{cache="goods_list",} 20.0
cache_hits_total{cache="hot_goods",} 9.0
cache_hits_total{cache="chat_unread",} 0.0

# HELP cache_misses_total Goods detail cache misses
# TYPE cache_misses_total counter
cache_misses_total{cache="goods_detail",} 3.0
cache_misses_total{cache="goods_list",} 10.0
cache_misses_total{cache="hot_goods",} 1.0
cache_misses_total{cache="chat_unread",} 0.0
```

---

### 测试3：验证缓存失效后重新统计

#### 步骤3.1 - 清空Redis缓存

```bash
docker exec -it campus-redis redis-cli FLUSHDB
```

#### 步骤3.2 - 再次访问

```bash
# 重新访问，应该全部MISS
curl -s http://localhost:8080/api/goods > /dev/null
curl -s http://localhost:8080/api/goods/1 > /dev/null
```

#### 步骤3.3 - 查看累计统计

```bash
curl -s http://localhost:8080/api/metrics/cache | jq '.caches.goods_detail'
```

预期：
```json
{
  "hits": 15,     // 保持之前的累计值（Micrometer Counter只增不减）
  "misses": 4,    // +1（清空后再次MISS）
  "total": 19,
  "hitRate": 78.95
}
```

**说明**：Micrometer的Counter是累计值，不会因为Redis清空而重置。只有重启应用才会归零。

---

## 📊 成功标准

### ✅ 必须通过的验证

1. **API端点可访问**
   - [ ] `/api/metrics/cache` 返回200状态码
   - [ ] 返回JSON包含4个缓存类型

2. **命中率计算正确**
   - [ ] 初始状态：hitRate = 0
   - [ ] 重复访问后：`goods_detail` 命中率 > 70%
   - [ ] 重复访问后：`hot_goods` 命中率 > 80%

3. **Prometheus集成**
   - [ ] `/actuator/prometheus` 包含 `cache_hits_total` 指标
   - [ ] 指标带有 `cache="{cache_name}"` 标签
   - [ ] 计数值随访问增加

---

## 🐛 常见问题排查

### 问题1：编译失败

**症状**：`mvnw compile` 报错

**解决**：
```bash
# 检查Java版本（需要Java 11）
java -version

# 如果版本不对，设置JAVA_HOME
export JAVA_HOME=/path/to/jdk-11

# 清理后重新编译
./mvnw clean compile -DskipTests
```

### 问题2：应用启动失败

**症状**：`spring-boot:run` 无法启动

**可能原因**：
1. 端口8080被占用
2. PostgreSQL未启动

**解决**：
```bash
# 检查端口占用
lsof -i :8080

# 检查Docker服务
docker-compose ps

# 重启Docker服务
docker-compose restart postgres redis
```

### 问题3：API返回404

**症状**：访问 `/api/metrics/cache` 返回404

**解决**：
```bash
# 检查应用是否完全启动
curl http://localhost:8080/actuator/health

# 检查日志
tail -f logs/spring.log | grep MetricsController
```

### 问题4：命中率始终为0

**症状**：多次访问后hitRate仍为0

**可能原因**：
1. Redis未启动
2. 缓存key配置错误

**解决**：
```bash
# 检查Redis连接
docker exec -it campus-redis redis-cli PING
# 应该返回：PONG

# 查看Redis中的key
docker exec -it campus-redis redis-cli KEYS "goods:*"

# 查看应用日志中是否有缓存相关ERROR
grep -i "cache\|redis" logs/spring.log
```

---

## 📸 截图清单（用于简历作品集）

测试完成后，请截图保存以下内容：

1. **缓存命中率API响应**
   ```bash
   curl -s http://localhost:8080/api/metrics/cache | jq '.' > cache_metrics_result.json
   ```

2. **Prometheus指标片段**
   ```bash
   curl -s http://localhost:8080/actuator/prometheus | grep cache > prometheus_cache_metrics.txt
   ```

3. **压测脚本结果**（可选，Day 11-12会正式压测）
   ```bash
   # 简单压测（100次请求）
   ab -n 100 -c 10 http://localhost:8080/api/goods
   ```

---

## 🎯 预期结果总结

测试完成后，你应该能证明：

| 指标 | 测试值 | 目标值 | 状态 |
|------|--------|--------|------|
| goods_detail 命中率 | ___% | >70% | ⬜ |
| goods_list 命中率 | ___% | >60% | ⬜ |
| hot_goods 命中率 | ___% | >80% | ⬜ |
| Prometheus导出 | 是/否 | 是 | ⬜ |
| API响应时间 | ___ms | <100ms | ⬜ |

这些数据将用于：
- ✅ 简历中填入真实性能数据
- ✅ 面试时展示监控能力
- ✅ 证明可观测性设计的有效性

---

## ⏭️ 下一步

Day 1-2测试通过后，继续Day 3-4：
```bash
# 提交测试结果（可选）
git add TEST_DAY1-2.md
git commit -m "docs: add Day 1-2 testing guide and results"

# 开始Day 3-4：集成Zipkin分布式追踪
# 详见计划文档
```

测试愉快！🚀
