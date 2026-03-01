package com.xiaodada.pay.intf.mapper;


import com.xiaodada.pay.intf.entity.PayEngine;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface PayEngineMapper {

    @Select("select * from yike_pay_engine where id=#{id}")
    public PayEngine loadById(int id);

    @Insert("insert into yike_pay_engine(UserId,OrderId, UnipayId, MainEngineId, EngineType, Amount, `Desc`, Status, AddTime, UpdateTime, UserIp) " +
            "values(#{userId},#{orderId},#{unipayId}, #{mainEngineId},#{engineType},#{amount}," +
            "#{desc}, #{status},now(), now(),#{userIp})" )
    @Options(useGeneratedKeys = true, keyColumn = "id", keyProperty = "id")
    public int insert(PayEngine payEngine);


    @Update( "update  yike_pay_engine set  Status = #{status}, `Desc` =  #{desc} ,  UpdateTime=now() where id = #{id}" )
    public int update(PayEngine engine);

    @Update("update yike_pay_engine set Status = #{status}, `Desc` = #{desc}, UpdateTime=now() where id = #{id} and Status = 0")
    public int updateStatusIfNotPay(PayEngine engine);


    @Select("select * from yike_pay_engine where MainEngineId = #{mainEngineId}")
    public List<PayEngine> getSubEngineList(int mainEngineId);

    @Select("select * from yike_pay_engine where UnipayId = #{unipayId} and EngineType = #{engineType} and Status = #{status} and MainEngineId = 0 order by id desc limit 1")
    PayEngine loadLatestMainByUnipayAndTypeAndStatus(@Param("unipayId") int unipayId,
                                                     @Param("engineType") int engineType,
                                                     @Param("status") int status);

    @Select("select * from yike_pay_engine where OrderId = #{orderId} and UnipayId = #{unipayId} and EngineType = #{engineType} and Status = #{status} and MainEngineId = 0 order by id desc limit 1")
    PayEngine loadLatestMainByOrderUnipayTypeAndStatus(@Param("orderId") int orderId,
                                                        @Param("unipayId") int unipayId,
                                                        @Param("engineType") int engineType,
                                                        @Param("status") int status);

    @Select("select * from yike_pay_engine where EngineType = #{engineType} and Status = #{status} and UpdateTime between #{start} and #{end}")
    @ResultType(PayEngine.class)
    public List<PayEngine> listByTypeStatusAndUpdateTime(@Param("engineType") int engineType,
                                                         @Param("status") int status,
                                                         @Param("start") java.util.Date start,
                                                         @Param("end") java.util.Date end);


}
