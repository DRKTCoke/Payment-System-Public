package com.xiaodada.pay.intf.DO;


import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Setter
@Getter
@ToString
public class PayCallbackDO {

    private int orderId;
    private int keyId; //unipayID, enginId
    private boolean isPayed;
    private int notifyChannel;
    private int notifyMethod;
}
