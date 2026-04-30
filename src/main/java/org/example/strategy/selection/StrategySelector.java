package org.example.strategy.selection;

import org.example.strategy.core.DiscountResult;
import org.example.strategy.core.DiscountStrategy;
import org.example.strategy.core.PricingContext;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * 策略选择器 —— 消除 if-else 的核心手段
 *
 * 传统方式（反模式）：
 * <pre>
 *   if (user.level == VIP) {
 *       return new VipDiscount();
 *   } else if (order.amount > 1000) {
 *       return new BigOrderDiscount();
 *   } else if (isHoliday()) {
 *       return new HolidayDiscount();
 *   } else {
 *       return noDiscount();
 *   }
 * </pre>
 *
 * 问题：
 * 1. 每加一种策略，就要改这个 if-else（违反开闭原则）
 * 2. 条件判断和策略选择耦合在一起
 * 3. 无法在运行时动态注册新策略
 *
 * StrategySelector 解法：
 * - 每个策略自带 isApplicable() 判断条件
 * - 或者通过 register(condition, strategy) 外部注册条件
 * - 选择器遍历注册表，自动匹配第一个适用的策略
 *
 * 进阶理解：
 * 这本质上是"策略的策略"—— 选择哪个策略本身也是一种策略。
 * 在更复杂的系��中，这会演化为"规则引擎"（如 Drools）。
 */
public class StrategySelector implements DiscountStrategy {

    private final List<ConditionalStrategy> registry = new ArrayList<>();
    private DiscountStrategy fallback;

    public StrategySelector() {
        this.fallback = new DiscountStrategy() {
            @Override
            public DiscountResult calculate(PricingContext context) {
                return DiscountResult.noDiscount(context.getTotalAmount());
            }

            @Override
            public String describe() {
                return "无折扣(兜底)";
            }
        };
    }

    /**
     * 注册策略（使用策略自身的 isApplicable 作为条件）
     */
    public StrategySelector register(DiscountStrategy strategy) {
        registry.add(new ConditionalStrategy(strategy::isApplicable, strategy));
        return this;
    }

    /**
     * 注册策略（使用外部条件）
     * 这种方式让策略保持纯粹——只管计算，不管选择
     */
    public StrategySelector register(Predicate<PricingContext> condition, DiscountStrategy strategy) {
        registry.add(new ConditionalStrategy(condition, strategy));
        return this;
    }

    /**
     * 设置兜底策略
     */
    public StrategySelector fallback(DiscountStrategy fallback) {
        this.fallback = fallback;
        return this;
    }

    @Override
    public DiscountResult calculate(PricingContext context) {
        for (ConditionalStrategy entry : registry) {
            if (entry.condition.test(context)) {
                return entry.strategy.calculate(context);
            }
        }
        return fallback.calculate(context);
    }

    @Override
    public String describe() {
        return String.format("策略选择器(注册策略数=%d)", registry.size());
    }

    /**
     * 查看所有注册的策略（调试用）
     */
    public void printRegistry() {
        System.out.println("=== 策略注册表 ===");
        for (int i = 0; i < registry.size(); i++) {
            System.out.printf("  优先级 %d: %s%n", i + 1, registry.get(i).strategy.describe());
        }
        System.out.println("  兜底: " + fallback.describe());
    }

    private static class ConditionalStrategy {
        final Predicate<PricingContext> condition;
        final DiscountStrategy strategy;

        ConditionalStrategy(Predicate<PricingContext> condition, DiscountStrategy strategy) {
            this.condition = condition;
            this.strategy = strategy;
        }
    }
}
