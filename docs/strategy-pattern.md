# 策略模式（Strategy Pattern）深度解析

## 模式定位

策略模式属于**行为型模式**，GoF 原书定义：

> Define a family of algorithms, encapsulate each one, and make them interchangeable.
> Strategy lets the algorithm vary independently from clients that use it.

核心思想一句话：**把算法从使用它的代码中抽离出来，让它们可以互相替换。**

---

## 结构解剖

```
       ┌───────────────────┐
       │   PricingContext   │ ← 上下文数据（策略的输入）
       └───────────────────┘
                │ 传入
                ▼
       ┌───────────────────┐         ┌─────────────────────┐
       │  Client / Engine   │────────▶│  DiscountStrategy    │ ← Strategy 接口
       └───────────────────┘ 持有    │  + calculate()       │
                                      │  + isApplicable()    │
                                      └──────────┬──────────┘
                                                 │ implements
                          ┌──────────────────────┼───────────────────────┐
                          │                      │                       │
               ┌───��──────┴─────┐    ┌───────────┴────────┐   ┌────────┴──────────┐
               │PercentageDisc. │    │FixedAmountDiscount  │   │ TieredDiscount    │
               │(打折)          │    │(满减)                │   │(阶梯价)           │
               └────────────────┘    └────────────────────┘   └───────────────────┘
```

### 三个角色

| 角色 | 本项目中 | 职责 |
|------|---------|------|
| Strategy | `DiscountStrategy` | 定义算法族的统一接口 |
| ConcreteStrategy | `PercentageDiscount` 等 | 封装具体算法 |
| Context | `PricingEngine` / 客户端代码 | 持有策略引用，委托执行 |

---

## 核心洞察

### 1. 策略模式 ≠ 多态

很多人把"用接口 + 多态"就等同于策略模式，这是对模式的误读。

**多态**是语言机制；**策略模式**是设计意图。策略模式的关键特征：

1. **算法族**：多个策略解决的是同一类问题（计算折扣），而非恰好有相同接口的无关行为
2. **可互换**：策略之间可以自由替换，不影响客户端
3. **运行时选择**：使用哪个策略是运行时决定的（而非编译时多态绑定）
4. **算法独立于使用者演化**：新增策略不需要修改使用策略的代码

如果你的接口只有一个实现，或者实现之间不能互换使用，那不是策略模式。

### 2. 无状态 vs 有状态策略

| 类型 | 特征 | 线程安全 | 适用场景 |
|------|------|---------|---------|
| **无状态** | 构造时配置注入，不持有可变状态 | 天然安全，可共享 | 大多数场景 |
| **有状态** | 持有运行时可变数据（计数器、缓存等）| 需要同步或不共享 | 需要跨调用记忆的场景 |

**本项目所有策略都是无状态的。** 这是最佳实践——"配置"不等于"状态"：

```java
// 这是配置（构造时确定，之后不变）—— 无状态
class PercentageDiscount {
    private final double rate; // ← 配置
}

// 这是状态（运行时变化）—— 有状态
class LimitedUseDiscount {
    private int remainingUses; // ← 状态！每次调用都变
}
```

有状态策略的问题：
- 多线程需要同步
- 难以在多个上下文间共享
- 测试需要考虑调用顺序

���果必须有状态，考虑把状态放在 Context 而非 Strategy 中。

### 3. 策略选择的演进

策略模式解决了"算法如何封装"，但留下了一个问题：**谁来选策略？**

```
演进路径：

Level 0: 硬编码
    if (type == "VIP") strategy = new VipDiscount();

Level 1: Map 注册表
    Map<String, Strategy> map = ...;
    strategy = map.get(type);

Level 2: 策略自选择（本项目的 isApplicable）
    strategies.stream().filter(s -> s.isApplicable(ctx)).findFirst()

Level 3: StrategySelector（本项目）
    selector.register(condition, strategy)

Level 4: 规则引擎（Drools、Easy Rules）
    把条件和策略的映射关系外部化为规则文件

Level 5: 机器学习
    根据历史数据动态选择最优策略（如动态定价）
```

本项目停在 Level 3 —— 这是大多数业务系统的甜蜜点。Level 4-5 引入了额外的复杂性，需要有对应的业务复杂度来支撑。

### 4. 策略的组合语义

