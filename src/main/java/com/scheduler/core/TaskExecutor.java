package com.scheduler.core;

import com.scheduler.entity.SchedulerTask;
import com.scheduler.entity.SchedulerTaskLog;
import com.scheduler.service.ISchedulerTaskLogService;
import com.scheduler.service.ISchedulerTaskService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 任务执行器
 * 负责实际执行任务的逻辑
 * 实现 Quartz 的 Job 接口
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Slf4j
@Component
public class TaskExecutor implements Job {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private ISchedulerTaskService taskService;

    @Autowired
    private ISchedulerTaskLogService taskLogService;

    @Autowired
    private RedissonClient redissonClient;

    /**
     * 执行任务
     * 
     * @param context 任务执行上下文
     * @throws JobExecutionException 任务执行异常
     */
    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        // 获取任务数据
        JobDataMap jobDataMap = context.getMergedJobDataMap();
        Long taskId = jobDataMap.getLong(TaskConstants.JobDataKey.TASK_ID);
        String taskName = jobDataMap.getString(TaskConstants.JobDataKey.TASK_NAME);
        String taskGroup = jobDataMap.getString(TaskConstants.JobDataKey.TASK_GROUP);
        String taskHandler = jobDataMap.getString(TaskConstants.JobDataKey.TASK_HANDLER);
        String taskParams = jobDataMap.getString(TaskConstants.JobDataKey.TASK_PARAMS);
        Integer concurrent = jobDataMap.getInt(TaskConstants.JobDataKey.CONCURRENT);
        Integer maxRetryCount = jobDataMap.getInt(TaskConstants.JobDataKey.MAX_RETRY_COUNT);
        Integer retryIntervalSeconds = jobDataMap.getInt(TaskConstants.JobDataKey.RETRY_INTERVAL_SECONDS);
        Integer timeoutSeconds = jobDataMap.getInt(TaskConstants.JobDataKey.TIMEOUT_SECONDS);

        log.info("开始执行任务，任务ID：{}，任务名称：{}，任务组：{}", taskId, taskName, taskGroup);

        // 定义分布式锁的 key
        String lockKey = TaskConstants.LockKeyPrefix.TASK_EXECUTION + taskId;
        RLock lock = redissonClient.getLock(lockKey);

        // 记录任务开始时间
        long startTime = System.currentTimeMillis();
        Long logId = null;

        try {
            // 如果不允许并发执行，尝试获取分布式锁
            if (concurrent == TaskConstants.Concurrent.DISALLOWED) {
                boolean acquired = lock.tryLock(0, timeoutSeconds, TimeUnit.SECONDS);
                if (!acquired) {
                    log.warn("任务获取锁失败，跳过本次执行，任务ID：{}，任务名称：{}", taskId, taskName);
                    return;
                }
                log.info("任务获取锁成功，任务ID：{}，任务名称：{}", taskId, taskName);
            }

            // 检查任务状态
            SchedulerTask task = taskService.getById(taskId);
            if (task == null || task.getStatus() == TaskConstants.TaskStatus.STOPPED) {
                log.warn("任务不存在或已停止，跳过本次执行，任务ID：{}，任务名称：{}", taskId, taskName);
                return;
            }

            // 创建任务执行日志
            logId = taskLogService.createTaskLog(taskId, TaskConstants.TriggerType.AUTOMATIC, taskParams);

            // 执行任务
            executeTask(taskHandler, taskParams, logId, timeoutSeconds);

            // 计算执行耗时
            long executionMillis = System.currentTimeMillis() - startTime;

            // 更新任务日志状态为成功
            taskLogService.updateTaskLogStatus(logId, TaskConstants.ExecutionStatus.SUCCESS, 
                    executionMillis, null, null);

            log.info("任务执行成功，任务ID：{}，任务名称：{}，耗时：{}毫秒", taskId, taskName, executionMillis);

        } catch (Exception e) {
            log.error("任务执行失败，任务ID：{}，任务名称：{}", taskId, taskName, e);

            // 计算执行耗时
            long executionMillis = System.currentTimeMillis() - startTime;

            // 更新任务日志状态为失败
            if (logId != null) {
                taskLogService.updateTaskLogStatus(logId, TaskConstants.ExecutionStatus.FAILED, 
                        executionMillis, null, e.getMessage());
            }

            // 处理失败重试
            handleRetry(taskId, taskName, taskHandler, taskParams, maxRetryCount, retryIntervalSeconds);

            // 抛出异常，标记任务执行失败
            throw new JobExecutionException(e);

        } finally {
            // 释放锁
            if (concurrent == TaskConstants.Concurrent.DISALLOWED && lock.isHeldByCurrentThread()) {
                lock.unlock();
                log.info("任务释放锁成功，任务ID：{}，任务名称：{}", taskId, taskName);
            }
        }
    }

    /**
     * 执行具体的任务逻辑
     * 
     * @param taskHandler 任务处理器
     * @param taskParams 任务参数
     * @param logId 日志ID
     * @param timeoutSeconds 超时时间（秒）
     * @throws Exception 执行异常
     */
    private void executeTask(String taskHandler, String taskParams, Long logId, Integer timeoutSeconds) throws Exception {
        // 从 Spring 容器中获取任务处理器
        Object handler;
        try {
            // 先尝试按 Bean 名称获取
            handler = applicationContext.getBean(taskHandler);
        } catch (Exception e) {
            // 按 Bean 名称获取失败，尝试按类名获取
            try {
                Class<?> handlerClass = Class.forName(taskHandler);
                handler = applicationContext.getBean(handlerClass);
            } catch (ClassNotFoundException cnfe) {
                throw new RuntimeException("任务处理器不存在：" + taskHandler, cnfe);
            }
        }

        // 检查任务处理器是否实现了 ITaskHandler 接口
        if (!(handler instanceof ITaskHandler)) {
            throw new RuntimeException("任务处理器必须实现 ITaskHandler 接口：" + taskHandler);
        }

        // 执行任务
        ITaskHandler taskHandlerInstance = (ITaskHandler) handler;
        try {
            // 执行任务
            String result = taskHandlerInstance.execute(taskParams);
            log.info("任务处理器执行完成，处理器：{}，结果：{}", taskHandler, result);
        } catch (Exception e) {
            log.error("任务处理器执行失败，处理器：{}", taskHandler, e);
            throw e;
        }
    }

    /**
     * 处理失败重试
     * 
     * @param taskId 任务ID
     * @param taskName 任务名称
     * @param taskHandler 任务处理器
     * @param taskParams 任务参数
     * @param maxRetryCount 最大重试次数
     * @param retryIntervalSeconds 重试间隔（秒）
     */
    private void handleRetry(Long taskId, String taskName, String taskHandler, String taskParams, 
                              Integer maxRetryCount, Integer retryIntervalSeconds) {
        // 这里可以实现异步重试逻辑
        // 例如：使用消息队列或定时任务来实现重试
        log.info("任务执行失败，准备处理重试逻辑，任务ID：{}，任务名称：{}，最大重试次数：{}，重试间隔：{}秒", 
                taskId, taskName, maxRetryCount, retryIntervalSeconds);
        
        // 简单实现：如果设置了重试次数，可以在此处触发重试
        // 实际项目中建议使用消息队列（如 RabbitMQ、Kafka）来实现更可靠的重试机制
    }
}
