package org.example.decorator.decorators;

import org.example.decorator.core.DataSource;
import org.example.decorator.core.DataSourceDecorator;

import java.util.concurrent.atomic.AtomicLong;

/**
 * ConcreteDecorator —— 监控装饰器（横切关注点装饰）
 *
 * 这个装饰器展示了装饰器模式在 AOP（面向切面编程）中的应用。
 * Spring 的 BeanPostProcessor、MyBatis 的 Plugin 本质上都是装饰器。
 *
 * 与前面的加密/压缩不同，这个装饰器不修改数据流，只观察数据流。
 * 这引出了装饰器的两种用途：
 * 1. 数据转换型：修改输入/输出（加密、压缩、编码转换）
 * 2. 行为增强型：不修改数据，只添加副作用（日志、监控、缓存、权限校验）
 */
public class MonitoringDecorator extends DataSourceDecorator {

    private final AtomicLong totalWriteBytes = new AtomicLong(0);
    private final AtomicLong totalReadBytes = new AtomicLong(0);
    private final AtomicLong writeCount = new AtomicLong(0);
    private final AtomicLong readCount = new AtomicLong(0);

    public MonitoringDecorator(DataSource wrappee) {
        super(wrappee);
    }

    @Override
    public void writeData(String data) {
        long start = System.nanoTime();
        super.writeData(data);
        long elapsed = System.nanoTime() - start;

        writeCount.incrementAndGet();
        totalWriteBytes.addAndGet(data.length());
        System.out.printf("[Monitor] WRITE #%d | %d bytes | %.2f ms%n",
                writeCount.get(), data.length(), elapsed / 1_000_000.0);
    }

    @Override
    public String readData() {
        long start = System.nanoTime();
        String data = super.readData();
        long elapsed = System.nanoTime() - start;

        readCount.incrementAndGet();
        totalReadBytes.addAndGet(data.length());
        System.out.printf("[Monitor] READ  #%d | %d bytes | %.2f ms%n",
                readCount.get(), data.length(), elapsed / 1_000_000.0);
        return data;
    }

    /** 获取统计摘要 —— 这是「半透明装饰器」的一个实例，后面会详细讨论 */
    public String getStats() {
        return String.format("Stats: writes=%d (%d bytes), reads=%d (%d bytes)",
                writeCount.get(), totalWriteBytes.get(),
                readCount.get(), totalReadBytes.get());
    }
}
