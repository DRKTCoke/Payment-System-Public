package com.xiaodada.pay.intf.mapper;

import com.xiaodada.pay.intf.entity.PayRefund;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PayRefundMapper {

    @Insert("insert into yike_pay_refund(PayOrderId,TradeNo,OutTradeNo,EngineId,UnipayId,PayChannel,PayMethod,PayAmount,RefundType,Status,Reason,RetryCount,LastResponse,Operator,AddTime,UpdateTime) " +
            "values(#{payOrderId},#{tradeNo},#{outTradeNo},#{engineId},#{unipayId},#{payChannel},#{payMethod},#{payAmount},#{refundType},#{status},#{reason},#{retryCount},#{lastResponse},#{operator},now(),now())")
    @Options(useGeneratedKeys = true, keyColumn = "id", keyProperty = "id")
    int insert(PayRefund payRefund);

    @Select("select * from yike_pay_refund where TradeNo=#{tradeNo} and RefundType=#{refundType} limit 1")
    PayRefund loadByTradeNoAndRefundType(@Param("tradeNo") String tradeNo, @Param("refundType") int refundType);
}
