package com.xiaodada.pay.service.pay;


import com.xiaodada.pay.intf.entity.PayOrder;
import com.xiaodada.pay.intf.enums.BizEnum;
import com.xiaodada.pay.intf.mapper.PayOrderMapper;
import com.xiaodada.pay.intf.pay.PayOrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class PayOrderServiceImpl implements PayOrderService {

    @Resource
    private PayOrderMapper payOrderMapper;

    @Override
    public PayOrder loadById(int id) {
        return payOrderMapper.loadById(id);
    }

    @Override
    public int insert(PayOrder order) {
        return payOrderMapper.insert(order);
    }

    @Override
    public int update(PayOrder order) {
        return payOrderMapper.update(order);
    }

    @Override
    public PayOrder loadByBizIdAndBizOrderId(BizEnum bizEnum, int bizOrderId) {
        return payOrderMapper.loadByBizIdAndBizOrderId(bizEnum.getId(), bizOrderId);
    }


}
