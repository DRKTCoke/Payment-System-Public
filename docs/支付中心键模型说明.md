# 支付中心键模型说明（业务域接入约定）

## 1. 两类键的职责边界

- **业务键（给业务域传递）**：`bizId + bizOrderId`
  - `bizId`：业务线/业务系统标识。
  - `bizOrderId`：业务系统内订单号。
  - 用途：调用统一支付域创建/幂等定位支付单。

- **支付主键（支付域内部使用）**：`payOrderId`（`yike_pay_order.id`）
  - 由支付中心自增生成。
  - 用途：支付页跳转、`payOrder -> payUnipay` 关联、支付域内部流程编排。

## 2. 当前项目中的链路

1. 订单域调用 `/pay/order/create` 时提交 `bizId + bizOrderId`。
2. 支付中心按 `bizId + bizOrderId` 做幂等映射，返回 `payOrderId`。
3. 后续支付流程（如 `/pay/order/{orderId}` -> `/pay/unipay/{orderId}`）使用 `payOrderId` 继续流转。

## 3. 多业务端接入是否会冲突

只要保证“业务键由**业务线ID + 业务单号**组成”，多业务端接入不会因为 `bizOrderId` 相同而冲突。

- 例如：
  - `bizId=1, bizOrderId=1001`
  - `bizId=2, bizOrderId=1001`

这在支付中心中是两笔不同业务上下文的订单映射。

## 4. 接入建议

- 业务端永远不要把 `payOrderId` 当作业务外键保存为核心约束。
- 业务端对账/查询优先使用业务键（`bizId + bizOrderId`）。
- 支付域内部（包括 `payUnipay.orderId`）继续使用支付主键关联，保持领域边界清晰。
