package com.xiaodada.pay.intf;


import com.xiaodada.pay.intf.entity.User;

public interface UserService {

    User loadById(int id);

    int insert(User user);

    int update(User user);

    User loadByName(String name);

}
