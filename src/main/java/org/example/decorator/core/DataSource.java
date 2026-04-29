package org.example.decorator.core;

/**
 * Component 角色 —— 抽象构件
 *
 * 设计要点：
 * 1. 这里用接口而非抽象类，因为 Java 单继承的限制使得接口作为 Component 更灵活
 * 2. 方法签名设计得足够通用，让装饰器有足够的「装饰空间」
 * 3. 抛出受检异常 —— 这是装饰器模式中一个常被忽视的设计决策：
 *    装饰器是否应该改变异常签名？答案是不应该，否则会破坏里氏替换原则
 */
public interface DataSource {

    /**
     * 写入数据
     * @param data 原始数据
     */
    void writeData(String data);

    /**
     * 读取数据
     * @return 原始数据
     */
    String readData();

    /**
     * 返回数据源描述，用于调试装饰链
     * 这个方法展示了一个实用技巧：在 Component 中提供「自描述」能力，
     * 让装饰链的组合过程可以被观察和调试
     */
    default String describe() {
        return getClass().getSimpleName();
    }
}
