package com.siukatech.poc.react.backend.module.quartz.listener;

import com.siukatech.poc.react.backend.module.core.AbstractUnitTests;
import com.siukatech.poc.react.backend.module.quartz.job.AbstractJob;
import com.siukatech.poc.react.backend.module.quartz.job.TestJob;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;


@Slf4j
@Import(value = {
        AbstractQuartzTests.TestConfig.class
})
//@TestPropertySource(properties = {
//        "spring.quartz.job-store-type=memory"
//        , "spring.quartz.auto-startup=false"
////        "spring.quartz.job-store-type=jdbc"
////        , "spring.quartz.jdbc.initialize-schema=always"
//})
public abstract class AbstractQuartzTests extends AbstractUnitTests {

    @TestConfiguration
    static class TestConfig {
//        @Bean
//        public Scheduler scheduler() throws SchedulerException {
//            QuartzSchedulerResources quartzSchedulerResources = new QuartzSchedulerResources();
//            quartzSchedulerResources.setName("unit-tests");
//            QuartzScheduler quartzScheduler = new QuartzScheduler(quartzSchedulerResources, 5, 5);
//            quartzScheduler.initialize();
//            return new StdScheduler(quartzScheduler);
//        }
    }

    @Autowired
    protected ApplicationContext applicationContext;

    @SpyBean
    protected Scheduler scheduler;

    protected JobDetail prepareJobDetail() {
        JobKey jobKey = new JobKey("testJob", "DEFAULT");
        JobDataMap jobDataMap = new JobDataMap();
        jobDataMap.put(AbstractJob.KEY_BIZ_DATE_TIME_STR, "2026-06-14 01:27:00");
        JobDetail jobDetail = JobBuilder.newJob(TestJob.class)
//                .withIdentity("testJob")
                .withIdentity(jobKey)
                .setJobData(jobDataMap)
                .storeDurably()
                .build();
        return jobDetail;
    }

    protected Trigger prepareTrigger() {
        return this.prepareTrigger(this.prepareJobDetail());
    }

    protected Trigger prepareTrigger(JobDetail jobDetail) {
        TriggerKey triggerKey = new TriggerKey("testTrigger", "DEFAULT");
        CronScheduleBuilder schedule = CronScheduleBuilder.cronSchedule("0/20 * * * * ?"); // every 20 second
        Trigger trigger = TriggerBuilder.newTrigger()
                .forJob(jobDetail)
//                .withIdentity("testTrigger")
                .withIdentity(triggerKey)
                .withSchedule(schedule)
                .build();
        return trigger;
    }

}