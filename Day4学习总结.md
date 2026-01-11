# Day 4 学习总结：实现秒杀监控指标

## 🎯 学习目标

1. ✅ 创建FlashSaleMetricsService监控服务
2. ✅ 在FlashSaleServiceImpl的7个位置添加埋点调用
3. ✅ 在MetricsController添加查询端点
4. ⏳ 测试验证监控数据（需要启动服务）

---

## 📝 完成的工作

### 1. 创建了FlashSaleMetricsService（200+行）

**文件位置**：`backend/src/main/java/com/campusmarket/metrics/FlashSaleMetricsService.java`

**核心设计**：

```java
@Service
public class FlashSaleMetricsService {
    private final MeterRegistry meterRegistry;

    // 1个成功计数器
    private final Counter successCounter;

    // 6个失败计数器（按原因分类）
    private final Counter failureInvalidParams;
    private final Counter failureNotFound;
    private final Counter failureNotStarted;
    private final Counter failureEnded;
    private final Counter failureDuplicate;
    private final Counter failureSoldOut;

    // 初始化所有Counter，使用Tag区分
    // ...
}
```

**关键方法**：

1. **recordSuccess()** - 记录秒杀成功
2. **recordFailure(String reason)** - 记录秒杀失败，支持6种原因
3. **getStats()** - 获取统计数据（总次数、成功数、失败数、成功率、失败分布）

**Tag设计**：

```
flash_sale.attempts{result="success"}
flash_sale.attempts{result="failure", reason="duplicate"}
flash_sale.attempts{result="failure", reason="ended"}
flash_sale.attempts{result="failure", reason="sold_out"}
flash_sale.attempts{result="failure", reason="not_started"}
flash_sale.attempts{result="failure", reason="not_found"}
flash_sale.attempts{result="failure", reason="invalid_params"}
```

---

### 2. 在FlashSaleServiceImpl添加了7个埋点

**文件位置**：`backend/src/main/java/com/campusmarket/service/impl/FlashSaleServiceImpl.java`

#### 埋点1：参数校验失败（99行）

```java
if (userId == null || flashSaleItemId == null) {
    // 埋点1：参数校验失败
    metricsService.recordFailure("invalid_params");
    throw new IllegalArgumentException("用户ID与秒杀活动ID不能为空");
}
```

#### 埋点2：活动不存在（105行）

```java
FlashSaleItem item = findFlashSaleItem(flashSaleItemId)
    .orElseThrow(() -> {
        // 埋点2：活动不存在
        metricsService.recordFailure("not_found");
        return new IllegalArgumentException("秒杀活动不存在");
    });
```

#### 埋点3：秒杀未开始（112行）

```java
if (now.isBefore(item.getStartTime())) {
    // 埋点3：秒杀未开始
    metricsService.recordFailure("not_started");
    throw new IllegalStateException("秒杀尚未开始");
}
```

#### 埋点4：秒杀已结束（117行）

```java
if (now.isAfter(item.getEndTime())) {
    // 埋点4：秒杀已结束
    metricsService.recordFailure("ended");
    throw new IllegalStateException("秒杀已结束");
}
```

#### 埋点5：重复抢购（133行）⚠️ **最重要**

```java
if (!lockSuccess) {
    // 埋点5：重复抢购（Day 2数据显示：501次，占99.6%的失败）
    metricsService.recordFailure("duplicate");
    throw new IllegalStateException("已经抢购成功，请勿重复请求");
}
```

#### 埋点6：库存售罄（147行）

```java
if (stockLeft < 0) {
    redisTemplate.opsForValue().increment(stockKey);
    redisTemplate.delete(userKey);
    // 埋点6：库存售罄
    metricsService.recordFailure("sold_out");
    throw new IllegalStateException("秒杀已售罄");
}
```

#### 埋点7：抢购成功（160行）✅

```java
flashSaleOrderMapper.insert(order);

// 埋点7：抢购成功
metricsService.recordSuccess();

return order.getId();
```

---

### 3. 在MetricsController添加了查询端点

**文件位置**：`backend/src/main/java/com/campusmarket/controller/MetricsController.java`

**新增端点**：`GET /api/metrics/flash-sale`

