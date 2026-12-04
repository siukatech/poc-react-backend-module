package com.siukatech.poc.react.backend.module.quartz;

import com.siukatech.poc.react.backend.module.quartz.job.AbstractJob;
import com.siukatech.poc.react.backend.module.quartz.job.TestJob;
import com.siukatech.poc.react.backend.module.quartz.listener.AbstractQuartzTests;
import com.siukatech.poc.react.backend.module.quartz.listener.TestJobListener;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.quartz.*;
import org.quartz.impl.matchers.KeyMatcher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;


@Slf4j
@Import(value = {
        ReactBackendAppTests.TestConfig.class
})
@SpringBootTest(properties = {
        "spring.quartz.job-store-type=memory"
        , "spring.quartz.auto-startup=false"
//        "spring.quartz.job-store-type=jdbc"
//        , "spring.quartz.jdbc.initialize-schema=always"
})
public class ReactBackendAppTests extends AbstractQuartzTests {

    @TestConfiguration
    static class TestConfig {

    }

//    @Autowired
//    private ApplicationContext applicationContext;

//    @Autowired
//    private Scheduler scheduler;

    @Test
    void givenTestJob_whenSchedulerRestart_thenJobAndTriggerReloadedFromDatabase() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        JobListener testJobListener = new TestJobListener(latch);

//        JobKey jobKey = new JobKey("testJob", "DEFAULT");
//        JobDataMap jobDataMap = new JobDataMap();
//        jobDataMap.put(AbstractJob.KEY_BIZ_DATE_TIME_STR, "2026-06-14 01:27:00");
//        JobDetail testJobDetail = JobBuilder.newJob(TestJob.class)
////                .withIdentity("testJob")
//                .withIdentity(jobKey)
//                .setJobData(jobDataMap)
//                .storeDurably()
//                .build();

//        TriggerKey triggerKey = new TriggerKey("testTrigger", "DEFAULT");
//        CronScheduleBuilder schedule = CronScheduleBuilder.cronSchedule("0/20 * * * * ?"); // every 20 second
//        Trigger testJobTrigger = TriggerBuilder.newTrigger()
//                .forJob(testJobDetail)
////                .withIdentity("testTrigger")
//                .withIdentity(triggerKey)
//                .withSchedule(schedule)
//                .build();

        JobDetail testJobDetail = this.prepareJobDetail();
        JobKey jobKey = testJobDetail.getKey();
        Trigger testJobTrigger = this.prepareTrigger(testJobDetail);
        TriggerKey triggerKey = testJobTrigger.getKey();

        this.scheduler.getListenerManager().addJobListener(testJobListener, KeyMatcher.keyEquals(jobKey));
        this.scheduler.scheduleJob(testJobDetail, testJobTrigger);

        log.info("givenTestJob - scheduler.isStarted: [{}]", this.scheduler.isStarted());
        if (!this.scheduler.isStarted()) {
            this.scheduler.start();
        }

        JobDetail jobDetail = this.scheduler.getJobDetail(jobKey);
        assertNotNull(jobDetail, "EmailJob should exist in the running scheduler");
        log.info("givenTestJob - jobDetail: [{}]", jobDetail);

        Trigger trigger = this.scheduler.getTrigger(triggerKey);
        assertNotNull(trigger, "EmailTrigger should exist in the running scheduler");
        log.info("givenTestJob - trigger: [{}]", trigger);

//        Awaitility.await()
//                .atMost(70, SECONDS)
//                .pollInterval(2, SECONDS)
//                .until(() -> this.tracker.isJobExecuted())
//        ;
        boolean finished = latch.await(70, TimeUnit.SECONDS);
//        boolean finished = latch.await(45, TimeUnit.SECONDS);
        log.info("givenTestJob - finished: [{}]", finished);
        assertTrue(finished, "Job was not completed at expected datetime");

        // Stop and restart the scheduler
        scheduler.standby();
        Scheduler restartedScheduler = applicationContext.getBean(Scheduler.class);
        log.info("givenTestJob - restartedScheduler.isStarted 1: [{}]", restartedScheduler.isStarted());
        restartedScheduler.start();

        // The job and trigger should be reloaded from the database
        log.info("givenTestJob - restartedScheduler.isStarted 2: [{}]", restartedScheduler.isStarted());
        assertTrue(restartedScheduler.isStarted(), "Scheduler should be running after restart");

        JobDetail reloadedJob = restartedScheduler.getJobDetail(jobKey);
        JobKey reloadedJobKey = reloadedJob.getKey();
        log.info("givenTestJob - reloadedJobKey: [{}]", reloadedJobKey);
        assertNotNull(reloadedJob, "EmailJob should be reloaded from the database after restart");

        Trigger reloadedTrigger = restartedScheduler.getTrigger(triggerKey);
        TriggerKey reloadedTriggerKey = reloadedTrigger.getKey();
        log.info("givenTestJob - reloadedTriggerKey: [{}]", reloadedTriggerKey);
        assertNotNull(reloadedTrigger, "EmailTrigger should be reloaded from the database after restart");

    }
}