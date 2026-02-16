package com.xiaodada.pay.config;

import lombok.extern.slf4j.Slf4j;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.impl.matchers.GroupMatcher;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Component
@Slf4j
public class QuartzStartupChecker {

    @Resource
    private Scheduler scheduler;

    @EventListener(ApplicationReadyEvent.class)
    public void checkAndStartIfStandby() {
        try {
            if (scheduler.isInStandbyMode()) {
                log.warn("Quartz scheduler is in standby mode on startup, forcing start now.");
                scheduler.start();
            }
            int jobCount = scheduler.getJobKeys(GroupMatcher.anyGroup()).size();
            int triggerCount = scheduler.getTriggerKeys(GroupMatcher.anyGroup()).size();
            log.info("Quartz scheduler status, started={}, standby={}, shutdown={}, jobs={}, triggers={}",
                    scheduler.isStarted(), scheduler.isInStandbyMode(), scheduler.isShutdown(), jobCount, triggerCount);
        } catch (SchedulerException e) {
            log.error("Failed to inspect/start Quartz scheduler", e);
        }
    }
}
