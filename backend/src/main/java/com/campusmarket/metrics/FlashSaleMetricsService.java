package com.campusmarket.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 秒杀指标收集服务
 * 用于统计秒杀尝试的成功率和失败原因，支持Prometheus导出
 */
@Service
public class FlashSaleMetricsService {

    private final MeterRegistry meterRegistry;

    // 成功计数器
    private final Counter successCounter;

    // 失败计数器（按原因分类）
    private final Counter failureInvalidParams;
    private final Counter failureNotFound;
    private final Counter failureNotStarted;
    private final Counter failureEnded;
    private final Counter failureDuplicate;
    private final Counter failureSoldOut;

    public FlashSaleMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;

        // 初始化成功计数器
        this.successCounter = Counter.builder("flash_sale.attempts")
                .tag("result", "success")
                .description("Flash sale successful attempts")
                .register(meterRegistry);

        // 初始化失败计数器（按失败原因分类）
        this.failureInvalidParams = Counter.builder("flash_sale.attempts")
                .tag("result", "failure")
                .tag("reason", "invalid_params")
                .description("Flash sale failed - invalid parameters")
                .register(meterRegistry);

        this.failureNotFound = Counter.builder("flash_sale.attempts")
                .tag("result", "failure")
                .tag("reason", "not_found")
                .description("Flash sale failed - item not found")
                .register(meterRegistry);

        this.failureNotStarted = Counter.builder("flash_sale.attempts")
                .tag("result", "failure")
                .tag("reason", "not_started")
                .description("Flash sale failed - not started yet")
                .register(meterRegistry);

        this.failureEnded = Counter.builder("flash_sale.attempts")
                .tag("result", "failure")
                .tag("reason", "ended")
                .description("Flash sale failed - already ended")
                .register(meterRegistry);

        this.failureDuplicate = Counter.builder("flash_sale.attempts")
                .tag("result", "failure")
                .tag("reason", "duplicate")
                .description("Flash sale failed - duplicate purchase")
                .register(meterRegistry);

        this.failureSoldOut = Counter.builder("flash_sale.attempts")
                .tag("result", "failure")
                .tag("reason", "sold_out")
                .description("Flash sale failed - sold out")
                .register(meterRegistry);
    }

    /**
     * 记录秒杀成功
     */
    public void recordSuccess() {
        successCounter.increment();
    }

    /**
     * 记录秒杀失败
     * @param reason 失败原因：invalid_params, not_found, not_started, ended, duplicate, sold_out
     */
    public void recordFailure(String reason) {
        switch (reason) {
            case "invalid_params":
                failureInvalidParams.increment();
                break;
            case "not_found":
                failureNotFound.increment();
                break;
            case "not_started":
                failureNotStarted.increment();
                break;
            case "ended":
                failureEnded.increment();
                break;
            case "duplicate":
                failureDuplicate.increment();
                break;
            case "sold_out":
                failureSoldOut.increment();
                break;
            default:
                // 未知原因，记录到日志但不抛出异常
                break;
        }
    }

    /**
     * 获取秒杀统计数据
     * @return 秒杀统计信息
     */
    public FlashSaleStats getStats() {
        long successCount = (long) successCounter.count();

        long invalidParams = (long) failureInvalidParams.count();
        long notFound = (long) failureNotFound.count();
        long notStarted = (long) failureNotStarted.count();
        long ended = (long) failureEnded.count();
        long duplicate = (long) failureDuplicate.count();
        long soldOut = (long) failureSoldOut.count();

        long failureCount = invalidParams + notFound + notStarted + ended + duplicate + soldOut;
        long totalAttempts = successCount + failureCount;

        FlashSaleStats stats = new FlashSaleStats();
        stats.setTotalAttempts(totalAttempts);
        stats.setSuccessCount(successCount);
        stats.setFailureCount(failureCount);

        // 计算成功率
        if (totalAttempts > 0) {
            stats.setSuccessRatePercent(successCount * 100.0 / totalAttempts);
        } else {
            stats.setSuccessRatePercent(0.0);
        }

        // 设置失败原因分布
        Map<String, Long> failureBreakdown = new HashMap<>();
        failureBreakdown.put("invalid_params", invalidParams);
        failureBreakdown.put("not_found", notFound);
        failureBreakdown.put("not_started", notStarted);
        failureBreakdown.put("ended", ended);
        failureBreakdown.put("duplicate", duplicate);
        failureBreakdown.put("sold_out", soldOut);
        stats.setFailureBreakdown(failureBreakdown);

        return stats;
    }

    /**
     * 秒杀统计数据DTO
     */
    public static class FlashSaleStats {
        private long totalAttempts;
        private long successCount;
        private long failureCount;
        private double successRatePercent;
        private Map<String, Long> failureBreakdown;

        public long getTotalAttempts() {
            return totalAttempts;
        }

        public void setTotalAttempts(long totalAttempts) {
            this.totalAttempts = totalAttempts;
        }

        public long getSuccessCount() {
            return successCount;
        }

        public void setSuccessCount(long successCount) {
            this.successCount = successCount;
        }

        public long getFailureCount() {
            return failureCount;
        }

        public void setFailureCount(long failureCount) {
            this.failureCount = failureCount;
        }

        public double getSuccessRatePercent() {
            return successRatePercent;
        }

        public void setSuccessRatePercent(double successRatePercent) {
            this.successRatePercent = successRatePercent;
        }

        public Map<String, Long> getFailureBreakdown() {
            return failureBreakdown;
        }

        public void setFailureBreakdown(Map<String, Long> failureBreakdown) {
            this.failureBreakdown = failureBreakdown;
        }
    }
}
