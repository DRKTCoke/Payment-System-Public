package com.xiaodada.pay.config;

import com.xiaodada.pay.task.PayChannelToEngineCompensationJob;
import com.xiaodada.pay.task.PayBizCallbackRetryJob;
import com.xiaodada.pay.task.PayEngineToUnipayCompensationJob;
import com.xiaodada.pay.task.PayUnipayToOrderCompensationJob;
import com.xiaodada.pay.task.PayOrderTimeoutCloseJob;
import org.quartz.JobDetail;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.spi.JobFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;

import java.util.Date;

import static org.quartz.JobBuilder.newJob;

@Configuration
public class QuartzConfig {
    @Bean
    public JobFactory jobFactory(ApplicationContext applicationContext) {
        AutowiringSpringBeanJobFactory jobFactory = new AutowiringSpringBeanJobFactory();
        jobFactory.setApplicationContext(applicationContext);
        return jobFactory;
    }

    @Bean
    public SchedulerFactoryBean schedulerFactoryBean(JobFactory jobFactory,
                                                     JobDetail[] jobDetails,
                                                     Trigger[] triggers) {
        SchedulerFactoryBean factory = new SchedulerFactoryBean();
        factory.setJobFactory(jobFactory);
        factory.setJobDetails(jobDetails);
        factory.setTriggers(triggers);
        factory.setOverwriteExistingJobs(true);
        factory.setAutoStartup(true);
        return factory;
    }


    @Bean
    public JobDetail payChannelToEngineJobDetail() {
        return newJob(PayChannelToEngineCompensationJob.class)
                .withIdentity("payChannelToEngineCompensationJob")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger payChannelToEngineTrigger(JobDetail payChannelToEngineJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(payChannelToEngineJobDetail)
                .withIdentity("payChannelToEngineCompensationTrigger")
                .startAt(futureSeconds(0))
                .withSchedule(SimpleScheduleBuilder.simpleSchedule().withIntervalInMinutes(1).repeatForever())
                .build();
    }


    @Bean
    public JobDetail payOrderTimeoutCloseJobDetail() {
        return newJob(PayOrderTimeoutCloseJob.class)
                .withIdentity("payOrderTimeoutCloseJob")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger payOrderTimeoutCloseTrigger(JobDetail payOrderTimeoutCloseJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(payOrderTimeoutCloseJobDetail)
                .withIdentity("payOrderTimeoutCloseTrigger")
                .startAt(futureSeconds(10))
                .withSchedule(SimpleScheduleBuilder.simpleSchedule().withIntervalInMinutes(1).repeatForever())
                .build();
    }

    @Bean
    public JobDetail payEngineToUnipayJobDetail() {
        return newJob(PayEngineToUnipayCompensationJob.class)
                .withIdentity("payEngineToUnipayCompensationJob")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger payEngineToUnipayTrigger(JobDetail payEngineToUnipayJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(payEngineToUnipayJobDetail)
                .withIdentity("payEngineToUnipayCompensationTrigger")
                .startAt(futureSeconds(20))
                .withSchedule(SimpleScheduleBuilder.simpleSchedule().withIntervalInMinutes(1).repeatForever())
                .build();
    }

    @Bean
    public JobDetail payUnipayToOrderJobDetail() {
        return newJob(PayUnipayToOrderCompensationJob.class)
                .withIdentity("payUnipayToOrderCompensationJob")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger payUnipayToOrderTrigger(JobDetail payUnipayToOrderJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(payUnipayToOrderJobDetail)
                .withIdentity("payUnipayToOrderCompensationTrigger")
                .startAt(futureSeconds(40))
                .withSchedule(SimpleScheduleBuilder.simpleSchedule().withIntervalInMinutes(1).repeatForever())
                .build();
    }

    @Bean
    public JobDetail payBizCallbackRetryJobDetail() {
        return newJob(PayBizCallbackRetryJob.class)
                .withIdentity("payBizCallbackRetryJob")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger payBizCallbackRetryTrigger(JobDetail payBizCallbackRetryJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(payBizCallbackRetryJobDetail)
                .withIdentity("payBizCallbackRetryTrigger")
                .startAt(futureSeconds(50))
                .withSchedule(SimpleScheduleBuilder.simpleSchedule().withIntervalInMinutes(1).repeatForever())
                .build();
    }

    private Date futureSeconds(int seconds) {
        return new Date(System.currentTimeMillis() + seconds * 1000L);
    }
}
