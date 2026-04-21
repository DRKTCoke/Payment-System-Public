-- 订单域记录最终保留的赢家成功事实（当前阶段先使用我方 tradeNo 作为锚点）
ALTER TABLE yike_pay_order
ADD COLUMN `SuccessTradeNo` varchar(32) DEFAULT NULL COMMENT '订单最终确认成功所保留的渠道成功事实 tradeNo',
ADD COLUMN `SuccessNotifyChannel` tinyint DEFAULT NULL COMMENT '订单最终确认成功所保留的渠道类型(辅助字段)';


-- 统一退款/异常处置总表：
-- 当前优先服务“重复支付候选 -> 待退款/退款中/退款成功/退款失败/忽略”流程，
-- 后续也可复用为正常退款主表，通过 RefundType 区分退款类型。
CREATE TABLE IF NOT EXISTS `yike_pay_refund` (
  `id` int NOT NULL AUTO_INCREMENT,
  `PayOrderId` int NOT NULL COMMENT '支付订单ID',
  `TradeNo` varchar(32) NOT NULL COMMENT '我方渠道交易流水号，对应 yike_pay_channel_audit.TradeNo',
  `OutTradeNo` varchar(32) DEFAULT NULL COMMENT '三方渠道交易流水号，对应 yike_pay_channel_audit.OutTradeNo',
  `EngineId` int DEFAULT NULL COMMENT '关联的引擎ID',
  `UnipayId` int DEFAULT NULL COMMENT '关联的统一支付ID',
  `PayChannel` tinyint NOT NULL COMMENT '支付渠道',
  `PayMethod` tinyint NOT NULL COMMENT '支付方式',
  `PayAmount` decimal(10,2) NOT NULL COMMENT '退款对应的支付金额',
  `RefundType` tinyint NOT NULL COMMENT '1-正常退款 2-重复支付退款',
  `Status` tinyint NOT NULL DEFAULT 0 COMMENT '0-INIT 1-WAIT_REFUND 2-REFUNDING 3-REFUND_SUCCESS 4-REFUND_FAIL 5-IGNORED',
  `Reason` varchar(128) DEFAULT NULL COMMENT '触发原因/判定原因',
  `RetryCount` tinyint NOT NULL DEFAULT 0 COMMENT '退款重试次数',
  `LastResponse` varchar(1024) DEFAULT NULL COMMENT '最近一次退款响应',
  `Operator` varchar(32) DEFAULT NULL COMMENT '操作人/系统标识',
  `AddTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `UpdateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_trade_no_refund_type` (`TradeNo`,`RefundType`),
  KEY `idx_pay_order_id` (`PayOrderId`),
  KEY `idx_status_update_time` (`Status`,`UpdateTime`),
  KEY `idx_channel_method` (`PayChannel`,`PayMethod`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一退款与重复支付处置总表';
