-- 业务端回调通知记录表（与内部域补偿任务解耦）
CREATE TABLE IF NOT EXISTS `yike_pay_biz_notify` (
  `id` int NOT NULL AUTO_INCREMENT,
  `PayOrderId` int NOT NULL COMMENT '支付订单ID',
  `BizId` int NOT NULL COMMENT '业务类型ID',
  `BizOrderId` int NOT NULL COMMENT '业务订单ID',
  `UserId` int NOT NULL COMMENT '用户ID',
  `Amount` varchar(32) NOT NULL COMMENT '回调金额(字符串保存，避免精度序列化差异)',
  `CallbackUrl` varchar(256) NOT NULL COMMENT '业务回调地址',
  `Status` int NOT NULL COMMENT '业务通知状态值，如支付成功/已关闭',
  `NotifyStatus` tinyint NOT NULL DEFAULT 0 COMMENT '0-待通知 1-成功 2-重试中 3-最终失败',
  `NotifyCount` tinyint NOT NULL DEFAULT 0 COMMENT '已通知次数',
  `NextNotifyTime` datetime DEFAULT NULL COMMENT '下次通知时间',
  `LastResponse` varchar(1024) DEFAULT NULL COMMENT '最近一次回调响应',
  `AddTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `UpdateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pay_order_id` (`PayOrderId`),
  KEY `idx_status_next_time` (`NotifyStatus`,`NextNotifyTime`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='业务端回调重试记录';
