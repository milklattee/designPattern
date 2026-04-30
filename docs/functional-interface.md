# Java 函数式接口（Functional Interface）深度复习

## 一句话定义

**只有一个抽象方法的接口就是函数式接口**，它可以用 Lambda 表达式来实例化。

```java
// 这就是一个函数式接口
interface Greeting {
    String say(String name);
}

// 传统写法（匿名内部类）
Greeting g1 = new Greeting() {
    @Override
    public String say(String name) { return "Hello, " + name; }
};

// Lambda 写法（Java 8+）
Greeting g2 = name -> "Hello, " + name;

// 两者完全等价，但 Lambda 少了 5 行样板代码
```

---

## 核心概念

### 什么算"只有一个抽象方法"？

```java
// ✓ 函数式接口 —— 1 个抽象方法
interface Converter {
    String convert(int value);
}

// ✓ 函数式接口 —— default 方法不算，仍然只有 1 个抽象方法
interface Converter {
    String convert(int value);
    default String convertWithPrefix(int value) { return "#" + convert(value); }
}

// ✓ 函数式接口 —— Object 的方法（toString/equals/hashCode）不算
interface Converter {
    String convert(int value);
    String toString();  // 来自 Object，不计入
}

// ✗ 不是函数式接口 —— 2 个抽象方法
interface Converter {
    String convert(int value);
    int parse(String text);  // 第二个抽象方法 → 不能用 Lambda
}
```

### @FunctionalInterface 注解

```java
@FunctionalInterface  // 可选，但强烈建议加
interface Converter {
    String convert(int value);
}
```

这个注解的作用：
- **编译期检查**：如果接口不满足函数式接口条件，编译报错
- **文档作用**：告诉其他开发者"这个接口是设计为用 Lambda 的"
- **不加也行**：只要满足条件，不加注解一样可以用 Lambda

类比 `@Override`——不加也能覆盖父类方法，但加了能让编译器帮你检查。

### 为什么本项目的 DiscountStrategy 不能用 Lambda？

```java
public interface DiscountStrategy {
    DiscountResult calculate(PricingContext context);  // 抽象方法 1
    String describe();                                  // 抽象方法 2 ← 多了！
    default boolean isApplicable(PricingContext ctx) { return true; }
}
```

有 2 个抽象方法（`calculate` + `describe`），不是函数式接口。所以 `StrategySelector` 的兜底策略必须用匿名内部类而非 Lambda。

**如果只有 calculate() 一个抽象方法，就可以这样写：**
```java
DiscountStrategy s = ctx -> DiscountResult.of(ctx.getTotalAmount(), ctx.getTotalAmount() * 0.8, "8折", "...");
```

---

## JDK 四大核心函数式接口

Java 8 在 `java.util.function` 包里预定义了 43 个函数式接口，但最核心的只有 4 个，其他都是它们的变体：

### 1. Predicate\<T\> —— 判断（T → boolean）

```java
@FunctionalInterface
public interface Predicate<T> {
    boolean test(T t);
}
```

语义：**"这个东西满足条件吗？"**

```java
Predicate<Integer> isPositive = n -> n > 0;
Predicate<String> isNotEmpty = s -> s != null && !s.isEmpty();

// 在本项目中的使用（StrategySelector.java）
selector.register(
    ctx -> "SVIP".equals(ctx.getUserLevel()),  // ← 这就是 Predicate<PricingContext>
    svipStrategy
);
```

**组合操作**（Predicate 独有的杀手锏）：

```java
Predicate<Integer> isPositive = n -> n > 0;
Predicate<Integer> isEven = n -> n % 2 == 0;

Predicate<Integer> isPositiveAndEven = isPositive.and(isEven);   // 与
Predicate<Integer> isPositiveOrEven = isPositive.or(isEven);     // 或
Predicate<Integer> isNotPositive = isPositive.negate();           // 非

// 实际用法
List<Integer> result = List.of(-3, -2, 0, 1, 2, 4, 7)
        .stream()
        .filter(isPositive.and(isEven))  // 正偶数
        .collect(Collectors.toList());
// → [2, 4]
```

### 2. Function\<T, R\> —— 转换（T → R）

```java
@FunctionalInterface
public interface Function<T, R> {
    R apply(T t);
}
```

语义：**"把 A 变成 B"**

