package org.example.strategy.strategies;

import org.example.strategy.core.DiscountResult;
import org.example.strategy.core.DiscountStrategy;
import org.example.strategy.core.PricingContext;

/**
 * 百分比折扣策略 —— 最基础的策略实现
 *
 * 无状态设计示范：
 * - discountRate 是"配置"，构造时注入后不再变化
 * - 同一个 PercentageDiscount(0.8) 实例可以被任意多个线程安全使用
 * - 这是策略模式区别于状态模式的关键特征之一
 */
public class PercentageDiscount implements DiscountStrategy {

    private final double discountRate; // 折扣率，如 0.8 表示打八折
    private final String label;

    public PercentageDiscount(double discountRate) {
        this(discountRate, String.format("%.0f折", discountRate * 10));
    }

    public PercentageDiscount(double discountRate, String label) {
        if (discountRate <= 0 || discountRate > 1) {
            throw new IllegalArgumentException("折扣率必须在 (0, 1] 之间，当前: " + discountRate);
        }
        this.discountRate = discountRate;
        this.label = label;
    }

    @Override
    public DiscountResult calculate(PricingContext context) {
        double total = context.getTotalAmount();
        double finalPrice = total * discountRate;
        return DiscountResult.of(total, finalPrice, describe(),
                String.format("原价 %.2f × %.0f%% = %.2f", total, discountRate * 100, finalPrice));
    }

    @Override
    public String describe() {
        return "百分比折扣(" + label + ")";
    }
}