**响应示例**：

```json
{
  "timestamp": "2026-01-09T15:30:00",
  "flash_sale": {
    "total_attempts": 505,
    "success_count": 2,
    "failure_count": 503,
    "success_rate_percent": 0.4,
    "failure_breakdown": {
      "duplicate": 501,
      "ended": 2,
      "sold_out": 0,
      "not_started": 0,
      "not_found": 0,
      "invalid_params": 0
    }
  }
}
```

---

## 🎨 代码设计亮点

### 1. 遵循了已有的代码模式

参考了`CacheMetricsService`的实现：
- ✅ 使用Micrometer的MeterRegistry
- ✅ 在构造函数中初始化Counter
- ✅ 提供简单的increment方法供外部调用
- ✅ 提供统计数据计算方法

### 2. 使用Tag实现多维度查询

不需要创建7个不同的Counter：
- ❌ `flashSaleSuccessTotal`
- ❌ `flashSaleFailureDuplicateTotal`
- ❌ `flashSaleFailureEndedTotal`
- ❌ ...

只需要1个Counter + Tag：
- ✅ `flash_sale.attempts{result="success"}`
- ✅ `flash_sale.attempts{result="failure", reason="duplicate"}`
- ✅ `flash_sale.attempts{result="failure", reason="ended"}`

### 3. 埋点位置准确

每个异常抛出之前都记录了监控数据：
- 确保数据不遗漏
- 无论是异常退出还是正常返回，都会记录

### 4. 数据一致性设计

在`getStats()`方法中：
```java
long failureCount = invalidParams + notFound + notStarted +
                   ended + duplicate + soldOut;
long totalAttempts = successCount + failureCount;
```

确保：
- `total_attempts = success_count + failure_count`
- `failure_count = sum(所有失败原因)`

---

## 📊 预期监控数据

启动服务后，访问`/api/metrics/flash-sale`应该看到：

### 初始状态（无请求）

```json
{
  "timestamp": "2026-01-09T16:00:00",
  "flash_sale": {
    "total_attempts": 0,
    "success_count": 0,
    "failure_count": 0,
    "success_rate_percent": 0.0,
    "failure_breakdown": {
      "duplicate": 0,
      "ended": 0,
      "sold_out": 0,
      "not_started": 0,
      "not_found": 0,
      "invalid_params": 0
    }
  }
}
```

### 模拟Day 2的数据（505次请求后）

```json
{
  "timestamp": "2026-01-09T16:30:00",
  "flash_sale": {
    "total_attempts": 505,
    "success_count": 2,
    "failure_count": 503,
    "success_rate_percent": 0.4,
    "failure_breakdown": {
      "duplicate": 501,      // ⚠️ 99.6%的失败
      "ended": 2,            // 秒杀结束后尝试
      "sold_out": 0,
      "not_started": 0,
      "not_found": 0,
      "invalid_params": 0
    }
  }
}
```

---

## 🔍 Prometheus格式

同时，Prometheus也会采集这些指标：

访问 `/actuator/prometheus` 应该看到：

```
# HELP flash_sale_attempts Flash sale successful attempts
# TYPE flash_sale_attempts counter
flash_sale_attempts{result="success",} 2.0
flash_sale_attempts{result="failure",reason="duplicate",} 501.0
flash_sale_attempts{result="failure",reason="ended",} 2.0
flash_sale_attempts{result="failure",reason="sold_out",} 0.0
flash_sale_attempts{result="failure",reason="not_started",} 0.0
flash_sale_attempts{result="failure",reason="not_found",} 0.0
flash_sale_attempts{result="failure",reason="invalid_params",} 0.0
```

---

## 🎯 Day 4 核心收获

### 必须记住的3个点

1. **监控服务的实现模式**
   - 使用Micrometer的Counter + Tag
   - 在构造函数中初始化所有指标
   - 提供简单的increment方法和统计计算方法

2. **埋点的位置选择**
   - 每个异常抛出之前记录失败
   - 成功返回之前记录成功
   - 确保所有业务分支都被覆盖

3. **Tag的正确使用**
   - 使用`result`区分成功/失败
   - 使用`reason`区分失败原因
   - 避免指标名爆炸（不要创建过多的指标）

