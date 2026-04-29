package org.example.decorator.core;

/**
 * Decorator 角色 —— 抽象装饰器
 *
 * 关键设计决策与思考：
 *
 * 1. 【继承 vs 组合的辩证】
 *    装饰器同时使用了继承（implements DataSource）和组合（持有 wrappee）。
 *    继承是为了「类型兼容」—— 装饰器必须是 DataSource 的子类型；
 *    组合是为了「行为复用」—— 装饰器把实际工作委托给被包装对象。
 *    这正是装饰器模式的精髓：用组合实现了继承才能做到的事情。
 *
 * 2. 【为什么需要这个抽象装饰器？】
 *    如果每个具体装饰器都自己持有 wrappee 并实现委托，会产生大量重复代码。
 *    抽象装饰器提供了默认的「直通」委托，具体装饰器只需 override 它关心的方法。
 *    但注意：这不是必须的。如果装饰器很少，直接让具体装饰器实现接口也可以。
 *    GoF 原书中就讨论了这一点。
 *
 * 3. 【wrappee 的可见性】
 *    用 protected 而非 private，让子类可以直接访问被包装对象。
 *    这是一个 trade-off：牺牲了封装性，换来了子类实现的简洁性。
 */
public abstract class DataSourceDecorator implements DataSource {

    protected final DataSource wrappee;

    protected DataSourceDecorator(DataSource wrappee) {
        this.wrappee = wrappee;
    }

    @Override
    public void writeData(String data) {
        wrappee.writeData(data);
    }

    @Override
    public String readData() {
        return wrappee.readData();
    }

    @Override
    public String describe() {
        // 递归构建装饰链的描述，从外到内
        return getClass().getSimpleName() + " -> " + wrappee.describe();
    }
}
