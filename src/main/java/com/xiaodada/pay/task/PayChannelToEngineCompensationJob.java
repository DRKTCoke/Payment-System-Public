package com.xiaodada.pay.task;

import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Component
@DisallowConcurrentExecution
public class PayChannelToEngineCompensationJob implements Job {
    @Resource
    private PayCompensationService payCompensationService;

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        payCompensationService.compensateChannelToEngine();
    }
}
