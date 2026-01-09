package com.campusmarket.controller;

import com.campusmarket.metrics.CacheMetricsService;
import com.campusmarket.metrics.FlashSaleMetricsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 监控指标API
 * 提供缓存命中率、系统状态等监控数据
 */
@RestController
@RequestMapping("/api/metrics")
public class MetricsController {

    private final CacheMetricsService cacheMetricsService;
    private final FlashSaleMetricsService flashSaleMetricsService;

    public MetricsController(CacheMetricsService cacheMetricsService,
                             FlashSaleMetricsService flashSaleMetricsService) {
        this.cacheMetricsService = cacheMetricsService;
        this.flashSaleMetricsService = flashSaleMetricsService;
    }

    /**
     * 获取缓存命中率统计
     * GET /api/metrics/cache
     *
     * 响应示例：
     * {
     *   "timestamp": "2026-01-06T15:30:00",
     *   "caches": {
     *     "goods_detail": {
     *       "hits": 1250,
     *       "misses": 180,
     *       "total": 1430,
     *       "hitRate": 87.41
     *     },
     *     "goods_list": {
     *       "hits": 850,
     *       "misses": 320,
     *       "total": 1170,
     *       "hitRate": 72.65
     *     }
     *   }
     * }
     */
    @GetMapping("/cache")
    public ResponseEntity<Map<String, Object>> getCacheMetrics() {
        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("caches", cacheMetricsService.getCacheHitRates());

        return ResponseEntity.ok(response);
    }

    /**
     * 获取系统健康状态（简单版）
     * GET /api/metrics/health
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> getHealthStatus() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("timestamp", LocalDateTime.now());

        // 可扩展：添加数据库连接、Redis连接、Kafka连接等健康检查
        Map<String, String> components = new HashMap<>();
        components.put("database", "UP");
        components.put("redis", "UP");
        components.put("kafka", "UP");
        response.put("components", components);

        return ResponseEntity.ok(response);
    }

    /**
     * 获取秒杀统计数据
     * GET /api/metrics/flash-sale
     *
     * 响应示例：
     * {
     *   "timestamp": "2026-01-09T15:30:00",
     *   "flash_sale": {
     *     "total_attempts": 505,
     *     "success_count": 2,
     *     "failure_count": 503,
     *     "success_rate_percent": 0.4,
     *     "failure_breakdown": {
     *       "duplicate": 501,
     *       "ended": 2,
     *       "sold_out": 0,
     *       "not_started": 0,
     *       "not_found": 0,
     *       "invalid_params": 0
     *     }
     *   }
     * }
     */
    @GetMapping("/flash-sale")
    public ResponseEntity<Map<String, Object>> getFlashSaleMetrics() {
        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("flash_sale", flashSaleMetricsService.getStats());

        return ResponseEntity.ok(response);
    }
}
