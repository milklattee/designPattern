package org.example.strategy.realworld;

import org.example.strategy.composite.BestOfStrategy;
import org.example.strategy.composite.StackableStrategy;
import org.example.strategy.core.DiscountResult;
import org.example.strategy.core.DiscountStrategy;
import org.example.strategy.core.PricingContext;
import org.example.strategy.selection.StrategySelector;
import org.example.strategy.strategies.FixedAmountDiscount;
import org.example.strategy.strategies.PercentageDiscount;
import org.example.strategy.strategies.TieredDiscount;

import java.util.Arrays;

/**
 * 定价引擎 —— 策略模式在真实系统中的完整体现
 *
 * 这个类展示了策略模式与工厂模式的结合：
 * - 工厂负责"根据业务规则组装出正确的策略"
 * - 引擎持有组装好的策略，对外提供统一的定价接口
 *
 * 架构层次：
 * ┌─────────────────────────────────────────┐
 * │          PricingEngine（门面）            │
 * │  - 对外暴露简单的 calculate() 接口       │
 * ├─────────────────────────────────────────┤
 * │      StrategySelector（策略路由）         │
 * │  - 根据上下文选择策略分支                 │
 * ├──────────┬──────────┬──────────────────┤
 * │  SVIP策略 │  VIP策略  │  普通策略         │
 * │(Stackable)│(BestOf) │ (Tiered)         │
 * ├──────────┴──────────┴──────────────────┤
 * │    LoggingStrategyDecorator（装饰器）     │
 * │  - 所有策略执行时自动记录审计日志         │
 * └─────────────────────────────────────────┘
 *
 * 设计模式协作关系：
 * - Strategy: 每个折扣算法是一个策略
 * - Composite: BestOfStrategy/StackableStrategy 组合多个策略
 * - Factory Method: buildStrategyFor() 根据条件创建策略
 * - Decorator: LoggingStrategyDecorator 增强策略行为
 * - Facade: PricingEngine 本身是门面，隐藏复杂的策略选择/组合逻辑
 */
public class PricingEngine {

    private final DiscountStrategy rootStrategy;

    private PricingEngine(DiscountStrategy rootStrategy) {
        this.rootStrategy = rootStrategy;
    }

    /**
     * 计算定价 —— 客户端唯一需要调用的方法
     */
    public DiscountResult calculate(PricingContext context) {
        return rootStrategy.calculate(context);
    }

    /**
     * 创建标准电商定价引擎
     *
     * 规则：
     * - SVIP: 专享 7 折 + 满 500 减 100，可叠加
     * - VIP:  8 折 和 满 300 减 50 取最优
     * - 普通用户: 按订单金额享受阶梯折扣
     */
    public static PricingEngine createEcommerce() {
        // SVIP 策略：叠加（折扣 + 满减）
        DiscountStrategy svipStrategy = new StackableStrategy(
                0.5, // 保底 50%，防止叠加后价格过低
                new PercentageDiscount(0.7, "SVIP专享7折"),
                new FixedAmountDiscount(500, 100)
        );

        // VIP 策略：8折 和 满减 取最优
        DiscountStrategy vipStrategy = new BestOfStrategy(
                new PercentageDiscount(0.8, "VIP8折"),
                new FixedAmountDiscount(300, 50),
                new FixedAmountDiscount(600, 120)
        );

        // 普通用户：阶梯折扣
        DiscountStrategy normalStrategy = new TieredDiscount("普通用户阶梯",
                Arrays.asList(
                        TieredDiscount.Tier.of(100, 0.98),  // 满100享98折
                        TieredDiscount.Tier.of(300, 0.95),  // 满300享95折
                        TieredDiscount.Tier.of(500, 0.92),  // 满500享92折
                        TieredDiscount.Tier.of(1000, 0.88)  // 满1000享88折
                )
        );

        // 策略选择器：根据用户等级路由
        StrategySelector selector = new StrategySelector()
                .register(ctx -> "SVIP".equals(ctx.getUserLevel()), svipStrategy)
                .register(ctx -> "VIP".equals(ctx.getUserLevel()), vipStrategy)
                .fallback(normalStrategy);

        // 装饰器包装：所有策略执行时自动审计
        DiscountStrategy withLogging = new LoggingStrategyDecorator(selector, true);

        return new PricingEngine(withLogging);
    }

    /**
     * 创建简单引擎（用于演示/测试）
     */
    public static PricingEngine simple(DiscountStrategy strategy) {
        return new PricingEngine(strategy);
    }
}
