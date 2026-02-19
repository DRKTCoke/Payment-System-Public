# 支付中心架构审查与“支付中台”改造评估

## 1. 结论（先说结论）

**可以重构成“独立部署的支付中台”**，但需要从“站内页面支付 + 单体内同步串联”升级为“API-first + 事件驱动 + 多终端接入能力”。

当前代码已经具备四域雏形（订单域、统一支付域、指令域、渠道域）与状态推进链路（Order -> Unipay -> Engine -> Channel -> 回调反推），说明方向是对的；但目前还不是中台化可复用架构，主要受限于：

- 对外接口仍偏页面化、会话化（依赖登录态和 Freemarker 收银台）。
- 域间调用大量 `127.0.0.1:8080` 硬编码 HTTP 串联，不适合独立服务化。
- 平台模型只覆盖 PC/M/IOS，未抽象 APP/小程序/桌面应用/PC 网站的统一接入协议。
- 渠道能力不足（仅支付宝 page pay较完整，微信策略是空实现）。
- 缺少中台必备能力：商户隔离、多应用管理、统一签名鉴权、幂等协议、异步事件总线、对账清结算等。

---

## 2. 当前总体架构速览

### 2.1 域模型与主链路

系统主链路是：

1. 订单域创建支付订单（`/pay/order/create`）
2. 统一支付域选择渠道并发起支付（`/pay/unipay/ajax/toPay`）
3. 指令域拆分总指令/子指令并转发到渠道域（`/pay/engine/ajax/toPay`）
4. 渠道域调用第三方（如支付宝）
5. 渠道异步回调后逐级回推：Engine -> Unipay -> Order

这一链路在代码中是可闭环的，是可重构基础。

### 2.2 “四域”边界现状

- **订单域**：`PayOrder` + `PayOrderService`，负责业务单据与支付单映射、状态终态落库。
- **统一支付域**：`PayUnipay`，负责用户支付意图、支付方式选择、参数校验。
- **指令域**：`PayEngine`，负责主/子指令编排（券/余额/三方）。
- **渠道域**：`PayChannelAudit` + `PayStrategy`，负责渠道请求与回调审计。

边界是“逻辑上存在”，但“部署与调用上强耦合”。

---

## 3. 四个业务域重点审查

## 3.1 订单域（Order Domain）

### 优点

- 有业务订单映射（`bizId + bizOrderId`）与幂等复用思路。
- 通过 `updateStatusIfNotPay` 做了乐观幂等，避免重复推进。

### 问题

- 回调业务系统地址拼接为 `http://127.0.0.1:8080 + callbackUrl`，这使支付中心无法独立部署到别的网络环境。
- 参数校验不足：缺少签名、时戳、防重放、金额冻结快照等中台级校验。
- 订单域是“支付单域”，还缺少“商户侧订单上下文”模型（merchantId/appId/outOrderNo）。

### 改造建议

- 将 `bizId/bizOrderId` 升级为：`merchantId + appId + merchantOrderNo`。
- 新增 `merchantNotifyUrl` 白名单和签名校验，不再拼接 localhost。
- 将订单终态变更通过事件发布（`PAY_ORDER_PAID`），业务方可订阅/回调二选一。

---

## 3.2 统一支付域（Unipay Domain）

### 优点

- 统一支付单与订单单解耦（`PayUnipay`），方向符合中台模型。
- 对渠道和支付方式做了枚举校验。

### 问题

- 接口依赖站内登录态与页面跳转（`/pay/unipay/{orderId}` -> `cashier.ftl`）。
- `toPay` 之后直接 HTTP 调本机指令域，不具备跨服务治理能力。
- 缺少“统一下单响应协议”：如 `payToken`、`prepayInfo`、`codeUrl`、`formHtml` 的标准化封装。

### 改造建议

- 增加 API-first 能力：
  - `POST /openapi/payments`（创建支付）
  - `GET /openapi/payments/{paymentId}`（查状态）
  - `POST /openapi/payments/{paymentId}/cancel`（撤销）
- 将 `PlatformEnum` 扩展为终端接入模型：APP、小程序、桌面应用、PC网站，并与 `PayMethod` 解耦。
- 引入 `idempotencyKey`（商户请求幂等键）和请求签名（HMAC/RSA）。

---

## 3.3 指令域（Engine Domain）

### 优点

- 主指令+子指令模型具备组合支付扩展能力（券、余额、三方）。
- 有补偿任务链（channel->engine、engine->unipay、unipay->order），抗丢单思路正确。

### 问题

- 指令编排位于 Controller，属于“表现层承载业务”，不利于后续复杂编排。
- 优惠券/余额是占位逻辑，缺失真实账户域/券域集成。
- 状态机较粗粒度，缺少 `CREATED/PROCESSING/SUCCESS/FAIL/CLOSED` 等明确状态。