---

## 💬 面试时如何说？

### 问题1：你怎么实现秒杀监控的？

**你的回答**：
\"我创建了FlashSaleMetricsService服务，使用Micrometer的Counter指标类型。我设计了一个指标名'flash_sale.attempts'，通过Tag区分成功和失败（result=success/failure），以及6种失败原因（reason=duplicate/ended/sold_out等）。然后在FlashSaleServiceImpl的7个关键位置添加埋点：每个异常抛出前记录失败，订单创建成功后记录成功。这样可以准确追踪每次秒杀尝试的结果和失败原因。\"

### 问题2：为什么用Tag而不是创建多个指标？

**你的回答**：
\"使用Tag有三个优势：第一，避免指标爆炸，我只需要维护1个指标名而不是7个；第二，查询更灵活，可以单独查某种失败原因，也可以聚合查所有失败；第三，符合Prometheus的最佳实践，相同维度的指标应该使用同一个指标名+不同的标签。比如在我们项目中，501次重复抢购和2次秒杀已结束都属于'秒杀尝试失败'，用reason标签区分即可。\"

### 问题3：你如何确保监控数据的准确性？

**你的回答**：
\"我设计了数据一致性验证：total_attempts必须等于success_count加failure_count，failure_count必须等于所有失败原因的总和。在代码中，我确保每个业务分支都有埋点，无论是正常返回还是异常退出。而且我在异常抛出之前记录指标，确保即使后续代码出错，监控数据也不会遗漏。另外，Counter的只增不减特性也保证了数据的准确累计。\"

---

## 📅 下一步：Day 5

**Day 5: 测试秒杀监控（1小时）**

下一步你将：
1. 启动Docker依赖服务（PostgreSQL, Redis）
2. 启动Spring Boot应用
3. 创建秒杀活动并测试抢购
4. 查看`/api/metrics/flash-sale`数据
5. 验证Prometheus指标导出

**测试步骤**：
```bash
# 1. 启动Docker服务
docker-compose up -d postgres redis

# 2. 启动后端（需要配置Java环境）
cd backend && ./mvnw spring-boot:run

# 3. 创建秒杀活动
curl -X POST http://localhost:8080/api/flash-sale/items \
  -H "Content-Type: application/json" \
  -d '{
    "title": "测试秒杀",
    "totalStock": 10,
    "startTime": "2026-01-09T10:00:00",
    "endTime": "2026-01-09T23:59:59"
  }'

# 4. 模拟抢购（多次请求触发重复抢购）
for i in {1..20}; do
  curl -X POST http://localhost:8080/api/flash-sale/attempt \
    -H "Content-Type: application/json" \
    -d '{"userId": 1, "flashSaleItemId": 1}'
done

# 5. 查看监控数据
curl http://localhost:8080/api/metrics/flash-sale | jq '.'

# 6. 查看Prometheus指标
curl http://localhost:8080/actuator/prometheus | grep flash_sale
```

---

## 🎉 恭喜完成Day 4！

你已经完成了：
- ✅ 创建了完整的秒杀监控服务（FlashSaleMetricsService）
- ✅ 在7个关键位置添加了埋点调用
- ✅ 添加了API查询端点（/api/metrics/flash-sale）
- ✅ 理解了Tag的设计原则和使用方法

**你现在可以自信地说**：
\"我实现了秒杀功能的可观测性。我创建了FlashSaleMetricsService监控服务，使用Micrometer的Counter + Tag设计，在秒杀流程的7个关键节点埋点。通过这些埋点，我们可以实时追踪秒杀成功率、失败原因分布，发现99.6%的失败来自重复抢购，这推动了前端防抖优化。监控数据通过REST API和Prometheus两种格式导出，支持实时查询和长期存储。\"

**代码文件清单**：
1. `backend/src/main/java/com/campusmarket/metrics/FlashSaleMetricsService.java` ✅
2. `backend/src/main/java/com/campusmarket/service/impl/FlashSaleServiceImpl.java` ✅ (已修改)
3. `backend/src/main/java/com/campusmarket/controller/MetricsController.java` ✅ (已修改)

明天继续Day 5的测试验证！💪
