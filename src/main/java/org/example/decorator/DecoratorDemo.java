package org.example.decorator;

import org.example.decorator.core.DataSource;
import org.example.decorator.core.FileDataSource;
import org.example.decorator.decorators.CompressionDecorator;
import org.example.decorator.decorators.EncryptionDecorator;
import org.example.decorator.decorators.MonitoringDecorator;
import org.example.decorator.realworld.AuthDecorator;
import org.example.decorator.realworld.RetryDecorator;
import org.example.decorator.transparency.CachingDecorator;

/**
 * 装饰器模式综合演示
 *
 * 每个 demo 方法展示一个关键概念，可以独立运行和理解。
 */
public class DecoratorDemo {

    public static void main(String[] args) {
        System.out.println("====== Demo 1: 基础装饰 ======");
        demo1_BasicDecoration();

        System.out.println("\n====== Demo 2: 装饰链组合与顺序 ======");
        demo2_DecorationOrder();

        System.out.println("\n====== Demo 3: 运行时动态组合 ======");
        demo3_RuntimeComposition();

        System.out.println("\n====== Demo 4: 半透明装饰器 ======");
        demo4_SemiTransparent();

        System.out.println("\n====== Demo 5: 真实场景 —— 带权限和重试的数据管道 ======");
        demo5_RealWorldPipeline();
    }

    /**
     * Demo 1: 装饰器的基本使用
     * 关注点：客户端代码只依赖 DataSource 接口，完全不知道装饰器的存在
     */
    static void demo1_BasicDecoration() {
        // 未装饰
        DataSource raw = new FileDataSource("demo1.txt");
        raw.writeData("Hello, Decorator Pattern!");
        System.out.println("读取: " + raw.readData());

        System.out.println("---");

        // 加密装饰
        DataSource encrypted = new EncryptionDecorator(new FileDataSource("demo1_enc.txt"));
        encrypted.writeData("Hello, Decorator Pattern!");
        System.out.println("读取(自动解密): " + encrypted.readData());
    }

    /**
     * Demo 2: 装饰链的组合顺序
     * 关注点：装饰器像洋葱一样层层包裹，顺序决定了处理流水线
     *
     * 写入方向（由外到内）：数据 -> 监控 -> 加密 -> 压缩 -> 文件
     * 读取方向（由内到外）：文件 -> 解压 -> 解密 -> 监控 -> 数据
     *
     * 对比：如果用继承实现同样的功能：
     * - FileDataSource
     * - CompressedFileDataSource extends FileDataSource
     * - EncryptedCompressedFileDataSource extends CompressedFileDataSource
     * - MonitoredEncryptedCompressedFileDataSource extends ...
     * 这就是「类爆炸」问题 —— 3 个功能就需要 2^3 = 8 个类
     */
    static void demo2_DecorationOrder() {
        DataSource pipeline = new MonitoringDecorator(
                new EncryptionDecorator(
                        new CompressionDecorator(
                                new FileDataSource("demo2.txt")
                        )
                )
        );

        // describe() 可以看到完整的装饰链
        System.out.println("装饰链: " + pipeline.describe());

        String originalData = "装饰器模式是结构型设计模式中最优雅的模式之一。"
                + "它完美体现了「开闭原则」和「组合优于继承」的设计理念。";

        pipeline.writeData(originalData);
        System.out.println("---");
        String result = pipeline.readData();
        System.out.println("最终结果: " + result);
        System.out.println("数据完整性: " + originalData.equals(result));
    }

    /**
     * Demo 3: 运行时动态组合
     * 关注点：装饰器可以根据运行时条件动态组合，这是继承做不到的
     */
    static void demo3_RuntimeComposition() {
        boolean enableEncryption = true;   // 模拟配置
        boolean enableCompression = false; // 模拟配置
        boolean enableMonitoring = true;   // 模拟配置

        DataSource source = new FileDataSource("demo3.txt");

        // 根据配置动态构建装饰链
        if (enableCompression) {
            source = new CompressionDecorator(source);
        }
        if (enableEncryption) {
            source = new EncryptionDecorator(source);
        }
        if (enableMonitoring) {
            source = new MonitoringDecorator(source);
        }

        System.out.println("动态构建的装饰链: " + source.describe());
        source.writeData("动态组合的数据");
        System.out.println("读取: " + source.readData());
    }

    /**
     * Demo 4: 半透明装饰器的代价
     * 关注点：CachingDecorator.evict() 和 getCacheStats() 不在 DataSource 接口中
     */
    static void demo4_SemiTransparent() {
        // 作为 DataSource 使用（透明部分正常工作）
        CachingDecorator cached = new CachingDecorator(
                new FileDataSource("demo4.txt"), "demo4");

        cached.writeData("缓存测试数据");
        System.out.println("第一次读取(miss): " + cached.readData());
        System.out.println("第二次读取(hit):  " + cached.readData());
        System.out.println("第三次读取(hit):  " + cached.readData());

        // 半透明部分 —— 必须知道具体类型
        System.out.println(cached.getCacheStats());

        // 如果声明为 DataSource 类型，就无法调用 getCacheStats()
        DataSource asInterface = cached;
        // asInterface.getCacheStats(); // 编译错误！
        // 这就是半透明装饰器的 trade-off
    }

    /**
     * Demo 5: 真实场景 —— 构建完整的数据处理管道
     *
     * 场景：一个需要权限控制、自动重试、加密存储、性能监控的数据源
     * 装饰链（由外到内）：
     *   Auth -> Retry -> Monitoring -> Encryption -> File
     *
     * 这种构建方式在 Spring 的 Filter 链、Servlet 的 Filter 链、
     * Netty 的 ChannelPipeline 中都有体现。
     */
    static void demo5_RealWorldPipeline() {
        DataSource pipeline = new AuthDecorator(
                new RetryDecorator(
                        new MonitoringDecorator(
                                new EncryptionDecorator(
                                        new FileDataSource("production.dat")
                                )
                        ),
                        3,   // 最多重试 3 次
                        100  // 重试间隔 100ms
                ),
                "admin_user",  // 当前用户
                "ADMIN"        // 所需角色
        );

        System.out.println("生产管道: " + pipeline.describe());
        pipeline.writeData("敏感业务数据：用户订单 #12345");
        System.out.println("---");
        System.out.println("读取: " + pipeline.readData());

        // 演示权限不足的情况
        System.out.println("\n--- 权限不足场景 ---");
        DataSource restrictedPipeline = new AuthDecorator(
                new FileDataSource("production.dat"),
                "guest_user",
                "ADMIN"
        );

        try {
            restrictedPipeline.readData();
        } catch (SecurityException e) {
            System.out.println("预期的异常: " + e.getMessage());
        }
    }
}
