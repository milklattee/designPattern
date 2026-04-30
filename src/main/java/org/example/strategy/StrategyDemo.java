package org.example.strategy;

import org.example.strategy.composite.BestOfStrategy;
import org.example.strategy.composite.StackableStrategy;
import org.example.strategy.core.DiscountResult;
import org.example.strategy.core.DiscountStrategy;
import org.example.strategy.core.PricingContext;
import org.example.strategy.realworld.PricingEngine;
import org.example.strategy.selection.StrategySelector;
import org.example.strategy.strategies.FixedAmountDiscount;
import org.example.strategy.strategies.PercentageDiscount;
import org.example.strategy.strategies.TieredDiscount;

import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * 策略模式综合演示
 *
 * 6 个递进场景，从基础到高级：
 * 1. 基础策略替换 —— 策略模式的最简形式
 * 2. ��件策略 —— isApplicable 与策略自选择
 * 3. 策略组合（BestOf）—— 与 Composite 模式结合
 * 4. 策略叠加（Stackable）—— 组合的另一种语义
 * 5. 动态策略选择 —— 消除 if-else 的注册表模式
 * 6. 完整���价引擎 —— 多模式协作的真实场景
 */
public class StrategyDemo {

    public static void main(String[] args) {
        System.out.println("====== Demo 1: 基础策略替换 ======");
        demo1_BasicStrategy();

        System.out.println("\n====== Demo 2: 条件策略与自选择 ======");
        demo2_ConditionalStrategy();

        System.out.println("\n====== Demo 3: 最优策略选择（Composite 结合）======");
        demo3_BestOfComposite();

        System.out.println("\n====== Demo 4: 策略叠加 ======");
        demo4_StackableStrategies();

        System.out.println("\n====== Demo 5: 动态策略选择（消除 if-else）======");
        demo5_StrategySelector();

        System.out.println("\n====== Demo 6: 完整定价引擎（多模式协作）======");
        demo6_PricingEngine();
    }

    /**
     * Demo 1: 策略模式的基础用法
     *
     * 核心思想：客户端代码��依赖 DiscountStrategy 接口，
     * 不同的策略实现可以自由替换，不影响客户端逻辑。
     *
     * 对比"非策略"的写法：
     *   if (type == PERCENTAGE) { ... }
     *   else if (type == FIXED) { ... }
     *   → 每加一种折扣就要改代码（违反开闭原则）
     */
    static void demo1_BasicStrategy() {
        PricingContext order = PricingContext.builder(100)
                .quantity(3) // 总计 300
                .build();

        // 三种策略，同一个接口，自由替换
        DiscountStrategy[] strategies = {
                new PercentageDiscount(0.8),
                new FixedAmountDiscount(200, 30),
                new PercentageDiscount(0.95, "新人专享95折")
        };

        System.out.println("订单: " + order);
        for (DiscountStrategy strategy : strategies) {
            DiscountResult result = strategy.calculate(order);
            System.out.println("  " + result);
        }
    }

    /**
     * Demo 2: 策略的「自选择」能力
     *
     * isApplicable() 让策略自己决定是否适用。
     * 这看似简单��但意义深远：
     * - 判断逻辑内聚在策略内部，而非散落在外部 if-else 中
     * - 新增策略时只需实现新类，不需要修改选择逻辑
     */
    static void demo2_ConditionalStrategy() {
        DiscountStrategy fullReduction = new FixedAmountDiscount(300, 50);

        PricingContext smallOrder = PricingContext.builder(80).quantity(2).build(); // 160
        PricingContext bigOrder = PricingContext.builder(80).quantity(5).build();   // 400

        System.out.println("小订单 (" + smallOrder.getTotalAmount() + "):");
        System.out.println("  适用? " + fullReduction.isApplicable(smallOrder));
        System.out.println("  " + fullReduction.calculate(smallOrder));

        System.out.println("大订单 (" + bigOrder.getTotalAmount() + "):");
        System.out.println("  适用? " + fullReduction.isApplicable(bigOrder));
        System.out.println("  " + fullReduction.calculate(bigOrder));
    }

    /**
     * Demo 3: 最优策略选择 —— Composite 模式的运用
     *
     * 场景：平台有多种优惠（折扣券、满减券、新人优惠），自动选最优的
     *
     * BestOfStrategy 自身也是 DiscountStrategy：
     * - 它可以被进一步组合（Composite 的递归结构）
     * - 它可以作为另一个选择器的候选策略
     * - 类型一致性是 Composite 模式的灵魂
     */
    static void demo3_BestOfComposite() {
        DiscountStrategy bestOf = new BestOfStrategy(
                new PercentageDiscount(0.85),          // 85 折 → 省 67.5
                new FixedAmountDiscount(300, 50),       // 满 300 减 50
                new FixedAmountDiscount(400, 80)        // 满 400 减 80（不满足）
        );

        PricingContext order = PricingContext.builder(150).quantity(3).build(); // 总计 450
        System.out.println("订单总额: " + order.getTotalAmount());
        System.out.println("最优策略: " + bestOf.describe());
        System.out.println("结果: " + bestOf.calculate(order));
    }

