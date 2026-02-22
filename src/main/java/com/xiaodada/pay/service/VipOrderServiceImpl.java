package com.xiaodada.pay.service;



import com.xiaodada.pay.intf.UserService;
import com.xiaodada.pay.intf.VipOrderService;
import com.xiaodada.pay.intf.entity.User;
import com.xiaodada.pay.intf.entity.VipOrder;
import com.xiaodada.pay.intf.mapper.UserMapper;
import com.xiaodada.pay.intf.mapper.VipOrderMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Service
public class VipOrderServiceImpl implements VipOrderService {

    @Resource
    private VipOrderMapper vipOrderMapper;


    @Override
    public VipOrder loadById(int id) {
        return vipOrderMapper.loadById(id);
    }

    @Override
    public int insert(VipOrder vipOrder) {
        return vipOrderMapper.insert(vipOrder);
    }

    @Override
    public int update(VipOrder vipOrder) {
        return vipOrderMapper.update(vipOrder);
    }

    @Override
    public java.util.List<VipOrder> listByUserId(int userId) {
        return vipOrderMapper.listByUserId(userId);
    }
}
