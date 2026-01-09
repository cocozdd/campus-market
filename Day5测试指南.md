# Day 5 测试指南：验证秒杀监控数据

## 🎯 测试目标

1. 启动完整的服务环境
2. 触发秒杀流程的各种场景
3. 查看并验证监控数据
4. 确认7个埋点都能正常工作
5. 验证数据一致性

---

## 📋 测试前准备

### 1. 检查Docker服务

```bash
# 检查Docker是否运行
docker ps

# 启动必要的基础服务（PostgreSQL, Redis, Kafka, MinIO）
docker-compose up -d postgres redis kafka minio

# 等待服务启动（约30秒）
sleep 30

# 验证服务状态
docker-compose ps
```

预期看到4个容器运行中：
- ✅ campus-postgres (端口15432)
- ✅ campus-redis (端口6379)
- ✅ campus-kafka (端口29092)
- ✅ campus-minio (端口9000, 9090)

### 2. 检查Java环境

```bash
# 检查Java版本（需要Java 11+）
java -version

# 如果没有Java，macOS可以安装：
# brew install openjdk@11
# export JAVA_HOME=/opt/homebrew/opt/openjdk@11
```

### 3. 验证代码完整性

```bash
# 检查我们创建的文件
ls -la backend/src/main/java/com/campusmarket/metrics/FlashSaleMetricsService.java

# 检查修改的文件
grep -n "metricsService.recordSuccess" backend/src/main/java/com/campusmarket/service/impl/FlashSaleServiceImpl.java
```

---

## 🚀 启动服务

### 步骤1：编译后端代码

```bash
cd backend

# 清理并编译（跳过测试）
./mvnw clean compile -DskipTests

# 如果编译成功，应该看到：
# [INFO] BUILD SUCCESS
```

### 步骤2：启动Spring Boot应用

```bash
# 启动后端服务
./mvnw spring-boot:run

# 或者使用已编译的JAR（如果前面执行了package）
# java -jar target/campus-market-0.0.1-SNAPSHOT.jar
```

等待启动完成，看到日志：
```
Tomcat started on port(s): 8080 (http)
Started CampusMarketApplication in X.XXX seconds
```

### 步骤3：验证服务健康

在**新的终端窗口**中：

```bash
# 检查健康状态
curl http://localhost:8080/api/metrics/health

# 预期返回：
# {
#   "status": "UP",
#   "components": {
#     "database": "UP",
#     "redis": "UP",
#     "kafka": "UP"
#   }
# }
```

### 步骤4：验证初始监控数据

```bash
# 查看初始的秒杀监控数据（应该全为0）
curl http://localhost:8080/api/metrics/flash-sale | jq '.'

# 预期返回：
# {
#   "timestamp": "2026-01-09T...",
#   "flash_sale": {
#     "totalAttempts": 0,
#     "successCount": 0,
#     "failureCount": 0,
#     "successRatePercent": 0.0,
#     "failureBreakdown": {
#       "duplicate": 0,
#       "ended": 0,
#       "sold_out": 0,
#       "not_started": 0,
#       "not_found": 0,
#       "invalid_params": 0
#     }
#   }
# }
```

---

## 🧪 测试场景

### 场景1：测试"活动不存在"埋点（埋点2）

```bash
# 尝试抢购一个不存在的秒杀活动（ID=999）
curl -X POST http://localhost:8080/api/flash-sale/999/purchase \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -d '{"userId": 1}'

# 查看监控数据
curl http://localhost:8080/api/metrics/flash-sale | jq '.flash_sale.failureBreakdown.not_found'

# 预期：not_found 从 0 增加到 1
```

### 场景2：创建秒杀活动

首先，我们需要创建一个秒杀活动用于测试：

