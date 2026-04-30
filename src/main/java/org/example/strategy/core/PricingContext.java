package org.example.strategy.core;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 定价上下文 —— 策略计算所需的全部输入信息
 *
 * 设计决策：
 * 1. 不可变对象 —— 一旦创建不能修改，保证策略计算的确定性
 * 2. Builder 模式构建 —— 字段多且大部分可选，Builder 比构造器可读性强
 * 3. 为什么不直接传 Order 对象？—— 解耦。策略不应该依赖具体业务模型，
 *    PricingContext 是策略与业务之间的"反腐败层"
 */
public final class PricingContext {

    private final double originalPrice;      // 原价
    private final int quantity;              // 数量
    private final String userLevel;          // 用户等级: NORMAL, VIP, SVIP
    private final LocalDateTime orderTime;   // 下单时间
    private final String categoryCode;       // 商品类目
    private final Map<String, Object> extras; // 扩展属性（开放设计）

    private PricingContext(Builder builder) {
        this.originalPrice = builder.originalPrice;
        this.quantity = builder.quantity;
        this.userLevel = builder.userLevel;
        this.orderTime = builder.orderTime;
        this.categoryCode = builder.categoryCode;
        this.extras = Collections.unmodifiableMap(new HashMap<>(builder.extras));
    }

    public double getOriginalPrice() {
        return originalPrice;
    }

    public double getTotalAmount() {
        return originalPrice * quantity;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getUserLevel() {
        return userLevel;
    }

    public LocalDateTime getOrderTime() {
        return orderTime;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    @SuppressWarnings("unchecked")
    public <T> T getExtra(String key, Class<T> type) {
        return (T) extras.get(key);
    }

    @Override
    public String toString() {
        return String.format("PricingContext{price=%.2f, qty=%d, total=%.2f, user=%s, category=%s}",
                originalPrice, quantity, getTotalAmount(), userLevel, categoryCode);
    }

    public static Builder builder(double originalPrice) {
        return new Builder(originalPrice);
    }

    public static class Builder {
        private final double originalPrice;
        private int quantity = 1;
        private String userLevel = "NORMAL";
        private LocalDateTime orderTime = LocalDateTime.now();
        private String categoryCode = "DEFAULT";
        private Map<String, Object> extras = new HashMap<>();

        private Builder(double originalPrice) {
            this.originalPrice = originalPrice;
        }

        public Builder quantity(int quantity) {
            this.quantity = quantity;
            return this;
        }

        public Builder userLevel(String userLevel) {
            this.userLevel = userLevel;
            return this;
        }

        public Builder orderTime(LocalDateTime orderTime) {
            this.orderTime = orderTime;
            return this;
        }

        public Builder categoryCode(String categoryCode) {
            this.categoryCode = categoryCode;
            return this;
        }

        public Builder extra(String key, Object value) {
            this.extras.put(key, value);
            return this;
        }

        public PricingContext build() {
            if (originalPrice < 0) {
                throw new IllegalArgumentException("原价不能为负数");
            }
            if (quantity <= 0) {
                throw new IllegalArgumentException("数量必须大于 0");
            }
            return new PricingContext(this);
        }
    }
}
