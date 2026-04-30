package org.example.strategy.strategies;

import org.example.strategy.core.DiscountResult;
import org.example.strategy.core.DiscountStrategy;
import org.example.strategy.core.PricingContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 阶梯价策略 —— 复杂策略的代表
 *
 * 业务含义：购买量越大，单价越低（批发逻辑）
 *
 * 设计深度：
 * 1. 策略内部可以有复杂逻辑，但对外仍然是简单的 calculate() 接口
 *    这就是策略模式的价值 —— 封装算法复杂度
 * 2. Tier 列表是配置，构造时注入。这展示了"策略的参数化"——
 *    同一个策略类，不同的配置产生不同的行为
 * 3. 与简单的 if-else 阶梯相比，Tier 列表是数据驱动的，可以从数据库加载
 */
public class TieredDiscount implements DiscountStrategy {

    private final List<Tier> tiers; // 按门槛升序排列
    private final String name;

    public TieredDiscount(String name, List<Tier> tiers) {
        this.name = name;
        List<Tier> sorted = new ArrayList<>(tiers);
        sorted.sort(Comparator.comparingDouble(t -> t.threshold));
        this.tiers = Collections.unmodifiableList(sorted);
    }

    @Override
    public DiscountResult calculate(PricingContext context) {
        double total = context.getTotalAmount();

        // 从高到低匹配第一个满足的阶梯
        Tier matched = null;
        for (int i = tiers.size() - 1; i >= 0; i--) {
            if (total >= tiers.get(i).threshold) {
                matched = tiers.get(i);
                break;
            }
        }

        if (matched == null) {
            return DiscountResult.noDiscount(total);
        }

        double finalPrice = total * matched.discountRate;
        return DiscountResult.of(total, finalPrice, describe(),
                String.format("命中阶梯[满%.0f享%.0f折]，%.2f × %.0f%% = %.2f",
                        matched.threshold, matched.discountRate * 10,
                        total, matched.discountRate * 100, finalPrice));
    }

    @Override
    public String describe() {
        StringBuilder sb = new StringBuilder("阶梯价(" + name + ": ");
        for (int i = 0; i < tiers.size(); i++) {
            if (i > 0) sb.append(", ");
            Tier t = tiers.get(i);
            sb.append(String.format("≥%.0f→%.0f折", t.threshold, t.discountRate * 10));
        }
        sb.append(")");
        return sb.toString();
    }

    /**
     * 阶梯配置 —— 值对象
     */
    public static class Tier {
        final double threshold;    // 金额门槛
        final double discountRate; // 对应折扣率

        public Tier(double threshold, double discountRate) {
            this.threshold = threshold;
            this.discountRate = discountRate;
        }

        public static Tier of(double threshold, double discountRate) {
            return new Tier(threshold, discountRate);
        }
    }
}