```bash
# 注意：需要先登录获取JWT token
# 这里假设你已经有了token，或者使用管理员账号登录

# 登录获取token（使用默认admin账号）
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "admin123"}' | jq -r '.token')

echo "Token: $TOKEN"

# 创建秒杀活动
curl -X POST http://localhost:8080/api/flash-sale/items \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "title": "Day5测试秒杀",
    "description": "用于验证监控埋点的测试活动",
    "originalPrice": 100.00,
    "flashPrice": 50.00,
    "totalStock": 10,
    "startTime": "2026-01-09T10:00:00",
    "endTime": "2026-01-09T23:59:59"
  }'

# 记录返回的活动ID（假设是1）
FLASH_SALE_ID=1
```

### 场景3：测试"秒杀未开始"埋点（埋点3）

```bash
# 如果当前时间早于startTime，测试"未开始"场景
# 或者创建一个未来才开始的活动

curl -X POST http://localhost:8080/api/flash-sale/items \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "title": "未来秒杀",
    "originalPrice": 100.00,
    "flashPrice": 50.00,
    "totalStock": 5,
    "startTime": "2026-12-31T23:59:00",
    "endTime": "2026-12-31T23:59:59"
  }'

FUTURE_FLASH_ID=2  # 假设返回的ID是2

# 尝试抢购
curl -X POST http://localhost:8080/api/flash-sale/$FUTURE_FLASH_ID/purchase \
  -H "Authorization: Bearer $TOKEN"

# 查看监控数据
curl http://localhost:8080/api/metrics/flash-sale | jq '.flash_sale.failureBreakdown.not_started'

# 预期：not_started 增加
```

### 场景4：测试"抢购成功"埋点（埋点7）

```bash
# 正常抢购（假设活动1正在进行中）
curl -X POST http://localhost:8080/api/flash-sale/1/purchase \
  -H "Authorization: Bearer $TOKEN"

# 查看监控数据
curl http://localhost:8080/api/metrics/flash-sale | jq '.flash_sale'

# 预期输出：
# {
#   "totalAttempts": 2,  # 增加了
#   "successCount": 1,   # 成功1次
#   "failureCount": 1,   # not_found那次失败
#   "successRatePercent": 50.0,
#   ...
# }
```

### 场景5：测试"重复抢购"埋点（埋点5）⚠️ **最重要**

这是Day 2数据中占99.6%的失败原因！

```bash
# 同一个用户重复抢购（应该被Redis锁拦截）
for i in {1..10}; do
  echo "第 $i 次尝试..."
  curl -s -X POST http://localhost:8080/api/flash-sale/1/purchase \
    -H "Authorization: Bearer $TOKEN"
  echo ""
done

# 查看监控数据
curl http://localhost:8080/api/metrics/flash-sale | jq '.flash_sale.failureBreakdown.duplicate'

# 预期：duplicate 大幅增加（从第2次开始都是重复）
# 如果第1次成功，后面9次都应该是duplicate失败
```

### 场景6：测试"库存售罄"埋点（埋点6）

```bash
# 创建一个只有1件库存的秒杀活动
curl -X POST http://localhost:8080/api/flash-sale/items \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "title": "1件库存测试",
    "originalPrice": 100.00,
    "flashPrice": 50.00,
    "totalStock": 1,
    "startTime": "2026-01-09T10:00:00",
    "endTime": "2026-01-09T23:59:59"
  }'

SINGLE_STOCK_ID=3  # 假设返回的ID是3

# 让两个不同用户同时抢购
# 第一个用户（应该成功）
curl -X POST http://localhost:8080/api/flash-sale/$SINGLE_STOCK_ID/purchase \
  -H "Authorization: Bearer $TOKEN"

# 第二个用户（应该失败：sold_out）
# 需要另一个用户的token，这里简化演示
curl -X POST http://localhost:8080/api/flash-sale/$SINGLE_STOCK_ID/purchase \
  -H "Authorization: Bearer $TOKEN2"

# 查看监控数据
curl http://localhost:8080/api/metrics/flash-sale | jq '.flash_sale.failureBreakdown.sold_out'

# 预期：sold_out 增加
```

