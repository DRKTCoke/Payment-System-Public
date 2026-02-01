package com.xiaodada.pay.intf.mapper;


import com.xiaodada.pay.intf.entity.PayOrder;
import org.apache.ibatis.annotations.*;

@Mapper
public interface PayOrderMapper {

    @Select("select * from yike_pay_order where id=#{id}")
    public PayOrder loadById(int id);

    @Insert("insert into yike_pay_order(UserId,BizOrderId,BizId,Amount,Status,PlatformId,CallbackUrl,ReturnUrl,AddTime,UpdateTime,UserIp,Title,Msg) values(#{userId},#{bizOrderId},#{bizId},\n" +
            "#{amount},#{status},#{platformId},#{callbackUrl},\n" +
            "#{returnUrl},now(),now(),#{userIp},#{title},#{msg})")

    @Options(useGeneratedKeys = true, keyColumn = "id", keyProperty = "id")
    int insert(PayOrder order);

    @Update( "update yike_pay_order set Amount = #{amount}, Status = #{status}, UpdateTime=now() where id = #{id}" )
     int update(PayOrder order);

    @Select("SELECT * FROM yike_pay_order WHERE BizId = #{bizId} AND BizOrderId = #{bizOrderId} LIMIT 1")
    PayOrder getByBizIdAndBizOrderId(@Param("bizId") int bizId, @Param("bizOrderId") int bizOrderId);


}
