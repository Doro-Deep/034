package com.scheduler.core;

import com.scheduler.entity.SchedulerTask;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.quartz.impl.matchers.GroupMatcher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 任务调度管理器
 * 负责任务的注册、启动、停止、暂停、恢复等核心调度功能
 * 基于 Quartz 调度框架实现
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Slf4j
@Component
public class TaskSchedulerManager {

    @Autowired
    private Scheduler scheduler;

    /**
     * 初始化方法
     * 启动调度器
     */
    @PostConstruct
    public void init() {
        try {
            log.info("任务调度管理器初始化，调度器名称：{}", scheduler.getSchedulerName());
            // 启动调度器
            if (!scheduler.isStarted()) {
                scheduler.start();
                log.info("任务调度器已启动");
            }
        } catch (SchedulerException e) {
            log.error("任务调度管理器初始化失败", e);
        }
    }

    /**
     * 创建并启动任务
     * 
     * @param task 任务信息
     * @return 是否成功
     */
    public boolean createAndStartTask(SchedulerTask task) {
        try {
            // 构建 JobDetail
            JobDetail jobDetail = buildJobDetail(task);
            
            // 构建 Trigger
            Trigger trigger = buildTrigger(task);
            
            // 调度任务
            scheduler.scheduleJob(jobDetail, trigger);
            
            log.info("任务调度成功，任务名称：{}，任务组：{}", task.getTaskName(), task.getTaskGroup());
            return true;
        } catch (SchedulerException e) {
            log.error("任务调度失败，任务名称：{}，任务组：{}", task.getTaskName(), task.getTaskGroup(), e);
            return false;
        }
    }

    /**
     * 暂停任务
     * 
     * @param task 任务信息
     * @return 是否成功
     */
    public boolean pauseTask(SchedulerTask task) {
        try {
            JobKey jobKey = JobKey.jobKey(task.getTaskName(), task.getTaskGroup());
            scheduler.pauseJob(jobKey);
            log.info("任务暂停成功，任务名称：{}，任务组：{}", task.getTaskName(), task.getTaskGroup());
            return true;
        } catch (SchedulerException e) {
            log.error("任务暂停失败，任务名称：{}，任务组：{}", task.getTaskName(), task.getTaskGroup(), e);
            return false;
        }
    }

    /**
     * 恢复任务
     * 
     * @param task 任务信息
     * @return 是否成功
     */
    public boolean resumeTask(SchedulerTask task) {
        try {
            JobKey jobKey = JobKey.jobKey(task.getTaskName(), task.getTaskGroup());
            scheduler.resumeJob(jobKey);
            log.info("任务恢复成功，任务名称：{}，任务组：{}", task.getTaskName(), task.getTaskGroup());
            return true;
        } catch (SchedulerException e) {
            log.error("任务恢复失败，任务名称：{}，任务组：{}", task.getTaskName(), task.getTaskGroup(), e);
            return false;
        }
    }

    /**
     * 删除任务
     * 
     * @param task 任务信息
     * @return 是否成功
     */
    public boolean deleteTask(SchedulerTask task) {
        try {
            JobKey jobKey = JobKey.jobKey(task.getTaskName(), task.getTaskGroup());
            // 先暂停任务
            scheduler.pauseJob(jobKey);
            // 删除任务
            boolean deleted = scheduler.deleteJob(jobKey);
            if (deleted) {
                log.info("任务删除成功，任务名称：{}，任务组：{}", task.getTaskName(), task.getTaskGroup());
            } else {
                log.warn("任务删除失败（可能不存在），任务名称：{}，任务组：{}", task.getTaskName(), task.getTaskGroup());
            }
            return deleted;
        } catch (SchedulerException e) {
            log.error("任务删除失败，任务名称：{}，任务组：{}", task.getTaskName(), task.getTaskGroup(), e);
            return false;
        }
    }

    /**
     * 立即执行任务（手动触发）
     * 
     * @param task 任务信息
     * @return 是否成功
     */
    public boolean runTaskNow(SchedulerTask task) {
        try {
            JobKey jobKey = JobKey.jobKey(task.getTaskName(), task.getTaskGroup());
            // 触发任务
            scheduler.triggerJob(jobKey);
            log.info("任务手动触发成功，任务名称：{}，任务组：{}", task.getTaskName(), task.getTaskGroup());
            return true;
        } catch (SchedulerException e) {
            log.error("任务手动触发失败，任务名称：{}，任务组：{}", task.getTaskName(), task.getTaskGroup(), e);
            return false;
        }
    }

    /**
     * 检查任务是否存在
     * 
     * @param taskName 任务名称
     * @param taskGroup 任务组
     * @return 是否存在
     */
    public boolean checkTaskExists(String taskName, String taskGroup) {
        try {
            JobKey jobKey = JobKey.jobKey(taskName, taskGroup);
            return scheduler.checkExists(jobKey);
        } catch (SchedulerException e) {
            log.error("检查任务是否存在失败，任务名称：{}，任务组：{}", taskName, taskGroup, e);
            return false;
        }
    }

    /**
     * 获取任务状态
     * 
     * @param taskName 任务名称
     * @param taskGroup 任务组
     * @return 任务状态（NONE, NORMAL, PAUSED, COMPLETE, ERROR, BLOCKED）
     */
    public Trigger.TriggerState getTaskState(String taskName, String taskGroup) {
        try {
            TriggerKey triggerKey = TriggerKey.triggerKey(taskName, taskGroup);
            return scheduler.getTriggerState(triggerKey);
        } catch (SchedulerException e) {
            log.error("获取任务状态失败，任务名称：{}，任务组：{}", taskName, taskGroup, e);
            return null;
        }
    }

