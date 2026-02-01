package com.xiaodada.pay.intf.mapper;


import com.xiaodada.pay.intf.entity.PayUnipay;
import org.apache.ibatis.annotations.*;

@Mapper
public interface PayUnipayMapper {

    @Select("select * from yike_pay_unipay where id=#{id}")
    public PayUnipay loadById(int id);

    @Insert("insert into yike_pay_unipay(UserId,OrderId,Amount,CouponId,PayChannel, PayMethod,AddTime,UpdateTime) values(#{userId},#{orderId},#{amount},#{couponId},#{payChannel},#{payMethod},now(),now())")
    @Options(useGeneratedKeys = true, keyColumn = "id", keyProperty = "id")
    public int insert(PayUnipay payUnipay);

    @Update( "update yike_pay_unipay set  Status = #{status}, UpdateTime=now() where id = #{id}" )
    public int update(PayUnipay unipay);


}
