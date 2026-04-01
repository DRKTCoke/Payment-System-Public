# 业务回调 ACK 协议与通知状态机（v1）

## 1. 背景
支付中心在订单支付成功后，会同步回调业务端；若失败则进入 Quartz 保底重试（1m/3m/5m）。
考虑业务端可能宕机、超时、返回非标准内容，需定义统一 ACK 识别规则并沉淀状态机。

## 2. 标准 ACK 协议
支付中心支持以下 ACK 成功判定（兼容旧协议）：

1. 纯文本 `true`（兼容历史）
2. JSON 且 `success=true`
3. JSON 且 `ack` 为 `SUCCESS/OK/true`
4. JSON 且 `code` 为 `0/SUCCESS`

示例：

```json
{"success":true,"msg":"ok","data":{"ack":"SUCCESS"}}
```

业务端建议逐步统一返回：

```json
{"success":true,"msg":"success","data":{"ack":"SUCCESS","bizOrderId":12345}}
```

## 3. 通知状态机
通知表 `yike_pay_biz_notify.NotifyStatus`：

- `0` 待通知：同步回调失败，等待重试
- `1` 成功：同步成功或重试成功
- `2` 重试中：一次失败后仍可重试
- `3` 最终失败：达到最大重试次数仍失败

### 3.1 初始化
- 所有已支付订单都落通知表（按 `PayOrderId` 幂等唯一）。
- 同步成功：`status=1, notifyCount=1, nextNotifyTime=null`
- 同步失败：`status=0, notifyCount=0, nextNotifyTime=now+1m`

### 3.2 重试推进
- Quartz 每分钟扫描 `status in (0,2) and nextNotifyTime <= now()`
- 成功 ACK：`status=1`
- 失败且未到上限：`status=2`，下次按 3m / 5m
- 失败且达上限：`status=3`

## 4. 升级建议（后续）
1. ACK 增加签名、时间戳、防重放字段。
2. 明确 `code` 语义（可重试 vs 不可重试）。
3. 在通知表中增加 `lastHttpStatus`、`errorType`、`traceId` 便于排障。