    /**
     * 获取所有任务
     * 
     * @return 任务列表
     */
    public List<JobKey> getAllJobs() {
        try {
            List<JobKey> jobKeys = new ArrayList<>();
            // 获取所有任务组
            Set<String> jobGroups = scheduler.getJobGroupNames();
            for (String group : jobGroups) {
                // 获取任务组中的所有任务
                Set<JobKey> groupJobKeys = scheduler.getJobKeys(GroupMatcher.jobGroupEquals(group));
                jobKeys.addAll(groupJobKeys);
            }
            return jobKeys;
        } catch (SchedulerException e) {
            log.error("获取所有任务失败", e);
            return new ArrayList<>();
        }
    }

    /**
     * 构建 JobDetail
     * 
     * @param task 任务信息
     * @return JobDetail
     */
    private JobDetail buildJobDetail(SchedulerTask task) {
        // 定义 JobKey
        JobKey jobKey = JobKey.jobKey(task.getTaskName(), task.getTaskGroup());
        
        // 构建 JobDataMap
        JobDataMap jobDataMap = new JobDataMap();
        jobDataMap.put(TaskConstants.JobDataKey.TASK_ID, task.getId());
        jobDataMap.put(TaskConstants.JobDataKey.TASK_NAME, task.getTaskName());
        jobDataMap.put(TaskConstants.JobDataKey.TASK_GROUP, task.getTaskGroup());
        jobDataMap.put(TaskConstants.JobDataKey.TASK_HANDLER, task.getTaskHandler());
        jobDataMap.put(TaskConstants.JobDataKey.TASK_PARAMS, task.getTaskParams());
        jobDataMap.put(TaskConstants.JobDataKey.CONCURRENT, task.getConcurrent());
        jobDataMap.put(TaskConstants.JobDataKey.MAX_RETRY_COUNT, task.getMaxRetryCount());
        jobDataMap.put(TaskConstants.JobDataKey.RETRY_INTERVAL_SECONDS, task.getRetryIntervalSeconds());
        jobDataMap.put(TaskConstants.JobDataKey.TIMEOUT_SECONDS, task.getTimeoutSeconds());
        
        // 构建 JobDetail
        return JobBuilder.newJob(TaskExecutor.class)
                .withIdentity(jobKey)
                .withDescription(task.getDescription())
                .usingJobData(jobDataMap)
                .storeDurably() // 持久化
                .requestRecovery() // 故障恢复
                .build();
    }

    /**
     * 构建 Trigger
     * 
     * @param task 任务信息
     * @return Trigger
     */
    private Trigger buildTrigger(SchedulerTask task) {
        TriggerBuilder<Trigger> triggerBuilder = TriggerBuilder.newTrigger()
                .withIdentity(task.getTaskName(), task.getTaskGroup())
                .withDescription(task.getDescription());
        
        // 根据任务类型构建不同的 Trigger
        if (task.getTaskType() == TaskConstants.TaskType.CRON) {
            // Cron 表达式任务
            CronScheduleBuilder cronScheduleBuilder = CronScheduleBuilder.cronSchedule(task.getCronExpression());
            
            // 设置错过触发策略
            switch (task.getMisfirePolicy()) {
                case TaskConstants.MisfirePolicy.IGNORE:
                    // 忽略错过的触发，执行下一次
                    cronScheduleBuilder.withMisfireHandlingInstructionDoNothing();
                    break;
                case TaskConstants.MisfirePolicy.IMMEDIATELY:
                    // 立即执行错过的触发
                    cronScheduleBuilder.withMisfireHandlingInstructionFireAndProceed();
                    break;
                case TaskConstants.MisfirePolicy.ONCE:
                    // 只执行一次错过的触发
                    cronScheduleBuilder.withMisfireHandlingInstructionIgnoreMisfires();
                    break;
                default:
                    // 默认策略
                    cronScheduleBuilder.withMisfireHandlingInstructionDoNothing();
            }
            
            triggerBuilder.withSchedule(cronScheduleBuilder);
        } else if (task.getTaskType() == TaskConstants.TaskType.FIXED_RATE) {
            // 固定频率任务
            SimpleScheduleBuilder simpleScheduleBuilder = SimpleScheduleBuilder.simpleSchedule()
                    .withIntervalInMilliseconds(task.getFixedRate())
                    .repeatForever();
            
            // 设置错过触发策略
            switch (task.getMisfirePolicy()) {
                case TaskConstants.MisfirePolicy.IGNORE:
                    // 忽略错过的触发，执行下一次
                    simpleScheduleBuilder.withMisfireHandlingInstructionNextWithExistingCount();
                    break;
                case TaskConstants.MisfirePolicy.IMMEDIATELY:
                    // 立即执行错过的触发
                    simpleScheduleBuilder.withMisfireHandlingInstructionFireNow();
                    break;
                case TaskConstants.MisfirePolicy.ONCE:
                    // 只执行一次错过的触发
                    simpleScheduleBuilder.withMisfireHandlingInstructionIgnoreMisfires();
                    break;
                default:
                    // 默认策略
                    simpleScheduleBuilder.withMisfireHandlingInstructionNextWithExistingCount();
            }
            
            triggerBuilder.withSchedule(simpleScheduleBuilder);
        }
        
        return triggerBuilder.build();
    }
}
