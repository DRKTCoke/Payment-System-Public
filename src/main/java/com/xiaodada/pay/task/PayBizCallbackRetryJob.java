package com.xiaodada.pay.task;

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
public class PayBizCallbackRetryJob implements Job {

    @Resource
    private PayBizCallbackRetryService payBizCallbackRetryService;

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        log.info("job start: payBizCallbackRetryJob");
        payBizCallbackRetryService.retryDueCallbacks();
        log.info("job end: payBizCallbackRetryJob");
    }
}
