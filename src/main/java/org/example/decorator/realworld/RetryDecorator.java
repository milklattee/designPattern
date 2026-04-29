package org.example.decorator.realworld;

import org.example.decorator.core.DataSource;
import org.example.decorator.core.DataSourceDecorator;

/**
 * 真实场景：重试装饰器
 *
 * 展示装饰器模式处理「非功能性需求」的能力。
 * 重试逻辑是典型的横切关注点，它不关心被装饰的是什么操作。
 *
 * 思考：这种装饰器和 Spring Retry / Resilience4j 的 @Retryable 有什么关系？
 * 答：框架用的是代理（Proxy）+ AOP 来实现，但底层思想完全一致。
 * Proxy 是动态的装饰器，Decorator 是静态的 Proxy。
 */
public class RetryDecorator extends DataSourceDecorator {

    private final int maxRetries;
    private final long retryDelayMs;

    public RetryDecorator(DataSource wrappee, int maxRetries, long retryDelayMs) {
        super(wrappee);
        this.maxRetries = maxRetries;
        this.retryDelayMs = retryDelayMs;
    }

    @Override
    public void writeData(String data) {
        executeWithRetry("writeData", () -> super.writeData(data));
    }

    @Override
    public String readData() {
        return executeWithRetryReturn("readData", () -> super.readData());
    }

    private void executeWithRetry(String operation, Runnable action) {
        executeWithRetryReturn(operation, () -> {
            action.run();
            return null;
        });
    }

    private <T> T executeWithRetryReturn(String operation, java.util.function.Supplier<T> action) {
        Exception lastException = null;
        for (int attempt = 1; attempt <= maxRetries + 1; attempt++) {
            try {
                if (attempt > 1) {
                    System.out.printf("[Retry] %s 第 %d 次重试 (共 %d 次机会)%n",
                            operation, attempt - 1, maxRetries);
                }
                return action.get();
            } catch (Exception e) {
                lastException = e;
                System.out.printf("[Retry] %s 失败: %s%n", operation, e.getMessage());
                if (attempt <= maxRetries) {
                    try {
                        Thread.sleep(retryDelayMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("重试被中断", ie);
                    }
                }
            }
        }
        throw new RuntimeException(
                operation + " 在 " + maxRetries + " 次重试后仍然失败", lastException);
    }
}
