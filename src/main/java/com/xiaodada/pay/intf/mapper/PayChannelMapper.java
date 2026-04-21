package com.xiaodada.pay.intf.mapper;

import com.xiaodada.pay.intf.entity.PayChannelAudit;
import org.apache.ibatis.annotations.*;

@Mapper
public interface PayChannelMapper {

    @Select("select * from yike_pay_channel_audit where id=#{id}")
    PayChannelAudit loadById(int id);

    @Insert(" insert into yike_pay_channel_audit(\n" +
            "\t\tid,UserId,OrderId,EngineId,PayChannel,PayMethod,PayAmount,Status,TradeNo,OutTradeNo,Source,Msg,AddTime,UpdateTime,UserIp,PartnerId\n" +
            "\t\t)values(\n" +
            "\t\tnull,#{userId},#{orderId},#{engineId},#{payChannel},\n" +
            "\t\t#{payMethod},#{payAmount},#{status},#{tradeNo},\n" +
            "\t\t#{outTradeNo},#{source},#{msg},now(),now(),#{userIp:VARCHAR},\n" +
            "\t\t#{partnerId})")
    @Options(useGeneratedKeys = true, keyColumn = "id", keyProperty = "id")
    int insert(PayChannelAudit channelPay);

    @Select("select * from yike_pay_channel_audit where TradeNo=#{tradeNo} and Source = #{source}")
    PayChannelAudit loadByTradeNoAndSource(@Param("tradeNo") String tradeNo, @Param("source") int source);

    @Select("select * from yike_pay_channel_audit where UserId=#{userId} and OrderId=#{orderId} and PayChannel=#{payChannel} and PayMethod=#{payMethod} and Source=#{source} order by id desc limit 1")
    PayChannelAudit loadLatestOutByOrderChannelMethod(@Param("userId") int userId,
                                                      @Param("orderId") int orderId,
                                                      @Param("payChannel") int payChannel,
                                                      @Param("payMethod") int payMethod,
                                                      @Param("source") int source);

    @Select("select * from yike_pay_channel_audit where OrderId=#{orderId} and Source=#{source} order by AddTime desc, id desc limit 1")
    PayChannelAudit loadLatestByOrderAndSource(@Param("orderId") int orderId,
                                               @Param("source") int source);

    @Select("select * from yike_pay_channel_audit where OrderId=#{orderId} and Source=#{source} order by AddTime desc, id desc")
    java.util.List<PayChannelAudit> listByOrderAndSource(@Param("orderId") int orderId,
                                                         @Param("source") int source);

    @Select("select out_audit.* from yike_pay_channel_audit out_audit " +
            "join yike_pay_channel_audit async_audit on out_audit.TradeNo = async_audit.TradeNo " +
            "where out_audit.OrderId=#{orderId} and out_audit.Source=#{outSource} and async_audit.Source=#{asyncSource} " +
            "order by async_audit.id desc limit 1")
    PayChannelAudit loadLatestSuccessOutByOrderId(@Param("orderId") int orderId,
                                                  @Param("outSource") int outSource,
                                                  @Param("asyncSource") int asyncSource);

    @Select("select * from yike_pay_channel_audit where EngineId=#{engineId} and OrderId=#{orderId} and PayChannel=#{payChannel} and PayMethod=#{payMethod} and Source=#{source} order by id desc limit 1")
    PayChannelAudit loadAsyncInByEngineOrderChannelMethod(@Param("engineId") int engineId,
                                                          @Param("orderId") int orderId,
                                                          @Param("payChannel") int payChannel,
                                                          @Param("payMethod") int payMethod,
                                                          @Param("source") int source);

    @Select("select * from yike_pay_channel_audit where Source = #{source} and UpdateTime between #{start} and #{end}")
    @ResultType(PayChannelAudit.class)
    java.util.List<PayChannelAudit> listBySourceAndUpdateTime(@Param("source") int source,
                                                              @Param("start") java.util.Date start,
                                                              @Param("end") java.util.Date end);

    @Select("select count(1) > 0 from yike_pay_channel_audit out_audit " +
            "join yike_pay_channel_audit async_audit on out_audit.TradeNo = async_audit.TradeNo " +
            "where out_audit.OrderId=#{orderId} and out_audit.Source=#{outSource} and async_audit.Source=#{asyncSource}")
    boolean existsAsyncSuccessEvidenceByOrderId(@Param("orderId") int orderId,
                                                @Param("outSource") int outSource,
                                                @Param("asyncSource") int asyncSource);

}