```java
Function<String, Integer> strToLen = String::length;
Function<Integer, String> intToHex = Integer::toHexString;

// 组合
Function<String, String> strToHex = strToLen.andThen(intToHex);
// "hello" → 5 → "5"

// 实际用法
List<String> names = users.stream()
        .map(User::getName)        // ← Function<User, String>
        .collect(Collectors.toList());
```

**andThen vs compose：**
```java
Function<Integer, Integer> doubleIt = x -> x * 2;
Function<Integer, Integer> addThree = x -> x + 3;

doubleIt.andThen(addThree).apply(5);  // 先 double(5)=10，再 add(10)=13
doubleIt.compose(addThree).apply(5);  // 先 add(5)=8，再 double(8)=16
```

### 3. Consumer\<T\> —— 消费（T → void）

```java
@FunctionalInterface
public interface Consumer<T> {
    void accept(T t);
}
```

语义：**"拿到数据，做点事（不返回）"**

```java
Consumer<String> print = System.out::println;
Consumer<User> saveToDb = userRepository::save;

// 链式消费
Consumer<String> printAndLog = print.andThen(s -> logger.info(s));

// 实际用法
users.forEach(user -> System.out.println(user.getName()));
//            ↑ forEach 参数就是 Consumer<User>
```

### 4. Supplier\<T\> —— 供给（() → T）

```java
@FunctionalInterface
public interface Supplier<T> {
    T get();
}
```

语义：**"给我一个东西（不需要输入）"**

```java
Supplier<LocalDateTime> now = LocalDateTime::now;
Supplier<List<String>> emptyList = ArrayList::new;

// 实际用法 —— 延迟计算
Optional<User> user = findUser(id);
User result = user.orElseGet(() -> createDefaultUser());
//                  ↑ Supplier<User>，只有 user 为空时才调用
```

### 四大接口速查表

| 接口 | 输入 | 输出 | 用途 | Stream 中 |
|------|------|------|------|----------|
| `Predicate<T>` | T | boolean | 判断/过滤 | `filter()` |
| `Function<T,R>` | T | R | 转换/映射 | `map()` |
| `Consumer<T>` | T | void | 消费/执行 | `forEach()` |
| `Supplier<T>` | 无 | T | 创建/供给 | `orElseGet()` |

---

## 变体接口

JDK 为了避免自动装箱的性能开销和处理多参数场景，提供了一系列变体：

### 基本类型特化（避免装箱）

```java
// 通用版（有装箱开销）
Predicate<Integer> p = n -> n > 0;     // int → Integer → Boolean → boolean
Function<Integer, Integer> f = n -> n * 2;

// 特化版（无装箱，性能更好）
IntPredicate p = n -> n > 0;           // 直接操作 int
IntUnaryOperator f = n -> n * 2;       // int → int，无装箱
```

| 通用版 | Int 特化 | Long 特化 | Double 特化 |
|--------|---------|-----------|-------------|
| `Predicate<T>` | `IntPredicate` | `LongPredicate` | `DoublePredicate` |
| `Function<T,R>` | `IntFunction<R>` | `LongFunction<R>` | `DoubleFunction<R>` |
| `Consumer<T>` | `IntConsumer` | `LongConsumer` | `DoubleConsumer` |
| `Supplier<T>` | `IntSupplier` | `LongSupplier` | `DoubleSupplier` |
| `UnaryOperator<T>` | `IntUnaryOperator` | `LongUnaryOperator` | `DoubleUnaryOperator` |

### 双参数版（Bi-）

```java
// 单参数
Function<String, Integer>     f = String::length;       // 1 进 1 出
Predicate<String>             p = String::isEmpty;       // 1 进 boolean 出
Consumer<String>              c = System.out::println;   // 1 进 无出

// 双参数
BiFunction<String, String, Integer>  f = (a, b) -> a.length() + b.length();
BiPredicate<String, Integer>         p = (s, n) -> s.length() > n;
BiConsumer<String, Integer>          c = (s, n) -> System.out.printf("%s: %d%n", s, n);

// 实际用法
Map<String, Integer> map = new HashMap<>();
map.forEach((key, value) -> System.out.println(key + "=" + value));
//  ↑ forEach 参数是 BiConsumer<String, Integer>
```

### UnaryOperator 和 BinaryOperator

当输入和输出类型相同时的简化：

