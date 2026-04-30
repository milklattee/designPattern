package org.example.strategy.strategies;

import org.example.strategy.core.DiscountResult;
import org.example.strategy.core.DiscountStrategy;
import org.example.strategy.core.PricingContext;

/**
 * 满减策略 —— 条件折扣的典型实现
 *
 * 关键设计点：
 * - 覆盖 isApplicable() 实现「策略自选择」
 * - 只有满足门槛才会被应用，不满足时返回无折扣
 * - 这种「自包含判断逻辑」让策略可以被自动选择器无缝集成
 */
public class FixedAmountDiscount implements DiscountStrategy {

    private final double threshold;     // 满减门槛
    private final double discountAmount; // 减免金额

    public FixedAmountDiscount(double threshold, double discountAmount) {
        if (threshold <= 0) {
            throw new IllegalArgumentException("满减门槛必须大于 0");
        }
        if (discountAmount <= 0 || discountAmount >= threshold) {
            throw new IllegalArgumentException("减免金额必须在 (0, threshold) 之间");
        }
        this.threshold = threshold;
        this.discountAmount = discountAmount;
    }

    @Override
    public boolean isApplicable(PricingContext context) {
        return context.getTotalAmount() >= threshold;
    }

    @Override
    public DiscountResult calculate(PricingContext context) {
        double total = context.getTotalAmount();
        if (!isApplicable(context)) {
            return DiscountResult.noDiscount(total);
        }
        double finalPrice = total - discountAmount;
        return DiscountResult.of(total, finalPrice, describe(),
                String.format("满 %.0f 减 %.0f，实付 %.2f", threshold, discountAmount, finalPrice));
    }

    @Override
    public String describe() {
        return String.format("满��(满%.0f减%.0f)", threshold, discountAmount);
    }
}
