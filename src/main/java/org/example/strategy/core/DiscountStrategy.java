package org.example.strategy.core;

/**
 * 折扣策略接口 —— 策略模式的核心抽象
 *
 * 设计决策：
 * 1. 接口而非抽象类 —— 策略之间没有共同状态，不需要继承层次
 * 2. 方法接收 PricingContext 而非简单的 double —— 策略可能需要订单的多维度信息来决策
 * 3. 返回 DiscountResult 而非简单的 double —— 携带折扣描述，便于审计和展示
 * 4. describe() 方法 —— 策略自描述，运行时可知道当前使用的是什么策略
 *
 * 无状态设计原则：
 * 策略实例应该是无状态的（或者配置在构造时注入后不变），
 * 这样同一个策略实例可以安全地被多个线程/请求共享。
 * "配置"不是"状态"—— 构造时传入的折扣率是配置，运行时变化的计数器才是状态。
 */
public interface DiscountStrategy {

    /**
     * 计算折扣
     *
     * @param context 定价上下文，包含订单金额、用户信息、商品信息等
     * @return 折扣计算结果
     */
    DiscountResult calculate(PricingContext context);

    /**
     * 策略自描述
     */
    String describe();

    /**
     * 判断该策略是否适用于当前上下文
     * 默认返回 true，子策略可以覆盖以实现条件匹配
     *
     * 这个方法是策略模式进阶的关键 —— 它让策略具备了「自选择」能力，
     * 后续 StrategySelector 利用这个方法实现自动策略匹配。
     */
    default boolean isApplicable(PricingContext context) {
        return true;
    }
}
