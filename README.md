# Realtime Formula Engine (Spring Boot)

一个可配置的实时计算引擎示例（数据源：Kafka）：

- 输入：高频 JSON 数据（50ms 周期）
- 公式：通过 API 配置，不写死在代码中
- 当前支持：`max_all(field)`、`avg_win(field, duration)`、`range_win(field, duration)`

## Run

```bash
mvn spring-boot:run
```

Kafka 参数（环境变量）：

- `KAFKA_BOOTSTRAP_SERVERS`（默认 `localhost:9092`）
- `KAFKA_TOPIC`（默认 `realtime-events`）
- `KAFKA_GROUP_ID`（默认 `realtime-formula-engine`）

## API

### 1) 配置公式（全量替换）

`POST /api/formulas`

```json
[
  {"id":"1","name":"A1_max","expr":"max_all(A1)"},
  {"id":"2","name":"A1_avg_100s","expr":"avg_win(A1, 100s)"},
  {"id":"3","name":"A2_range_100s","expr":"range_win(A2, 100s)"}
]
```

### 2) 发送实时数据并获取计算结果

`POST /api/events`

```json
{
  "timestampMs": 1710000000000,
  "values": {
    "A1": 12.3,
    "A2": 20.1
  }
}
```

返回示例：

```json
{
  "A1_max": 12.3,
  "A1_avg_100s": 12.3,
  "A2_range_100s": 0.0
}
```

### 3) Kafka 输入格式

服务会从 Kafka topic（默认 `realtime-events`）消费消息，消息 JSON 格式如下：

```json
{
  "timestampMs": 1710000000000,
  "values": {
    "A1": 12.3,
    "A2": 20.1
  }
}
```
