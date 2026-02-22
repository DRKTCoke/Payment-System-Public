package com.xiaodada.pay.intf.mapper;


import com.xiaodada.pay.intf.entity.VipOrder;
import org.apache.ibatis.annotations.*;

@Mapper
public interface VipOrderMapper {

    @Select("select * from yike_vip_order where id = #{id}")
    VipOrder loadById(int id);


    @Insert("insert into yike_vip_order(UserId,Status,Amount,AddTime, UpdateTime) values(#{userId},#{status},#{amount},now(),now())")
    @Options(useGeneratedKeys = true, keyColumn = "id", keyProperty = "id")
    int insert(VipOrder order);

    @Update( "update  yike_vip_order set Amount = #{amount}, Status = #{status}, UpdateTime=now() where id = #{id}" )
    int update(VipOrder order);

    @Select("select * from yike_vip_order where UserId = #{userId} order by id desc")
    java.util.List<VipOrder> listByUserId(@Param("userId") int userId);


}