    /**
     * Demo 4: 策略叠加 —— 组合的另一种语义
     *
     * 与 Demo 3 的关键区别：
     * - BestOf: 多选一（互斥）
     * - Stackable: 全部叠加（累积）
     *
     * 注意保底机制：防止折上折让价格低于成本
     */
    static void demo4_StackableStrategies() {
        // 场景：SVIP 享受 8 折 + 满 300 减 30，可叠加
        DiscountStrategy stacked = new StackableStrategy(
                0.5, // 保底：最终价不低于原价的 50%
                new PercentageDiscount(0.8, "会员8折"),
                new FixedAmountDiscount(300, 30)
        );

        PricingContext order = PricingContext.builder(200).quantity(3).build(); // 600
        System.out.println("订单总额: " + order.getTotalAmount());
        System.out.println("叠加策略: " + stacked.describe());
        System.out.println("结果: " + stacked.calculate(order));

        // 演示保底触发
        System.out.println("\n--- 保底机制演示 ---");
        DiscountStrategy aggressive = new StackableStrategy(
                0.6, // 保底 60%
                new PercentageDiscount(0.5, "5折"),
                new FixedAmountDiscount(100, 50)
        );

        PricingContext order2 = PricingContext.builder(200).quantity(1).build(); // 200
        System.out.println("订单总额: " + order2.getTotalAmount());
        System.out.println("结果: " + aggressive.calculate(order2));
    }

    /**
     * Demo 5: 策略注册表 —— 消除 if-else 的优雅方式
     *
     * 传统写法:
     *   if (level == SVIP) return svipDiscount;
     *   else if (level == VIP) return vipDiscount;
     *   else return normalDiscount;
     *
     * 注册表写法：
     *   每个策略注册自己的条件，选择器自动匹配
     *   → 新增策略只需 register()，无需修改已有代码
     *   → 这就是开闭原则的具体体现
     */
    static void demo5_StrategySelector() {
        StrategySelector selector = new StrategySelector()
                .register(
                        ctx -> "SVIP".equals(ctx.getUserLevel()),
                        new PercentageDiscount(0.7, "SVIP专享7折")
                )
                .register(
                        ctx -> "VIP".equals(ctx.getUserLevel()),
                        new PercentageDiscount(0.85, "VIP专享85折")
                )
                .register(
                        ctx -> ctx.getTotalAmount() >= 500,
                        new FixedAmountDiscount(500, 60)
                )
                .fallback(new PercentageDiscount(0.98, "普通用户98折"));

        selector.printRegistry();

        System.out.println("\n--- 不同上下文自动匹配不同策略 ---");
        PricingContext[] orders = {
                PricingContext.builder(200).quantity(3).userLevel("SVIP").build(),
                PricingContext.builder(200).quantity(3).userLevel("VIP").build(),
                PricingContext.builder(200).quantity(3).userLevel("NORMAL").build(),
                PricingContext.builder(50).quantity(2).userLevel("NORMAL").build(),
        };

        for (PricingContext order : orders) {
            DiscountResult result = selector.calculate(order);
            System.out.printf("  [%s, 总额%.0f] → %s%n",
                    order.getUserLevel(), order.getTotalAmount(), result);
        }
    }

    /**
     * Demo 6: 完整定价引擎 —— 多模式协作
     *
     * 这是策略模式在真实系统中的终极形态：
     * - Strategy: 每个折扣算法
     * - Composite: BestOf + Stackable 组合策略
     * - Factory: PricingEngine.createEcommerce() 构建策略树
     * - Decorator: LoggingStrategyDecorator 审计日志
     * - Facade: PricingEngine 对外暴露简单接口
     *
     * 客户端代码极简——只需调用 engine.calculate(context)
     * 所有复杂的策略选择、组合、审计都被封装在内部
     */
    static void demo6_PricingEngine() {
        PricingEngine engine = PricingEngine.createEcommerce();

        System.out.println("--- SVIP 用户，订单 800 ---");
        PricingContext svipOrder = PricingContext.builder(160)
                .quantity(5) // 总计 800
                .userLevel("SVIP")
                .build();
        DiscountResult svipResult = engine.calculate(svipOrder);
        System.out.println("最终: " + svipResult);

        System.out.println("\n--- VIP 用户，订单 650 ---");
        PricingContext vipOrder = PricingContext.builder(130)
                .quantity(5) // 总计 650
                .userLevel("VIP")
                .build();
        DiscountResult vipResult = engine.calculate(vipOrder);
        System.out.println("最终: " + vipResult);

        System.out.println("\n--- 普通用户，订单 350 ---");
        PricingContext normalOrder = PricingContext.builder(70)
                .quantity(5) // 总计 350
                .userLevel("NORMAL")
                .build();
        DiscountResult normalResult = engine.calculate(normalOrder);
        System.out.println("最终: " + normalResult);
    }
}