### 改造建议

- 将编排下沉到 `Application Service + Domain Service`，Controller 仅做协议适配。
- 引入指令状态机与事件表（outbox），保障“本地事务 + 异步投递”一致性。
- 将补偿任务升级为“事件重放 + 定时查漏”，并按商户维度限流。

---

## 3.4 渠道域（Channel Domain）

### 优点

- 使用策略模式（`PayStrategyFactory`）承载渠道差异，方向正确。
- 支付宝回调做了验签、幂等锁、金额校验、重复通知处理，成熟度相对最高。

### 问题

- `PayStrategyFactory` 通过 if/else + BeanName 硬编码，扩展到多渠道会失控。
- 微信策略未实现，渠道覆盖不完整。
- 渠道出入参协议未标准化（目前返回 formHtml 或 null）。

### 改造建议

- 引入“渠道能力注册中心”：`channel + scene + method -> adapter` 自动装配。
- 统一渠道返回结构：`redirectUrl / formHtml / qrCode / appSdkParams`。
- 渠道回调统一入站网关：验签、重放保护、落审计、发布 `CHANNEL_PAY_SUCCEEDED` 事件。

---

## 4. 能否支持 APP / 小程序 / 桌面 / PC 网站统一接入？

**可支持，但需按“接入层协议 + 渠道适配层”双层抽象改造。**

### 4.1 接入层（面向业务方/终端）

统一 OpenAPI，不暴露内部四域：

- 创建支付：返回 `paymentId` + `nextAction`
- `nextAction` 示例：
  - `ALIPAY_FORM`（PC 网站）
  - `WX_JSAPI_PARAMS`（小程序）
  - `APP_SDK_PARAMS`（APP/桌面壳）
  - `QR_CODE_URL`（扫码）

### 4.2 渠道适配层（面向三方支付）

- 每种渠道能力做独立 Adapter：支付宝网页、支付宝APP、微信JSAPI、微信Native等。
- 由路由器根据 `terminal + payChannel + payMethod` 选择适配器。
- 统一回调转事件，不直接跨域同步调用。

---

## 5. 关键改动清单（你最关心“改哪里”）

## 5.1 接口与网关层

1. 新增 `openapi` 控制器（外部商户调用）
2. 请求验签中间件（merchantKey）
3. 幂等拦截器（idempotency-key）
4. 限流/熔断/审计日志

## 5.2 数据模型

1. 订单表新增：`merchant_id, app_id, merchant_order_no, currency`
2. 统一支付表新增：`terminal_type, scene_type, expire_time`
3. 渠道审计表新增：`channel_resp_code, channel_resp_msg, raw_payload`
4. 新增事件表/消息表（outbox）

## 5.3 领域服务

1. `OrderApplicationService`：受理商户下单、验签、幂等
2. `PaymentOrchestrator`：统一支付编排
3. `CommandEngineService`：多指令状态机推进
4. `ChannelGatewayService`：渠道路由 + adapter 调用

## 5.4 域间通信

1. 去掉 Controller 里的 `HttpClientUtils` 本机调用
2. 同进程先改成 Service 调用；跨服务后改 MQ 事件
3. 回调处理改为：`渠道回调 -> 事件 -> 引擎推进 -> 统一支付 -> 订单` 

## 5.5 配置与部署

1. 去掉所有 `127.0.0.1:8080` 依赖
2. 回调 URL、商户配置、渠道密钥改配置中心/数据库化
3. 对接 Redis、MQ、Tracing，支持独立部署与扩缩容

---

## 6. 分阶段重构路线（建议）

### Phase 1（低风险，1~2周）

- 保留单体部署，先做 API-first：新增 OpenAPI 与统一响应模型。
- 把 Controller 业务逻辑下沉到 service。
- 清理硬编码 localhost，改为配置项。

### Phase 2（中风险，2~4周）

- 落地渠道适配器框架 + 多终端 `nextAction`。
- 建 outbox + 事件驱动状态推进。
- 完成微信/支付宝主要场景。

### Phase 3（中高风险，4~8周）

- 按需拆服务（接入网关、支付编排、渠道网关、清结算）。
- 接入监控、对账、风控、灰度发布。

---

## 7. 风险提示

- 当前项目存在明文密钥与本地数据库配置，不适合直接生产化。
- 现有平台/方法枚举不完整，若直接扩展可能引发兼容问题。
- 四域状态推进已可用，但事务边界与消息一致性尚未体系化。

---

## 8. 一句话建议

你们这个项目**不是“推倒重来”型**，而是“有四域雏形、可演进成中台”的项目；优先做 **OpenAPI + 统一编排 + 渠道适配 + 事件化状态推进**，就能支撑 APP / 小程序 / 桌面 / PC 网站统一接入，并支持支付中心独立部署。
