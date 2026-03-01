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

    @Update("update yike_pay_unipay set Status = #{status}, UpdateTime=now() where id = #{id} and Status = 0")
    public int updateStatusIfNotPay(PayUnipay unipay);

    @Select("select * from yike_pay_unipay where Status = #{status} and UpdateTime between #{start} and #{end}")
    @ResultType(PayUnipay.class)
    public java.util.List<PayUnipay> listByStatusAndUpdateTime(@Param("status") int status,
                                                               @Param("start") java.util.Date start,
                                                               @Param("end") java.util.Date end);

    @Select("select * from yike_pay_unipay where UserId=#{userId} and OrderId=#{orderId} and PayChannel=#{payChannel} and PayMethod=#{payMethod} and Status=0 order by id desc limit 1")
    PayUnipay loadLatestNotPay(@Param("userId") int userId,
                               @Param("orderId") int orderId,
                               @Param("payChannel") int payChannel,
                               @Param("payMethod") int payMethod);

    @Select("select * from yike_pay_unipay where UserId=#{userId} and OrderId=#{orderId} and PayChannel=#{payChannel} and PayMethod=#{payMethod} and Status=#{status} order by id desc limit 1")
    PayUnipay loadLatestByStatus(@Param("userId") int userId,
                                 @Param("orderId") int orderId,
                                 @Param("payChannel") int payChannel,
                                 @Param("payMethod") int payMethod,
                                 @Param("status") int status);


}
