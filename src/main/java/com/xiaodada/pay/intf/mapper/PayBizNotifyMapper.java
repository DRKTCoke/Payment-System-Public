package com.xiaodada.pay.intf.mapper;

import com.xiaodada.pay.intf.entity.PayBizNotify;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Date;
import java.util.List;

@Mapper
public interface PayBizNotifyMapper {

    @Select("select * from yike_pay_biz_notify where PayOrderId = #{payOrderId} limit 1")
    PayBizNotify loadByPayOrderId(int payOrderId);

    @Insert("insert into yike_pay_biz_notify(PayOrderId,BizId,BizOrderId,UserId,Amount,CallbackUrl,Status,NotifyStatus,NotifyCount,NextNotifyTime,LastResponse,AddTime,UpdateTime) " +
            "values(#{payOrderId},#{bizId},#{bizOrderId},#{userId},#{amount},#{callbackUrl},#{status},#{notifyStatus},#{notifyCount},#{nextNotifyTime},#{lastResponse},now(),now())")
    @Options(useGeneratedKeys = true, keyColumn = "id", keyProperty = "id")
    int insert(PayBizNotify notify);

    @Select("select * from yike_pay_biz_notify where NotifyStatus in (0,2) and NextNotifyTime <= now() order by id asc limit #{limit}")
    List<PayBizNotify> listDue(@Param("limit") int limit);

    @Update("update yike_pay_biz_notify set NotifyStatus=#{notifyStatus}, NotifyCount=#{notifyCount}, NextNotifyTime=#{nextNotifyTime}, LastResponse=#{lastResponse}, UpdateTime=now() where id=#{id}")
    int updateNotify(@Param("id") int id,
                     @Param("notifyStatus") int notifyStatus,
                     @Param("notifyCount") int notifyCount,
                     @Param("nextNotifyTime") Date nextNotifyTime,
                     @Param("lastResponse") String lastResponse);
}
