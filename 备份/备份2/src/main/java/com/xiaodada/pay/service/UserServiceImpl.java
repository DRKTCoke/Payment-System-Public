package com.xiaodada.pay.service;



import com.xiaodada.pay.intf.UserService;
import com.xiaodada.pay.intf.entity.User;
import com.xiaodada.pay.intf.mapper.UserMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Service
public class UserServiceImpl implements UserService {

    @Resource
    private UserMapper userMapper;

    @Override
    public User loadById(int id) {
        return userMapper.loadById(id);
    }

    @Override
    public int insert(User user) {
        return 0;
    }

    @Override
    public int update(User user) {
        return 0;
    }

    @Override
    public User loadByName(String name) {
        return userMapper.loadByUserName(name);
    }


}
