# 装饰器模式（Decorator Pattern）深度解析

## 模式定位

装饰器模式属于**结构型模式**，GoF 原书定义：

> Attach additional responsibilities to an object dynamically.
> Decorators provide a flexible alternative to subclassing for extending functionality.

核心思想一句话：**用组合模拟继承，在运行时动态扩展对象行为。**

---

## 结构解剖

```
           ┌─────────────┐
           │  DataSource  │ ← Component（抽象构件）
           │  (interface) │
           └──────┬───────┘
                  │ implements
         ┌────────┴────────┐
         │                 │
┌────────┴────────┐  ┌─────┴──────────────┐
│ FileDataSource  │  │ DataSourceDecorator │ ← Decorator（抽象装饰器）
│ (Concrete       │  │ (abstract class)    │
│  Component)     │  │ - wrappee: DataSource│
└─────────────────┘  └─────────┬──────────┘
                               │ extends
                    ┌──────────┼──────────┐
                    │          │          │
              ┌─────┴────┐ ┌──┴───┐ ┌───┴──────┐
              │Encryption│ │Compr.│ │Monitoring│  ← ConcreteDecorator
              └──────────┘ └──────┘ └──────────┘
```

### 四个角色

| 角色 | 本项目中 | 职责 |
|------|---------|------|
| Component | `DataSource` | 定义统一接口 |
| ConcreteComponent | `FileDataSource` | 被装饰的原始对象 |
| Decorator | `DataSourceDecorator` | 持有 wrappee 引用，提供默认委托 |
| ConcreteDecorator | `Encryption/Compression/...` | 在委托前后插入增强逻辑 |

---

## 核心洞察

### 1. 继承与组合的辩证统一

装饰器模式是理解「组合优于继承」最好的案例之一，但它的精妙之处在于**同时使用了两者**：

- **继承**（implements DataSource）：为了**类型兼容** —— 装饰后的对象仍然是 DataSource
- **组合**（持有 wrappee）：为了**行为复用** —— 把实际工作委托给被包装对象

这不是简单的「组合替代继承」，而是「用组合做继承做不到的事」。继承是静态的、编译时确定的；组合是动态的、运行时可变的。

### 2. 装饰器的两种用途

| 类型 | 特征 | 例子 |
|------|------|------|
| **数据转换型** | 修改输入/输出数据 | 加密、压缩、编码转换、序列化 |
| **行为增强型** | 不修改数据，只添加副作用 | 日志、监控、缓存、权限、重试、限流 |

行为增强型装饰器本质上就是 AOP 的手动实现。Spring 的 `BeanPostProcessor`、MyBatis 的 `Plugin`、Servlet 的 `Filter` 都是这种思想的工业化应用。

### 3. 透明性光谱

GoF 区分了**透明装饰器**和**半透明装饰器**，但现实中这是一个光谱：

```
完全透明                                            完全不透明
    │                                                    │
    ├─ Collections.unmodifiableList()                     │
    ├─ EncryptionDecorator (严格遵守接口)                 │
    │           ├─ BufferedInputStream (添加 mark/reset)  │
    │           │           ├─ CachingDecorator (evict)   │
    │           │           │                  ├─ 子类     │
    ▼           ▼           ▼                  ▼          ▼
```

**选择透明还是半透明的决策框架：**
- 如果装饰器需要被其他装饰器进一步装饰 → 透明
- 如果装饰器需要暴露管理接口（如缓存驱逐） → 半透明
- 如果不确定 → 先做透明的，需要时再放宽

### 4. 装饰顺序的语义约束

装饰器理论上可以任意组合，但实际中**顺序有语义含义**：

```
正确: Encryption(Compression(File))
  写入: 原文 -> 压缩 -> 加密 -> 存储    ✓ 先压缩再加密，压缩率最优

错误: Compression(Encryption(File))
  写入: 原文 -> 加密 -> 压缩 -> 存储    ✗ 加密后的数据熵值极高，几乎不可压缩
```

