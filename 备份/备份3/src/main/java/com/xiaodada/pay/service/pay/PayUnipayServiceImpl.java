package com.xiaodada.pay.service.pay;


import com.xiaodada.pay.intf.entity.PayUnipay;
import com.xiaodada.pay.intf.mapper.PayUnipayMapper;
import com.xiaodada.pay.intf.pay.PayOrderService;
import com.xiaodada.pay.intf.pay.PayUnipayService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Service
@Slf4j
public class PayUnipayServiceImpl implements PayUnipayService {


    @Resource
    private PayUnipayMapper payUnipayMapper;
    @Resource
    private PayOrderService payOrderService;

    @Override
    public PayUnipay loadById(int id) {
        return payUnipayMapper.loadById(id);
    }

    @Override
    public int insert(PayUnipay payUnipay) {
        return payUnipayMapper.insert(payUnipay);
    }

    @Override
    public int update(PayUnipay payUnipay) {
        return payUnipayMapper.update(payUnipay);
    }




}
