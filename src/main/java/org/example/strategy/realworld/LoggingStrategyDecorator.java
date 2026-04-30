package org.example.strategy.realworld;

import org.example.strategy.core.DiscountResult;
import org.example.strategy.core.DiscountStrategy;
import org.example.strategy.core.PricingContext;

/**
 * 策略装饰器 —— 策略模式与装饰器模式的自然结合
 *
 * 为什么需要这个？
 * 在真实系统中，折扣计算不只是"算个数"这么简单，还需要：
 * - 记录日志（审计要求）
 * - 检查前置条件（风控）
 * - 计时（性能监控）
 *
 * 这些横切关注点如果写在每个策略里，就会重复。
 * 用装饰器包装策略，就能在不修改策略代码的情况下添加这些行为。
 *
 * 注意与装饰器模式学习中的区别：
 * - 装饰器模式中的装饰器包装的是 DataSource（组件）
 * - 这里包装的是 DiscountStrategy（策略）
 * - 本质相同：透明地增强行为，不改变接口类型
 *
 * 这就是"装饰器改变策略的皮肤"——
 * 策略的核��算法（内脏）不变，但执行过程（皮肤）被增强了。
 */
public class LoggingStrategyDecorator implements DiscountStrategy {

    private final DiscountStrategy delegate;
    private final boolean verbose;

    public LoggingStrategyDecorator(DiscountStrategy delegate) {
        this(delegate, false);
    }

    public LoggingStrategyDecorator(DiscountStrategy delegate, boolean verbose) {
        this.delegate = delegate;
        this.verbose = verbose;
    }

    @Override
    public DiscountResult calculate(PricingContext context) {
        if (verbose) {
            System.out.printf("[AUDIT] 开始计算折扣 | 策略=%s | 输入=%s%n",
                    delegate.describe(), context);
        }

        long start = System.nanoTime();
        DiscountResult result = delegate.calculate(context);
        long elapsed = System.nanoTime() - start;

        System.out.printf("[AUDIT] %s | 耗时=%dμs | 折扣=%.2f%n",
                result.getStrategyName(), elapsed / 1000, result.getDiscountAmount());

        return result;
    }

    @Override
    public boolean isApplicable(PricingContext context) {
        return delegate.isApplicable(context);
    }

    @Override
    public String describe() {
        return delegate.describe() + "(带审计)";
    }
}
