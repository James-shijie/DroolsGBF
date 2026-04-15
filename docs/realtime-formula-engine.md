# Spring Boot 实时 JSON 公式计算引擎设计（50ms 周期）

## 1. 目标与约束

- 输入：每 `50ms` 一条 JSON（约 `1000` 字段）。
- 输出：基于可配置公式的实时指标。
- 公式非写死：新增计算时只需配置，不改 Java 代码。
- 计算延迟：单周期内（50ms）完成当前批次的增量计算。

## 2. 总体架构

```text
数据源(MQ/Kafka/TCP)
   -> Ingest(反序列化+字段字典映射)
   -> EventBus(RingBuffer)
   -> Formula Engine
       - 表达式编译器(启动/热更新时)
       - 增量窗口算子(Max/Min/Sum/Avg/Range/...)
       - 状态存储(内存 + 可选 RocksDB)
   -> 输出(缓存/时序库/告警)
```

### 2.1 核心思想

1. **公式配置化**：将“算什么”从代码中抽离到数据库或配置中心。
2. **编译一次，多次执行**：公式在发布时编译为 AST/字节码；运行时只做执行。
3. **滑动窗口增量更新**：避免每 50ms 扫描 100 秒全量数据。
4. **字段 ID 化**：JSON 字段映射为 `int` 下标，执行阶段避免字符串查找。

## 3. 公式 DSL 建议

示例（YAML / DB 均可）：

```yaml
formulas:
  - id: f1
    name: A1_max_all
    expr: max_all(A1)
  - id: f2
    name: A1_avg_100s
    expr: avg_win(A1, 100s)
  - id: f3
    name: A2_range_100s
    expr: range_win(A2, 100s)
```

可支持函数：

- `max_all(x)`：全程最大值（单变量状态）。
- `avg_win(x, T)`：最近 T 时间窗平均值。
- `range_win(x, T)`：最近 T 时间窗极差 = `max - min`。
- 后续可扩展：`sum_win`, `count_win`, `stddev_win`, `percentile_win`。

## 4. 数据结构与算法（性能关键）

### 4.1 时间窗平均值 `avg_win`

状态：

- 双端队列 `Deque<(ts, value)>`
- 当前窗口和 `sum`

每条数据到来：

1. push 新值，`sum += v`
2. 弹出过期（`ts < now - window`）并 `sum -= expired`
3. 平均值 `sum / deque.size`

复杂度：摊还 `O(1)`。

### 4.2 时间窗最大最小（用于 `range_win`）

用两个单调队列：

- `maxDeque`（单调递减）
- `minDeque`（单调递增）

每条数据：

1. 入队前弹掉队尾无效元素保持单调性。
2. 弹出窗口外元素。
3. `range = maxDeque.head - minDeque.head`

复杂度：摊还 `O(1)`。

### 4.3 全程最大值 `max_all`

状态：一个 `double max`，逐条比较更新，`O(1)`。

## 5. Spring Boot 模块划分

- `formula-core`
  - DSL 解析与表达式编译
  - 算子接口 `Operator`
- `formula-runtime`
  - 事件处理线程
  - 状态管理（内存）
- `formula-config`
  - 公式 CRUD + 热更新
- `formula-output`
  - 结果发布（Redis/TSDB/WebSocket）

接口示意：

```java
public interface Operator {
    void onEvent(long ts, double[] values);
    double current();
}
```

> `values` 用 `double[]`，索引来自字段字典，避免 `Map<String,Object>` 热路径开销。

## 6. 运行链路建议

1. 启动时加载字段字典（如 `A1 -> 0, A2 -> 1...`）。
2. 加载公式并编译为 operator graph。
3. 接收 JSON 后做一次解析+映射为 `double[]`。
4. 将事件投递到单线程/分区线程引擎执行（避免锁竞争）。
5. 输出当前结果。

## 7. 并行与分片

当单实例接近瓶颈时：

- 按设备 ID / 产线 ID 分片，多实例并行。
- 每个分片内保持事件时序。
- 公式引擎线程模型：
  - 低延迟优先：单线程事件循环（每分片一个线程）。
  - 吞吐优先：多分片固定线程池。

## 8. 50ms SLA 落地参数

建议目标（单分片）：

- JSON 解析：`< 5ms`
- 公式执行：`< 10ms`（100~500公式通常可达）
- 输出写入：`< 5ms`
- 预留抖动：`30ms`

优化点：

- 使用 Jackson `ObjectReader` 复用。
- 避免装箱拆箱（尽量 primitive）。
- 复用对象池（仅在确认 GC 压力高时）。
- 统计 p95/p99 而非只看平均延迟。

## 9. 公式热更新机制

1. 配置中心更新公式版本。
2. 后台异步编译新版本。
3. 编译成功后原子替换执行图（RCU 思路）。
4. 失败回滚旧版本。

这样新增“最近100秒极差”等计算不需要重启服务。

## 10. 最小可行实现（MVP）顺序

1. 支持 `max_all / avg_win / range_win` 三个函数。
2. 先做单分片单线程，验证 50ms。
3. 增加公式热更新。
4. 增加分片并行与监控看板。

## 11. 监控与验收

必须埋点：

- 每周期总耗时、公式执行耗时、JSON解析耗时。
- 每个公式算子耗时 TopN。
- JVM GC 停顿、堆使用。
- 输入乱序/延迟数据比例。

验收标准示例：

- 负载：20 条/秒（50ms 周期）
- 连续运行 24h
- `p99` 周期耗时 `< 50ms`

## 12. 你这个场景的结论

你的需求非常适合“**配置化公式 + 增量滑窗算子**”方案。

- **可扩展性**：新增计算只改公式。
- **实时性**：`avg/range/max` 都可做到每条数据摊还 `O(1)`。
- **工程可控**：先单分片验证，再水平扩展。

