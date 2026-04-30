package org.example.strategy.composite;

import org.example.strategy.core.DiscountResult;
import org.example.strategy.core.DiscountStrategy;
import org.example.strategy.core.PricingContext;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.StringJoiner;

/**
 * 可叠加策略 —— 多策略顺序叠加计算
 *
 * 业务语义：多个折扣依次生效，后面的折扣基于前面折后的价格计算
 * 例如：先享会员 9 折，再叠加满 200 减 30
 *
 * 与 BestOfStrategy 的对比：
 * - BestOfStrategy: 互斥选择，N 选 1
 * - StackableStrategy: 叠加生效，全部执行
 *
 * 这两个类展示了策略「组合语义」的不同：
 * 同样是"多个策略放一起"，业务含义完全不同，实现也完全不同。
 *
 * 防超卖约束：
 * - maxDiscountRate 限制最大折扣比例，防止叠加后价格过低
 * - 这是真实电商系统中必备的风控逻辑
 */
public class StackableStrategy implements DiscountStrategy {

    private final List<DiscountStrategy> layers;
    private final double maxDiscountRate; // 最大允许折扣率，如 0.5 表示最多打 5 折

    public StackableStrategy(double maxDiscountRate, DiscountStrategy... strategies) {
        this.layers = new ArrayList<>(Arrays.asList(strategies));
        this.maxDiscountRate = maxDiscountRate;
    }

    public StackableStrategy(DiscountStrategy... strategies) {
        this(0.7, strategies); // 默认最多打 3 折（保底 70%）
    }

    @Override
    public DiscountResult calculate(PricingContext context) {
        double originalTotal = context.getTotalAmount();
        double currentPrice = originalTotal;
        double minAllowedPrice = originalTotal * (1 - maxDiscountRate);

        StringJoiner detail = new StringJoiner(" → ");
        detail.add(String.format("原价 %.2f", originalTotal));

        for (DiscountStrategy strategy : layers) {
            if (!strategy.isApplicable(context)) {
                continue;
            }

            // 构建一个基于当前价格的临时上下文
            PricingContext adjustedContext = PricingContext.builder(currentPrice)
                    .quantity(1) // 已经是总价了
                    .userLevel(context.getUserLevel())
                    .orderTime(context.getOrderTime())
                    .categoryCode(context.getCategoryCode())
                    .build();

            DiscountResult layerResult = strategy.calculate(adjustedContext);
            currentPrice = layerResult.getFinalPrice();

            // 防超卖：不允许低于最低保底价
            if (currentPrice < minAllowedPrice) {
                currentPrice = minAllowedPrice;
                detail.add(String.format("[%s] 触发保底价 %.2f", strategy.describe(), minAllowedPrice));
                break;
            }

            detail.add(String.format("[%s] %.2f", strategy.describe(), currentPrice));
        }

        return DiscountResult.of(originalTotal, currentPrice, describe(), detail.toString());
    }

    @Override
    public String describe() {
        StringBuilder sb = new StringBuilder("叠加策略{");
        for (int i = 0; i < layers.size(); i++) {
            if (i > 0) sb.append(" + ");
            sb.append(layers.get(i).describe());
        }
        sb.append(String.format(", 保底%.0f%%}", (1 - maxDiscountRate) * 100));
        return sb.toString();
    }
}