```java
// Function<T, T> 的简化 → UnaryOperator<T>
UnaryOperator<String> toUpper = String::toUpperCase;
// 等价于 Function<String, String> toUpper = String::toUpperCase;

// BiFunction<T, T, T> 的简化 → BinaryOperator<T>
BinaryOperator<Integer> sum = Integer::sum;
// 等价于 BiFunction<Integer, Integer, Integer> sum = Integer::sum;

// 实际用法
List<String> names = List.of("alice", "bob");
names.replaceAll(String::toUpperCase);  // replaceAll 参数是 UnaryOperator<String>
// → ["ALICE", "BOB"]

int total = List.of(1, 2, 3).stream().reduce(0, Integer::sum);
//                                      ↑ reduce 参数是 BinaryOperator<Integer>
```

---

## Lambda 表达式语法

### 基础语法

```java
// 完整形式
(Type1 param1, Type2 param2) -> { statements; return value; }

// 编译器能推断类型时可省略类型
(param1, param2) -> { statements; return value; }

// 单参数可省略括号
param -> { statements; return value; }

// 单表达式可省略花括号和 return
param -> expression

// 无参数
() -> expression
```

### 由简到繁的例子

```java
// Level 1: 最简 —— 单参数、单表达式
Predicate<String> isEmpty = s -> s.isEmpty();

// Level 2: 多参数
BiFunction<Integer, Integer, Integer> add = (a, b) -> a + b;

// Level 3: 多行语句
Function<String, Integer> parseOrDefault = s -> {
    try {
        return Integer.parseInt(s);
    } catch (NumberFormatException e) {
        return 0;
    }
};

// Level 4: 无参数
Supplier<List<String>> createList = () -> new ArrayList<>();
```

### 方法引用 —— Lambda 的进一步简化

当 Lambda 体只是调用一个已有方法时，可以用方法引用：

```java
// 静态方法引用: ClassName::staticMethod
Function<String, Integer> parse = Integer::parseInt;
// 等价于: s -> Integer.parseInt(s)

// 实例方法引用（特定对象）: object::method
String prefix = "Hello ";
Function<String, String> greet = prefix::concat;
// 等价于: s -> prefix.concat(s)

// 实例方法引用（任意对象）: ClassName::instanceMethod
Function<String, Integer> len = String::length;
// 等价于: s -> s.length()

// 构造方法引用: ClassName::new
Supplier<ArrayList<String>> newList = ArrayList::new;
// 等价于: () -> new ArrayList<>()
```

**方法引用 vs Lambda 选择原则：**
- 方法引用能表达的 → 用方法引用（更简洁、意图更明确）
- 需要额外逻辑的 → 用 Lambda

```java
// 方法引用 ✓（直接调用已有方法）
users.stream().map(User::getName)

// Lambda ✓（有额外逻辑，方法引用做不了）
users.stream().map(u -> u.getName().toUpperCase())
```

---

## 闭包与变量捕获

Lambda 可以访问外部变量，但有约束：

```java
String prefix = "Hello";  // effectively final
int count = 0;

Consumer<String> greet = name -> {
    System.out.println(prefix + " " + name);  // ✓ 读取 effectively final 变量
    // prefix = "Hi";   // ✗ 编译错误！不能修改捕获的变量
    // count++;          // ✗ 编译错误！不能修改捕获的变量
};
```

**为什么不允许修改？**

Lambda 可能在另一个线程执行，如果允许修改外部局部变量，会产生线程安全问题。Java 选择从编译层面禁止，而非运行时处理。

**绕过方式（需要修改时）：**

```java
// 方式 1: 用数组/原子类包装
AtomicInteger count = new AtomicInteger(0);
list.forEach(item -> count.incrementAndGet());  // ✓

// 方式 2: 用容器
List<String> results = new ArrayList<>();
list.forEach(item -> results.add(item));  // ✓ 没修改引用，只修改了内容
```

---

## 在 Stream 中的协作

四大函数式接口在 Stream API 中各司其职：

```java
List<Order> orders = getOrders();

double totalRevenue = orders.stream()
    .filter(order -> order.getStatus() == PAID)       // Predicate: 过滤已支付
    .filter(order -> order.getAmount() > 100)          // Predicate: 过滤大额
    .map(Order::getAmount)                              // Function: 提取金额
    .peek(amount -> log.info("Processing: {}", amount)) // Consumer: 副作用（日志）
    .reduce(0.0, Double::sum);                          // BinaryOperator: 聚合

// 另一个例子：分组统计
Map<String, Long> countByCategory = orders.stream()
    .collect(Collectors.groupingBy(
        Order::getCategory,    // Function: 分组键
        Collectors.counting()  // 下游收集器
    ));
```

