package com.xiaodada.pay.intf.mapper;


import com.xiaodada.pay.intf.entity.PayOrder;
import org.apache.ibatis.annotations.*;

@Mapper
public interface PayOrderMapper {

    @Select("select * from yike_pay_order where id=#{id}")
    public PayOrder loadById(int id);

    @Select("select id from yike_pay_order where id=#{id} for update")
    Integer lockIdForUpdate(int id);

    @Insert("insert into yike_pay_order(UserId,BizOrderId,BizId,Amount,Status,PlatformId,CallbackUrl,ReturnUrl,AddTime,UpdateTime,UserIp,Title,Msg) values(#{userId},#{bizOrderId},#{bizId},\n" +
            "#{amount},#{status},#{platformId},#{callbackUrl},\n" +
            "#{returnUrl},now(),now(),#{userIp},#{title},#{msg})")
    @Options(useGeneratedKeys = true, keyColumn = "id", keyProperty = "id")
    int insert(PayOrder order);

    @Update( "update yike_pay_order set Amount = #{amount}, Status = #{status}, UpdateTime=now() where id = #{id}" )
     int update(PayOrder order);

    @Update("update yike_pay_order set Status = #{status}, UpdateTime=now() where id = #{id} and Status = 0")
    int updateStatusIfNotPay(PayOrder order);

    @Select("select * from yike_pay_order where Status = 0 and AddTime between #{start} and #{end} order by id asc limit #{limit}")
    java.util.List<PayOrder> listTimeoutNotPayOrders(@Param("start") java.util.Date start,
                                                     @Param("end") java.util.Date end,
                                                     @Param("limit") int limit);

    @Update("update yike_pay_order set Status = #{targetStatus}, UpdateTime=now() where id = #{id} and Status = #{expectedStatus}")
    int updateStatusIfCurrent(@Param("id") int id,
                              @Param("expectedStatus") int expectedStatus,
                              @Param("targetStatus") int targetStatus);

    @Update("update yike_pay_order set SuccessTradeNo = #{successTradeNo}, SuccessNotifyChannel = #{successNotifyChannel}, UpdateTime=now() where id = #{id}")
    int updateSuccessMeta(@Param("id") int id,
                          @Param("successTradeNo") String successTradeNo,
                          @Param("successNotifyChannel") Integer successNotifyChannel);


    @Select("select * from yike_pay_order where BizId=#{bizId} and BizOrderId=#{bizOrderId} order by id desc limit 1")
    PayOrder loadByBizIdAndBizOrderId(@Param("bizId") int bizId, @Param("bizOrderId")int bizOrderId);



}
