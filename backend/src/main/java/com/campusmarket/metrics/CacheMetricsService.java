package com.campusmarket.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 缓存指标收集服务
 * 用于统计各类缓存的命中率，支持Prometheus导出
 */
@Service
public class CacheMetricsService {

    private final MeterRegistry meterRegistry;

    // 商品详情缓存指标
    private final Counter goodsDetailHits;
    private final Counter goodsDetailMisses;

    // 商品列表缓存指标
    private final Counter goodsListHits;
    private final Counter goodsListMisses;

    // 热门商品缓存指标
    private final Counter hotGoodsHits;
    private final Counter hotGoodsMisses;

    // 聊天未读数缓存指标
    private final Counter chatUnreadHits;
    private final Counter chatUnreadMisses;

    public CacheMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;

        // 初始化商品详情缓存计数器
        this.goodsDetailHits = Counter.builder("cache.hits")
                .tag("cache", "goods_detail")
                .description("Goods detail cache hits")
                .register(meterRegistry);

        this.goodsDetailMisses = Counter.builder("cache.misses")
                .tag("cache", "goods_detail")
                .description("Goods detail cache misses")
                .register(meterRegistry);

        // 初始化商品列表缓存计数器
        this.goodsListHits = Counter.builder("cache.hits")
                .tag("cache", "goods_list")
                .description("Goods list cache hits")
                .register(meterRegistry);

        this.goodsListMisses = Counter.builder("cache.misses")
                .tag("cache", "goods_list")
                .description("Goods list cache misses")
                .register(meterRegistry);

        // 初始化热门商品缓存计数器
        this.hotGoodsHits = Counter.builder("cache.hits")
                .tag("cache", "hot_goods")
                .description("Hot goods cache hits")
                .register(meterRegistry);

        this.hotGoodsMisses = Counter.builder("cache.misses")
                .tag("cache", "hot_goods")
                .description("Hot goods cache misses")
                .register(meterRegistry);

        // 初始化聊天未读数缓存计数器
        this.chatUnreadHits = Counter.builder("cache.hits")
                .tag("cache", "chat_unread")
                .description("Chat unread count cache hits")
                .register(meterRegistry);

        this.chatUnreadMisses = Counter.builder("cache.misses")
                .tag("cache", "chat_unread")
                .description("Chat unread count cache misses")
                .register(meterRegistry);
    }

    // ==================== 商品详情缓存 ====================
    public void recordGoodsDetailHit() {
        goodsDetailHits.increment();
    }

    public void recordGoodsDetailMiss() {
        goodsDetailMisses.increment();
    }

    // ==================== 商品列表缓存 ====================
    public void recordGoodsListHit() {
        goodsListHits.increment();
    }

    public void recordGoodsListMiss() {
        goodsListMisses.increment();
    }

    // ==================== 热门商品缓存 ====================
    public void recordHotGoodsHit() {
        hotGoodsHits.increment();
    }

    public void recordHotGoodsMiss() {
        hotGoodsMisses.increment();
    }

    // ==================== 聊天未读数缓存 ====================
    public void recordChatUnreadHit() {
        chatUnreadHits.increment();
    }

    public void recordChatUnreadMiss() {
        chatUnreadMisses.increment();
    }

    /**
     * 获取所有缓存的命中率统计
     * @return 缓存名称 -> 命中率（百分比）
     */
    public Map<String, CacheStats> getCacheHitRates() {
        Map<String, CacheStats> stats = new HashMap<>();

        stats.put("goods_detail", calculateStats(goodsDetailHits, goodsDetailMisses));
        stats.put("goods_list", calculateStats(goodsListHits, goodsListMisses));
        stats.put("hot_goods", calculateStats(hotGoodsHits, hotGoodsMisses));
        stats.put("chat_unread", calculateStats(chatUnreadHits, chatUnreadMisses));

        return stats;
    }

    private CacheStats calculateStats(Counter hits, Counter misses) {
        double hitCount = hits.count();
        double missCount = misses.count();
        double total = hitCount + missCount;

        CacheStats stats = new CacheStats();
        stats.setHits((long) hitCount);
        stats.setMisses((long) missCount);
        stats.setTotal((long) total);

        if (total > 0) {
            stats.setHitRate(hitCount / total * 100);
        } else {
            stats.setHitRate(0.0);
        }

        return stats;
    }

    /**
     * 缓存统计数据DTO
     */
    public static class CacheStats {
        private long hits;
        private long misses;
        private long total;
        private double hitRate;  // 百分比，0-100

        public long getHits() {
            return hits;
        }

        public void setHits(long hits) {
            this.hits = hits;
        }

        public long getMisses() {
            return misses;
        }

        public void setMisses(long misses) {
            this.misses = misses;
        }

        public long getTotal() {
            return total;
        }

        public void setTotal(long total) {
            this.total = total;
        }

        public double getHitRate() {
            return hitRate;
        }

        public void setHitRate(double hitRate) {
            this.hitRate = hitRate;
        }
    }
}
