package com.xiaodada.pay.task;

import com.xiaodada.pay.intf.pay.PayOrderService;

import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Component
@DisallowConcurrentExecution
@Slf4j
public class PayOrderTimeoutCloseJob implements Job {
    @Resource
    private PayOrderService payOrderService;

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        log.info("job start: payOrderTimeoutCloseJob");
        payOrderService.closeTimeoutOrdersWithReconciliation();
        log.info("job end: payOrderTimeoutCloseJob");
    }
}
