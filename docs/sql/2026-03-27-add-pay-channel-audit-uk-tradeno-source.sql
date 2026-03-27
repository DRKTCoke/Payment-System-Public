-- 防止并发补偿/回调导致同一 tradeNo + source 重复落库
ALTER TABLE yike_pay_channel_audit
ADD UNIQUE KEY uk_trade_source (TradeNo, Source);
