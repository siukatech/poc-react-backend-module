package com.siukatech.poc.react.backend.module.quartz.service;

import com.siukatech.poc.react.backend.module.quartz.job.TestJob;
import com.siukatech.poc.react.backend.module.quartz.listener.AbstractQuartzTests;
import com.siukatech.poc.react.backend.module.quartz.model.SchedulerActionEnum;
import com.siukatech.poc.react.backend.module.quartz.model.SchedulerActionRes;
import com.siukatech.poc.react.backend.module.quartz.model.SchedulerInfoRec;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatcher;
import org.mockito.ArgumentMatchers;
import org.quartz.*;
import org.quartz.impl.matchers.GroupMatcher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;


@Slf4j
//@Import(value = {
//        com.siukatech.poc.react.backend.module.quartz.service.SchedulerServiceTests.TestConfig.class
//})
@SpringBootTest(properties = {
        "spring.quartz.job-store-type=memory"
        , "spring.quartz.auto-startup=false"
//        "spring.quartz.job-store-type=jdbc"
//        , "spring.quartz.jdbc.initialize-schema=always"
})
public class SchedulerServiceTests extends AbstractQuartzTests {

    @TestConfiguration
    static class TestConfig {

    }

//    @Autowired
//    protected ApplicationContext applicationContext;
//
//    @SpyBean
//    protected Scheduler scheduler;

    @Autowired
    private SchedulerService schedulerService;

    @Test
    public void test_getSchedulerInfo() throws SchedulerException {
        // given
        SchedulerMetaData schedulerMetaData = new SchedulerMetaData(
                "schedName", "schedInst"
                , Scheduler.class, false, true
                , false, false, new Date(LocalDate.now().toEpochDay()), 3
                , TestJob.class, false, false, TestJob.class, 3
                , "version"
        );

        // when
        when(this.scheduler.getMetaData()).thenReturn(schedulerMetaData);

        // then
        SchedulerInfoRec schedulerInfoRec = this.schedulerService.getSchedulerInfo();
        Assertions.assertEquals(schedulerMetaData.getSchedulerName(), schedulerInfoRec.schedulerName());

    }

    @Test
    public void test_configureScheduler() throws SchedulerException {
        // given

        // when
        doNothing().when(this.scheduler).start();
        doNothing().when(this.scheduler).shutdown();
        doNothing().when(this.scheduler).pauseAll();
        doNothing().when(this.scheduler).resumeAll();
        doNothing().when(this.scheduler).standby();

        // then
        SchedulerActionRes schedulerActionRes = this.schedulerService.configureScheduler(SchedulerActionEnum.STANDBY.getAction());
        Assertions.assertEquals(SchedulerActionEnum.STANDBY.getAction(), schedulerActionRes.action());
    }

    @Test
    public void test_getTriggerList() throws SchedulerException {
        // given
        JobDetail jobDetail = this.prepareJobDetail();
        Trigger trigger = this.prepareTrigger(jobDetail);
        TriggerKey triggerKey = trigger.getKey();

        // when
        when(this.scheduler.getTriggerKeys(ArgumentMatchers.<GroupMatcher<TriggerKey>>any()))
                .thenReturn(Set.of(triggerKey));
        when(this.scheduler.getTrigger(any(TriggerKey.class))).thenReturn(trigger);

        // then
        List<Trigger> triggerList = this.schedulerService.getTriggerList();
        Assertions.assertEquals(1, triggerList.size());
    }

    @Test
    public void test_getJobKeyList() throws SchedulerException {
        // given
        JobDetail jobDetail = this.prepareJobDetail();
        JobKey jobKey = jobDetail.getKey();
        String jobGroupName = "job-group-name";

        // when
        when(this.scheduler.getJobGroupNames()).thenReturn(List.of(jobGroupName));
        when(this.scheduler.getJobKeys(any())).thenReturn(Set.of(jobKey));
        when(this.scheduler.getJobDetail(any(JobKey.class))).thenReturn(jobDetail);

        // then
        List<JobKey> jobKeyList = this.schedulerService.getJobKeyList();
        Assertions.assertEquals(1, jobKeyList.size());
    }

    @Test
    public void test_getJobDetailList() throws SchedulerException {
        // given
        JobDetail jobDetail = this.prepareJobDetail();
        JobKey jobKey = jobDetail.getKey();
        String jobGroupName = "job-group-name";

        // when
        when(this.scheduler.getJobGroupNames()).thenReturn(List.of(jobGroupName));
        when(this.scheduler.getJobKeys(any())).thenReturn(Set.of(jobKey));
        when(this.scheduler.getJobDetail(any(JobKey.class))).thenReturn(jobDetail);

        // then
        List<JobDetail> jobDetailList = this.schedulerService.getJobDetailList();
        Assertions.assertEquals(1, jobDetailList.size());
    }

}