# 支付链路四类 ID 对照（payOrderId / orderId / unipayId / engineId）

## 1. 四个 ID 的定义与归属

| 名称 | 在代码中的字段名 | 所属域/表 | 生成时机 | 主要作用 | 是否对外暴露 |
|---|---|---|---|---|---|
| payOrderId | `PayOrder.id`（在请求和页面中通常也叫 `orderId`） | 订单域：`yike_pay_order.id` | 创建支付订单时生成 | 代表一次业务订单在支付中心的主单号 | 通常对业务方返回 |
| orderId | `PayUnipay.orderId` / `PayEngine.orderId` / `PayChannelAudit.orderId` | 跨域透传字段 | 从订单域下发 | 作为链路关联字段，指向 `payOrderId` | 内外部都可见 |
| unipayId | `PayUnipay.id`（自增） | 统一支付域：`yike_pay_unipay.id` | Unipay 记录插入时生成 | 代表一次统一支付意图（可按渠道/方式拆分） | 一般内部使用 |
| engineId | `PayEngine.id`（主指令 id） | 指令域：`yike_pay_engine.id` | Engine 主指令插入时生成 | 代表一次支付执行编排实例，渠道回调据此回推 | 一般内部使用 |

> 关键关系：`orderId == payOrderId`（语义同一，处于不同对象中），而 `unipayId` 与 `engineId` 都是各自域内自增主键。

---

## 2. 典型调用链路（谁产生谁、谁关联谁）

1. 订单域创建订单，得到 `payOrderId`（接口返回给前端）。
2. 前端发起 `/pay/unipay/ajax/toPay` 时传 `orderId=payOrderId` + 渠道/方式。
3. 统一支付域按“用户+订单+渠道+方式+未支付+时间窗”复用或新建 `PayUnipay`，得到 `unipayId`。
4. 统一支付域调用指令域，把 `unipayId` 放入请求。
5. 指令域复用或新建主指令，得到 `engineId`（`PayEngine.id`）。
6. 指令域调用渠道域时，把 `engineId` 写入 `PayChannelAudit.engineId`。
7. 渠道异步回调时，先通过 `tradeNo` 找到 Out 审计，再拿到 `engineId` 回推指令域。
8. 指令域再回推统一支付域（`unipayId`），统一支付域再回推订单域（`orderId/payOrderId`）。

---

## 3. 时序图（Mermaid）

```mermaid
sequenceDiagram
    participant FE as 前端/收银台
    participant O as 订单域(PayOrder)
    participant U as 统一支付域(Unipay)
    participant E as 指令域(Engine)
    participant C as 渠道域(Channel)
    participant TP as 第三方支付(支付宝/微信)

    FE->>O: 创建支付订单
    O-->>FE: 返回 payOrderId

    FE->>U: toPay(orderId=payOrderId, payChannel, payMethod)
    Note over U: 复用或新建 yike_pay_unipay
    U-->>U: 生成/确定 unipayId

    U->>E: toPay(orderId, unipayId, payChannel, payMethod)
    Note over E: 复用或新建主指令
    E-->>E: 生成/确定 engineId

    E->>C: toPay(orderId, engineId, payChannel, payMethod)
    C->>TP: 发起三方支付
    TP-->>C: 异步通知(out_trade_no)

    C-->>C: 通过 tradeNo 找 Out 审计拿到 engineId
    C->>E: callback(engineId)
    E->>U: callback(unipayId)
    U->>O: callback(orderId=payOrderId)
    O-->>FE: 支付结果可查询/展示
```

---

## 4. 快速判断口诀

- 看“业务订单”用 `payOrderId/orderId`。
- 看“统一支付实例”用 `unipayId`。
- 看“指令执行实例”用 `engineId`。
- 渠道回调定位优先依赖 `tradeNo -> engineId`，再逐级回推到 `unipayId -> orderId`。