**Stream 方法与函数式接口的对应关系：**

| Stream 方法 | 接收的函数式接口 | 作用 |
|------------|----------------|------|
| `filter()` | `Predicate<T>` | 保留满足条件的元素 |
| `map()` | `Function<T, R>` | 将元素转换为另一种类型 |
| `flatMap()` | `Function<T, Stream<R>>` | 一对多映射后展平 |
| `forEach()` | `Consumer<T>` | 对每个元素执行操作 |
| `peek()` | `Consumer<T>` | 中间操作版 forEach（调试用） |
| `reduce()` | `BinaryOperator<T>` | 将所有元素聚合为一个值 |
| `sorted()` | `Comparator<T>` | 排序（Comparator 也是函数式接口） |
| `collect()` | `Collector<T,A,R>` | 收集结果到容器 |
| `anyMatch()` | `Predicate<T>` | 是否存在匹配元素 |
| `allMatch()` | `Predicate<T>` | 是否全部匹配 |
| `noneMatch()` | `Predicate<T>` | 是否全部不匹配 |

---

## 与设计模式的关系

函数式接口让某些设计模式变得更轻量：

### 策略模式

```java
// 传统：定义接口 + 实现类
class VipDiscount implements DiscountStrategy { ... }

// 函数式：如果策略接口只有一个方法，Lambda 直接搞定
// （但本项目的 DiscountStrategy 有多个方法，不适用）
```

### 观察者模式

```java
// 传统
button.addListener(new ClickListener() {
    @Override
    public void onClick(Event e) { handleClick(e); }
});

// 函数式
button.addListener(e -> handleClick(e));  // ClickListener 是函数式接口
button.addListener(this::handleClick);     // 方法引用更简洁
```

### 模板方法 → 函数式参数

```java
// 传统模板方法：继承 + 覆盖
abstract class DataParser {
    final void parse(String data) {
        validate(data);
        List<String> lines = split(data);   // 子类覆盖
        lines.forEach(this::processLine);   // 子类覆盖
    }
    abstract List<String> split(String data);
    abstract void processLine(String line);
}

// 函数式替代：组合 + 传入
class DataParser {
    void parse(String data,
               Function<String, List<String>> splitter,  // 注入"算法步骤"
               Consumer<String> processor) {
        validate(data);
        splitter.apply(data).forEach(processor);
    }
}

parser.parse(data, s -> Arrays.asList(s.split(",")), System.out::println);
```

---

## 常见陷阱

### 1. 受检异常

Lambda 不能抛出函数式接口未声明的受检异常：

```java
// ✗ 编译错误：Function 的 apply 没有声明 throws IOException
Function<String, String> readFile = path -> new String(Files.readAllBytes(Paths.get(path)));

// 解决方案 1：try-catch 包裹
Function<String, String> readFile = path -> {
    try {
        return new String(Files.readAllBytes(Paths.get(path)));
    } catch (IOException e) {
        throw new UncheckedIOException(e);  // 转为非受检异常
    }
};

// 解决方案 2：自定义函数式接口
@FunctionalInterface
interface ThrowingFunction<T, R> {
    R apply(T t) throws Exception;
}
```

### 2. Lambda 中的 this

```java
class MyClass {
    Runnable r1 = new Runnable() {
        @Override
        public void run() {
            System.out.println(this);  // this = 匿名内部类实例
        }
    };

    Runnable r2 = () -> {
        System.out.println(this);      // this = MyClass 实例！
    };
}
```

Lambda 中的 `this` 指向**外围类**，匿名内部类中的 `this` 指向**匿名类自身**。

### 3. 序列化

Lambda 默认不可序列化。如果需要序列化（如分布式计算），需要交叉类型转换：

```java
Predicate<String> p = (Predicate<String> & Serializable) s -> s.isEmpty();
```

---

## 速查总结

```
无参数，有返回值     → Supplier<T>         () → T
有参数，无返回值     → Consumer<T>         T → void
有参数，返回 boolean → Predicate<T>        T → boolean
有参数，有返回值     → Function<T, R>      T → R
输入输出类型相同     → UnaryOperator<T>    T → T
两个参数            → 加 Bi- 前缀
基本类型            → 加 Int/Long/Double 前缀
```