这是装饰器模式的一个固有局限：**类型系统无法表达顺序约束**。解决方案：
- 文档约定（最常见）
- Builder 模式封装组合逻辑（推荐）
- 类型标记（过度设计，不推荐）

---

## 与相关模式的对比

### 装饰器 vs 代理（Proxy）

| | 装饰器 | 代理 |
|--|--------|------|
| **意图** | 增强功能 | 控制访问 |
| **wrappee 由谁创建** | 客户端传入 | 代理内部创建 |
| **生命周期** | wrappee 独立于装饰器 | wrappee 由代理管理 |
| **嵌套** | 常见多层嵌套 | 通常单层 |

但现实中界限很模糊。`AuthDecorator` 严格来说是代理（控制访问），但它使用了装饰器的结构。

### 装饰器 vs 策略（Strategy）

- **装饰器**改变的是对象的「皮肤」—— 在外面包一层
- **策略**改变的是对象的「内脏」—— 替换内部算法

装饰器保留了原有行为并在其上增加；策略是完全替换。

### 装饰器 vs 责任链（Chain of Responsibility）

两者结构相似（都是链式委托），但：
- **装饰器**：每个节点都执行，链是确定的
- **责任链**：某个节点处理后可以终止，链是动态的

Servlet Filter 实际上是两者的混合体。

---

## Java 标准库中的装饰器

Java IO 是装饰器模式最经典的工业级应用：

```java
// 四层装饰
InputStream in = new BufferedInputStream(      // 缓冲装饰
                    new DataInputStream(        // 数据类型装饰
                        new GZIPInputStream(    // 解压装饰
                            new FileInputStream("data.gz")  // 具体构件
                        )
                    )
                 );
```

其他例子：
- `Collections.synchronizedList(list)` — 线程安全装饰
- `Collections.unmodifiableList(list)` — 不可变装饰
- `HttpServletRequestWrapper` — Servlet 请求装饰器基类

---

## 反模式与陷阱

### 1. 装饰器中依赖具体实现

```java
// 错误：装饰器不应该知道被装饰的具体类型
class BadDecorator extends DataSourceDecorator {
    void writeData(String data) {
        if (wrappee instanceof FileDataSource) { // 违反里氏替换
            // ...
        }
    }
}
```

### 2. 装饰器改变异常签名

装饰器应该保持与 Component 相同的异常签名。如果装饰器抛出 Component 未声明的受检异常，会破坏替换性。

### 3. 过度装饰

如果发现装饰链经常超过 4-5 层，可能需要重新审视设计 —— 也许应该用 Pipeline 模式或 Interceptor 模式替代。

---

## 本项目代码索引

| 文件 | 角色 | 关键学习点 |
|------|------|-----------|
| `core/DataSource.java` | Component | 接口设计、describe() 自描述技巧 |
| `core/FileDataSource.java` | ConcreteComponent | 被装饰的原始对象 |
| `core/DataSourceDecorator.java` | Decorator | 为什么需要抽象装饰器、wrappee 可见性 |
| `decorators/EncryptionDecorator.java` | ConcreteDecorator | 前置增强 + 后置增强的对称性 |
| `decorators/CompressionDecorator.java` | ConcreteDecorator | 装饰顺序的语义约束 |
| `decorators/MonitoringDecorator.java` | ConcreteDecorator | 行为增强型装饰器、AOP 关联 |
| `transparency/CachingDecorator.java` | 半透明装饰器 | 透明 vs 半透明的 trade-off |
| `realworld/AuthDecorator.java` | 横切关注点 | 装饰器 vs 代理的模糊边界 |
| `realworld/RetryDecorator.java` | 非功能性需求 | 装饰器与 Resilience4j 的关系 |
| `DecoratorDemo.java` | 演示入口 | 5 个场景，逐步深入 |
