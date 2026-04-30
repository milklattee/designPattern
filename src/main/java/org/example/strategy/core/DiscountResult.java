package org.example.strategy.core;

/**
 * 折扣计算结果 —— 策略输出的值对象
 *
 * 为什么不直接返回 double？
 * 1. 业务需要知道"折了多少"和"最终价是多少"—— 两个视角
 * 2. 审计需要知道"哪个策略算的"
 * 3. 多策略组合时需要追踪每个策略的贡献
 */
public final class DiscountResult {

    private final double finalPrice;      // 折后最终价
    private final double discountAmount;  // 折扣金额
    private final String strategyName;    // 使用的策略名称
    private final String description;     // 人类可读的描述

    private DiscountResult(double finalPrice, double discountAmount,
                           String strategyName, String description) {
        this.finalPrice = finalPrice;
        this.discountAmount = discountAmount;
        this.strategyName = strategyName;
        this.description = description;
    }

    /**
     * 创建有折扣的结果
     */
    public static DiscountResult of(double originalTotal, double finalPrice,
                                    String strategyName, String description) {
        return new DiscountResult(
                Math.max(0, finalPrice),
                originalTotal - Math.max(0, finalPrice),
                strategyName,
                description
        );
    }

    /**
     * 无折扣（原价）
     */
    public static DiscountResult noDiscount(double originalTotal) {
        return new DiscountResult(originalTotal, 0, "无折扣", "不满足任何折扣条件");
    }

    public double getFinalPrice() {
        return finalPrice;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public String getStrategyName() {
        return strategyName;
    }

    public String getDescription() {
        return description;
    }

    public double getDiscountRate() {
        if (finalPrice + discountAmount == 0) return 0;
        return discountAmount / (finalPrice + discountAmount);
    }

    @Override
    public String toString() {
        return String.format("[%s] 原价:%.2f → 折后:%.2f (省%.2f, 折扣率%.1f%%) | %s",
                strategyName, finalPrice + discountAmount, finalPrice,
                discountAmount, getDiscountRate() * 100, description);
    }
}
