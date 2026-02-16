package com.xiaodada.pay.config;

import com.xiaodada.pay.task.PayChannelToEngineCompensationJob;
import com.xiaodada.pay.task.PayEngineToUnipayCompensationJob;
import com.xiaodada.pay.task.PayUnipayToOrderCompensationJob;
import org.quartz.JobDetail;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.spi.JobFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;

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
    public SchedulerFactoryBean schedulerFactoryBean(
            JobFactory jobFactory,
            JobDetail payChannelToEngineJobDetail,
            JobDetail payEngineToUnipayJobDetail,
            JobDetail payUnipayToOrderJobDetail,
            Trigger payChannelToEngineTrigger,
            Trigger payEngineToUnipayTrigger,
            Trigger payUnipayToOrderTrigger
    ) {
        SchedulerFactoryBean factory = new SchedulerFactoryBean();
        factory.setJobFactory(jobFactory);

        // 关键1：注册 job
        factory.setJobDetails(
                payChannelToEngineJobDetail,
                payEngineToUnipayJobDetail,
                payUnipayToOrderJobDetail
        );

        // 关键2：注册 trigger
        factory.setTriggers(
                payChannelToEngineTrigger,
                payEngineToUnipayTrigger,
                payUnipayToOrderTrigger
        );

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
                .withSchedule(SimpleScheduleBuilder.simpleSchedule().withIntervalInMinutes(1).repeatForever())
                .build();
    }
}