### 场景7：测试"秒杀已结束"埋点（埋点4）

```bash
# 创建一个已经结束的秒杀活动
curl -X POST http://localhost:8080/api/flash-sale/items \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "title": "已结束秒杀",
    "originalPrice": 100.00,
    "flashPrice": 50.00,
    "totalStock": 10,
    "startTime": "2026-01-01T00:00:00",
    "endTime": "2026-01-01T00:00:01"
  }'

ENDED_FLASH_ID=4  # 假设返回的ID是4

# 尝试抢购
curl -X POST http://localhost:8080/api/flash-sale/$ENDED_FLASH_ID/purchase \
  -H "Authorization: Bearer $TOKEN"

# 查看监控数据
curl http://localhost:8080/api/metrics/flash-sale | jq '.flash_sale.failureBreakdown.ended'

# 预期：ended 增加
```

---

## 📊 综合压测：模拟Day 2的数据

执行以下脚本，模拟505次秒杀尝试：

```bash
#!/bin/bash

# 保存为 test_flash_sale.sh
# chmod +x test_flash_sale.sh

TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "admin123"}' | jq -r '.token')

FLASH_SALE_ID=1  # 使用你创建的秒杀活动ID

echo "开始压测：模拟505次抢购尝试..."

# 第1次：成功
curl -s -X POST http://localhost:8080/api/flash-sale/$FLASH_SALE_ID/purchase \
  -H "Authorization: Bearer $TOKEN" > /dev/null
echo "成功 1/2"

# 第2-502次：重复抢购（应该全部失败：duplicate）
for i in {2..502}; do
  curl -s -X POST http://localhost:8080/api/flash-sale/$FLASH_SALE_ID/purchase \
    -H "Authorization: Bearer $TOKEN" > /dev/null
  if [ $((i % 50)) -eq 0 ]; then
    echo "已完成 $i 次请求..."
  fi
done

# 模拟活动结束后的尝试（假设活动已结束）
# 创建一个已结束的活动并尝试2次
echo "创建已结束的活动..."
ENDED_ID=$(curl -s -X POST http://localhost:8080/api/flash-sale/items \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "title": "已结束",
    "originalPrice": 100.00,
    "flashPrice": 50.00,
    "totalStock": 10,
    "startTime": "2020-01-01T00:00:00",
    "endTime": "2020-01-01T00:00:01"
  }' | jq -r '.id')

for i in {1..2}; do
  curl -s -X POST http://localhost:8080/api/flash-sale/$ENDED_ID/purchase \
    -H "Authorization: Bearer $TOKEN" > /dev/null
done

# 尝试另一个用户抢购（假设也成功）
echo "第二个用户抢购..."
# 这里需要另一个用户token，简化处理

echo "压测完成！"
echo "查看监控数据..."
curl -s http://localhost:8080/api/metrics/flash-sale | jq '.'
```

---

## ✅ 验证数据一致性

### 1. 验证JSON格式数据

```bash
curl http://localhost:8080/api/metrics/flash-sale | jq '.flash_sale'
```

**检查项**：
- [ ] total_attempts = success_count + failure_count
- [ ] failure_count = sum(所有failureBreakdown的值)
- [ ] success_rate_percent = (success_count / total_attempts) * 100

### 2. 验证Prometheus格式数据

```bash
# 查看Prometheus指标
curl http://localhost:8080/actuator/prometheus | grep flash_sale

# 应该看到类似：
# flash_sale_attempts_total{result="success",} 2.0
# flash_sale_attempts_total{result="failure",reason="duplicate",} 501.0
# flash_sale_attempts_total{result="failure",reason="ended",} 2.0
# flash_sale_attempts_total{result="failure",reason="sold_out",} 0.0
# ...
```

### 3. 数据一致性公式验证

