package org.example.strategy.composite;

import org.example.strategy.core.DiscountResult;
import org.example.strategy.core.DiscountStrategy;
import org.example.strategy.core.PricingContext;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 最优策略选择器 —— Composite 模式与策略模式的结合
 *
 * 业务语义：从多个候选策略中，选出折扣最大的那个（对用户最优）
 *
 * 设计洞察：
 * 1. BestOfStrategy 自身也实现了 DiscountStrategy 接口
 *    → 它既是"策略的容器"，又是"一个策略"
 *    → 这就是 Composite 模式的精髓：组合体与单体的类型一致
 *
 * 2. 为什么这不是装饰器？
 *    - 装饰器是"在原有行为上叠加"，保留并增强
 *    - 这里是"从多个行为中选择一个"，是选择而非叠加
 *
 * 3. 现实场景：
 *    - 电商平台"自动使用最优优惠券"
 *    - 保险报价"多家公司报价取最低"
 */
public class BestOfStrategy implements DiscountStrategy {

    private final List<DiscountStrategy> candidates;

    public BestOfStrategy(DiscountStrategy... strategies) {
        this.candidates = new ArrayList<>(Arrays.asList(strategies));
    }

    public BestOfStrategy(List<DiscountStrategy> strategies) {
        this.candidates = new ArrayList<>(strategies);
    }

    @Override
    public DiscountResult calculate(PricingContext context) {
        double total = context.getTotalAmount();
        DiscountResult best = DiscountResult.noDiscount(total);

        for (DiscountStrategy strategy : candidates) {
            if (!strategy.isApplicable(context)) {
                continue;
            }
            DiscountResult result = strategy.calculate(context);
            if (result.getDiscountAmount() > best.getDiscountAmount()) {
                best = result;
            }
        }

        return best;
    }

    @Override
    public String describe() {
        StringBuilder sb = new StringBuilder("最优选择{");
        for (int i = 0; i < candidates.size(); i++) {
            if (i > 0) sb.append(" | ");
            sb.append(candidates.get(i).describe());
        }
        sb.append("}");
        return sb.toString();
    }
}