当多个策略并存时，它们如何协作？这是策略模式进阶的核心问题：

| 组合方式 | 语义 | 本项目实现 | 适用场景 |
|---------|------|-----------|---------|
| **互斥选择** | N 选 1，取最优 | `BestOfStrategy` | 自动选最优优惠券 |
| **顺序叠加** | 依次生效，后者基于前者结果 | `StackableStrategy` | VIP 折 + 满减可叠加 |
| **条件路由** | 根据条件走不同分支 | `StrategySelector` | 用户等级决定优惠方案 |
| **优先级链** | 按优先级尝试，第一个适用的生效 | `StrategySelector` | 活动优先于日常折扣 |

注意 `BestOfStrategy` 和 `StackableStrategy` 本身也是 `DiscountStrategy`，可以被递归组合。这不是为了炫技，而是业务现实的需要：

```
真实电商场景：
  - SVIP: 叠加(VIP折 + 大促满减)  ← StackableStrategy
  - 大促: 最优(满300减50, 满500减100, 8折) ← BestOfStrategy
  - 最终: 选择器(SVIP策略 | VIP策略 | 普通策略) ← StrategySelector
```

---

## 与相关模式的对比

### 策略 vs 状态（State）

| | 策略 | 状态 |
|--|------|------|
| **意图** | 选择算法 | 改变对象行为 |
| **谁选择** | 客户端或外部 | 对象自己（基于内部状态） |
| **是否互相感知** | 策略之间不知道对方存在 | 状态之间常常互相切换 |
| **生命周期** | 通常不变（选定后不切换） | 随对象状态频繁切换 |

一句话区分：**策略是"你选哪个"，状态是"我现在是哪个"。**

### 策略 vs 模板方法（Template Method）

| | 策略 | 模板方法 |
|--|------|---------|
| **复用机制** | 组合（持有策略引用） | 继承（子类覆盖步骤） |
| **粒度** | 整个算法可替换 | 算法骨架固定，只替换某些步骤 |
| **灵活性** | 运行时切换 | 编译时确定 |

模板方法说"步骤 3 由子类决定"；策略说"整个���法由外部决定"。

### 策略 vs 装饰器（Decorator）

这两个模式**改变对象的不同层面**：

- **策略**改变对象的「内脏」—— 替换核心算法
- **装饰器**改变对象的「皮肤」—— 在原有行为外面包一层

```java
// 策略：替换计算逻辑
engine.setStrategy(new VipDiscount()); // 核心算法变了

// 装饰器：增强执行过程
new LoggingDecorator(strategy);        // 核心算法没变，只是加了日志
```

**两者可以协作**（本项目 `LoggingStrategyDecorator`）：装饰器包装策略，在不改变策略逻辑的前提下增加横切关注点。

### 策略 vs 命令（Command）

| | 策略 | 命令 |
|--|------|------|
| **封装的是** | 如何做（How） | 做什么（What） |
| **返回值** | 通常有（计算结果） | 通常无（执行副作用） |
| **可撤销** | 通常不需要 | 常见需求 |
| **时序** | 同步计算 | 可队列化、可延迟执行 |

---

## Java/Spring 生态中的策略模式

### JDK 内置

```java
// Comparator —— 最经典的策略
Collections.sort(list, Comparator.comparing(User::getAge)); // 按年龄排序策略
Collections.sort(list, Comparator.comparing(User::getName)); // 替换为按名字排序

// ThreadPoolExecutor 的拒绝策略
new ThreadPoolExecutor(..., new CallerRunsPolicy());    // 调用者执行策略
new ThreadPoolExecutor(..., new AbortPolicy());          // 抛异常策略
new ThreadPoolExecutor(..., new DiscardOldestPolicy()); // 丢弃最旧策略

// java.util.function —— 函数式接口本质上就是轻量级策略
list.stream().filter(predicate).map(function).collect(collector);
//                    ↑策��         ↑策略            ↑策略
```

### Spring 框架

```java
// Resource 加载策略
ResourceLoader loader = new ClassPathResource("..."); // 类路径策略
ResourceLoader loader = new FileSystemResource("..."); // 文件系统策略

// 事务传播策略
@Transactional(propagation = Propagation.REQUIRED)     // 策略 A
@Transactional(propagation = Propagation.REQUIRES_NEW) // 策略 B

// Spring Security 密码编码策略
PasswordEncoder encoder = new BCryptPasswordEncoder();    // BCrypt 策略
PasswordEncoder encoder = new SCryptPasswordEncoder();   // SCrypt 策略
```

