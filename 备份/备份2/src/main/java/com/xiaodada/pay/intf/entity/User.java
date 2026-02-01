package com.xiaodada.pay.intf.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

@Setter
@Getter
@ToString
public class User {

    private int id;
    private String userName;
    private String password;
    private int status;
    private int gender;
    private Date addTime;
    private Date updateTime;

}
