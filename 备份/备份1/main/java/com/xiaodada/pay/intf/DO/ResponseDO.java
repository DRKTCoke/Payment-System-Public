package com.xiaodada.pay.intf.DO;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/****
 * 所有ajax接口的返回对象
 */
@Setter
@Getter
@ToString
public class ResponseDO {

    private boolean success; //true false
    private String msg;  // success  "失败原因"
    private Object data;

    public ResponseDO() {
    }

    public ResponseDO(boolean success, String msg, Object data) {
        this.success = success;
        this.msg = msg;
        this.data = data;
    }

    public static ResponseDO success(Object data){
        return new ResponseDO(true, "success", data);
    }

    public static ResponseDO fail(String msg){
        return new ResponseDO(false, msg, null);
    }

    public static ResponseDO fail(String msg, Object data){
        return new ResponseDO(false, msg, data);
    }

}
