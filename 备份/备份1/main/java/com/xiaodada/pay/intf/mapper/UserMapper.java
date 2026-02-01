package com.xiaodada.pay.intf.mapper;


import com.xiaodada.pay.intf.entity.User;
import org.apache.ibatis.annotations.*;

@Mapper
public interface UserMapper {

    @Select("select * from yike_user_new where id = #{id}")
    User loadById(int id);

    @Insert("insert into yike_user_new(UserName,Password,AddTime, UpdateTime) values( #{userName},#{password},now(), now() )")
    @Options(useGeneratedKeys = true, keyColumn = "id", keyProperty = "id")
    int insert(User user);

    @Update( "update yike_user_new set Status = #{status}, UpdateTime=now() where id = #{id}" )
    int update(User user);

    @Select("select * from yike_user_new where UserName = #{name} and status != 0")
    User loadByUserName(String name);

}