### 函数式时代的策略模式

Java 8+ 的 Lambda 让策略模式变得更轻量：

```java
// 传统策略模式
DiscountStrategy strategy = new PercentageDiscount(0.8);

// 函数式风格（当策略逻辑简单时）
DiscountStrategy strategy = ctx ->
    DiscountResult.of(ctx.getTotalAmount(), ctx.getTotalAmount() * 0.8, "8折", "Lambda策略");
```

**但函数式不能完全替代策略类：**
- 策略有多个方法时（calculate + isApplicable + describe）
- 策略需要携带配置时
- 策略逻辑复杂需要多行代码时
- 策略需要被序列化/持久化时

经验法则：**一行能写完的用 Lambda，其他用类。**

---

## 反模式与陷阱

### 1. 策略类爆炸

```java
// 为每个折扣率创建一个类 —— 错误
class Discount10 implements DiscountStrategy { ... }
class Discount20 implements DiscountStrategy { ... }
class Discount30 implements DiscountStrategy { ... }
```

正确做法：参数化策略（本项目的 `PercentageDiscount(rate)`）。

### 2. 上下文泄漏

```java
// 错误：策略直接依赖具体的业务对象
interface DiscountStrategy {
    double calculate(Order order, User user, Campaign campaign);
}
```

应该通过 Context 对象（本项目的 `PricingContext`）隔离策略与业务模型的耦合。

### 3. 策略内隐含的顺序依赖

```java
// 危险：策略 B 假设策略 A 已经执行过
class StrategyB implements DiscountStrategy {
    double calculate(PricingContext ctx) {
        // 假设价格已经被 A 处理过了 —— 这是隐式耦合！
        return ctx.getPrice() * 0.9;
    }
}
```

如果策略有执行顺序要求，应该显式地在组合层（`StackableStrategy`）管理，而非隐含在策略内部。

### 4. 过度策略化

不是所有的 if-else 都需要策略模式。判断标准：

- 只有 2-3 个固定选项且不会增长 → 直接 if-else
- 选项会增长、需要运行时切换、或算法本身复杂 → 用策略模式
- 选项极多且条件复杂 → 考虑规则引擎

---

## 本项目代码索引

| 文件 | 角色 | 关键学习点 |
|------|------|-----------|
| `core/DiscountStrategy.java` | Strategy 接口 | 接口设计、isApplicable 自选择、无状态原则 |
| `core/PricingContext.java` | Context 值对象 | Builder 模式、不可变设计、反腐败层 |
| `core/DiscountResult.java` | 结果值对象 | 为什么不返回简单 double、审计需求 |
| `strategies/PercentageDiscount.java` | 基础策略 | 无状态设计、参数化策略 |
| `strategies/FixedAmountDiscount.java` | 条件策略 | isApplicable 覆盖、策略自选择 |
| `strategies/TieredDiscount.java` | 复杂策略 | 策略封装复杂度、数据驱动配置 |
| `composite/BestOfStrategy.java` | 组合（选最优） | Composite 模式结合、类型一致性 |
| `composite/StackableStrategy.java` | 组合（叠加） | 组合语义差异、保底风控 |
| `selection/StrategySelector.java` | 策略注册表 | 消除 if-else、开闭原则、策略路由 |
| `realworld/LoggingStrategyDecorator.java` | 策略装饰器 | 策略+装饰器协作、横切关注点 |
| `realworld/PricingEngine.java` | 完整引擎 | 多模式协作、工厂方法、门面模式 |
| `StrategyDemo.java` | 演示入口 | 6 个递进场景 |

---

## 思考题

1. 如果折扣策略的配置需要从数据库动态加载，如何设计刷新机制而不影响正在执行的请求？
2. `StackableStrategy` 中，如果某个中间策略计算异常，应该继续还是中断？如何设计容错？
3. 如果需要支持"折扣有效期"（某个策略只在特定时间段生效），应该在哪个层次实现？
4. 在微服务架构中，定价策略如果需要调用外部服务（如用户中心查等级），策略还能保持无状态吗？