```bash
# 提取数据并计算
METRICS=$(curl -s http://localhost:8080/api/metrics/flash-sale)

TOTAL=$(echo $METRICS | jq '.flash_sale.totalAttempts')
SUCCESS=$(echo $METRICS | jq '.flash_sale.successCount')
FAILURE=$(echo $METRICS | jq '.flash_sale.failureCount')

echo "总尝试: $TOTAL"
echo "成功: $SUCCESS"
echo "失败: $FAILURE"
echo "验证: $SUCCESS + $FAILURE = $TOTAL"

if [ $((SUCCESS + FAILURE)) -eq $TOTAL ]; then
  echo "✅ 数据一致性验证通过！"
else
  echo "❌ 数据不一致！"
fi
```

---

## 📸 结果截图清单

测试完成后，保存以下截图用于简历作品集：

1. **JSON格式监控数据**
   ```bash
   curl -s http://localhost:8080/api/metrics/flash-sale | jq '.' > day5_flash_sale_metrics.json
   ```

2. **Prometheus格式指标**
   ```bash
   curl -s http://localhost:8080/actuator/prometheus | grep flash_sale > day5_prometheus_metrics.txt
   ```

3. **数据一致性验证结果**
   ```bash
   # 截图显示：total = success + failure
   ```

---

## 🎯 预期测试结果

| 指标 | 目标值 | 实际值 | 状态 |
|------|--------|--------|------|
| 埋点1 (invalid_params) | 可触发 | ___ | ⬜ |
| 埋点2 (not_found) | ≥1 | ___ | ⬜ |
| 埋点3 (not_started) | ≥1 | ___ | ⬜ |
| 埋点4 (ended) | ≥2 | ___ | ⬜ |
| 埋点5 (duplicate) | ≥10 | ___ | ⬜ |
| 埋点6 (sold_out) | ≥1 | ___ | ⬜ |
| 埋点7 (success) | ≥2 | ___ | ⬜ |
| 数据一致性 | 通过 | ___ | ⬜ |
| Prometheus导出 | 正常 | ___ | ⬜ |

---

## 🐛 常见问题排查

### 问题1：端口8080已被占用

```bash
# 查找占用端口的进程
lsof -i :8080

# 杀死进程
kill -9 <PID>

# 或修改application.yml中的端口
server.port=8081
```

### 问题2：Redis连接失败

```bash
# 检查Redis是否运行
docker ps | grep redis

# 测试Redis连接
docker exec -it campus-redis redis-cli PING

# 应该返回：PONG
```

### 问题3：监控数据为空

**可能原因**：
- 埋点代码未生效（未重新编译）
- 请求未到达埋点位置（被前置拦截器拦截）

**解决**：
```bash
# 查看应用日志
tail -f backend/logs/spring.log

# 确认FlashSaleMetricsService是否被正确注入
grep "FlashSaleMetricsService" backend/logs/spring.log
```

### 问题4：JWT token过期

```bash
# 重新登录获取新token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "admin123"}' | jq -r '.token')
```

---

## 🎉 Day 5 完成标准

完成以下所有项目，Day 5即算完成：

- [ ] 成功启动所有Docker服务
- [ ] 成功编译并启动Spring Boot应用
- [ ] 验证了7个埋点都能正常工作
- [ ] 触发了所有失败场景（6种）和成功场景
- [ ] 验证了数据一致性（total = success + failure）
- [ ] 导出了JSON和Prometheus格式的监控数据
- [ ] 保存了截图用于简历作品集

---

## 📅 Day 6 预告

**Day 6: 监控数据可视化与分析**

下一步你将学习：
1. 使用Grafana可视化监控数据
2. 创建秒杀监控仪表板
3. 设置告警规则
4. 分析监控数据找出性能瓶颈

**准备工作**：
- 保留Day 5的测试数据
- 准备Grafana Docker镜像
- 学习PromQL查询语言基础

---

准备好开始测试了吗？首先检查Docker服务是否运行！🚀
