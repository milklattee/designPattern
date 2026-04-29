package org.example.decorator.transparency;

import org.example.decorator.core.DataSource;
import org.example.decorator.core.DataSourceDecorator;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 半透明装饰器（Semi-transparent Decorator）
 *
 * GoF 书中区分了两种装饰器：
 *
 * 【透明装饰器】（Transparent Decorator）
 *   - 严格遵守 Component 接口，不添加任何新方法
 *   - 客户端完全不知道装饰器的存在
 *   - 优点：完美的开闭原则，装饰器可以任意堆叠
 *   - 缺点：功能受限于 Component 接口的定义
 *   - 例子：前面的 EncryptionDecorator、CompressionDecorator
 *
 * 【半透明装饰器】（Semi-transparent Decorator）
 *   - 在 Component 接口之外添加了新方法
 *   - 客户端需要知道具体装饰器类型才能使用新方法
 *   - 优点：功能更强大
 *   - 缺点：破坏了透明性，客户端代码与具体装饰器类型耦合
 *   - 例子：本类（CachingDecorator）添加了 evict() 和 getCacheStats()
 *
 * 现实中的例子：
 * - java.io.BufferedInputStream 是半透明的（添加了 mark/reset）
 * - java.io.LineNumberInputStream 是半透明的（添加了 getLineNumber）
 * - java.util.Collections.unmodifiableList() 返回的是透明的装饰器
 *
 * 选择透明还是半透明，核心矛盾是：
 * 「装饰器的可组合性」 vs 「装饰器的表达能力」
 */
public class CachingDecorator extends DataSourceDecorator {

    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private long hits = 0;
    private long misses = 0;
    private final String cacheKey;

    public CachingDecorator(DataSource wrappee, String cacheKey) {
        super(wrappee);
        this.cacheKey = cacheKey;
    }

    @Override
    public void writeData(String data) {
        cache.put(cacheKey, data);
        super.writeData(data);
        System.out.println("[Cache] 写入缓存并穿透到下层");
    }

    @Override
    public String readData() {
        String cached = cache.get(cacheKey);
        if (cached != null) {
            hits++;
            System.out.println("[Cache] 缓存命中! (hits=" + hits + ", misses=" + misses + ")");
            return cached;
        }
        misses++;
        System.out.println("[Cache] 缓存未命中, 穿透到下层 (hits=" + hits + ", misses=" + misses + ")");
        String data = super.readData();
        cache.put(cacheKey, data);
        return data;
    }

    // ========== 以下是「半透明」部分：Component 接口中没有这些方法 ==========

    /**
     * 驱逐缓存 —— 这个方法不在 DataSource 接口中。
     * 如果客户端要调用它，必须知道具体类型是 CachingDecorator。
     *
     * 这就是半透明装饰器的代价：
     * DataSource source = new CachingDecorator(new FileDataSource("f"), "key");
     * source.evict("key"); // 编译错误！DataSource 接口没有 evict
     * ((CachingDecorator) source).evict("key"); // 需要向下转型
     */
    public void evict(String key) {
        cache.remove(key);
        System.out.println("[Cache] 驱逐缓存: " + key);
    }

    public String getCacheStats() {
        double hitRate = (hits + misses) == 0 ? 0 : (double) hits / (hits + misses) * 100;
        return String.format("Cache: size=%d, hits=%d, misses=%d, hitRate=%.1f%%",
                cache.size(), hits, misses, hitRate);
    }
}
