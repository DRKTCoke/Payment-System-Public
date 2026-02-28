package com.xiaodada.pay.intf.DO;


import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

@Setter
@Getter
@ToString
public class PayBizInfoDO {

    private int bizOrderId;
    private BigDecimal amount;
    private int userId;
    private Integer status;
}
