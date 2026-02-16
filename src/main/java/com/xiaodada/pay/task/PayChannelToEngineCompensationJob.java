package com.xiaodada.pay.task;

import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Component
@DisallowConcurrentExecution
@Slf4j
public class PayChannelToEngineCompensationJob implements Job {
    @Resource
    private PayCompensationService payCompensationService;

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        log.info("job start: payChannelToEngineCompensationJob");
        payCompensationService.compensateChannelToEngine();
        log.info("job end: payChannelToEngineCompensationJob");
    }
}
