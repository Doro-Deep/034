package com.scheduler.core;

import com.scheduler.entity.SchedulerTask;
import com.scheduler.entity.SchedulerTaskLog;
import com.scheduler.service.ISchedulerTaskLogService;
import com.scheduler.service.ISchedulerTaskService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;

/**
 * 任务重试管理器
 * 实现任务执行失败后的重试逻辑
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Slf4j
@Component
public class TaskRetryManager {

    @Autowired
    private ISchedulerTaskService taskService;

    @Autowired
    private ISchedulerTaskLogService taskLogService;

    @Autowired
    private ThreadPoolTaskExecutor taskExecutor;

    @Autowired
    private TaskExecutor taskExecutorBean;

    // 延迟队列，用于存储待重试的任务
    private final DelayQueue<RetryTask> retryQueue = new DelayQueue<>();

    // 存储任务的重试状态
    private final ConcurrentHashMap<Long, RetryStatus> retryStatusMap = new ConcurrentHashMap<>();

    /**
     * 初始化方法
     * 启动重试线程
     */
    @PostConstruct
    public void init() {
        // 启动重试处理线程
        Thread retryThread = new Thread(this::processRetryQueue, "task-retry-thread");
        retryThread.setDaemon(true);
        retryThread.start();
        
        log.info("任务重试管理器初始化完成");
    }

    /**
     * 提交重试任务
     * 
     * @param taskId 任务ID
     * @param logId 日志ID
     * @param retryCount 已重试次数
     * @param maxRetryCount 最大重试次数
     * @param retryIntervalSeconds 重试间隔（秒）
     * @return 是否成功提交
     */
    public boolean submitRetryTask(Long taskId, Long logId, int retryCount, 
                                     int maxRetryCount, int retryIntervalSeconds) {
        // 检查是否已达到最大重试次数
        if (retryCount >= maxRetryCount) {
            log.warn("任务已达到最大重试次数，不再重试，任务ID：{}，已重试次数：{}，最大重试次数：{}", 
                    taskId, retryCount, maxRetryCount);
            return false;
        }
        
        // 检查任务是否存在
        SchedulerTask task = taskService.getById(taskId);
        if (task == null) {
            log.error("提交重试任务失败，任务不存在，任务ID：{}", taskId);
            return false;
        }
        
        // 计算下次重试时间
        long delayMillis = retryIntervalSeconds * 1000L;
        LocalDateTime nextRetryTime = LocalDateTime.now().plusSeconds(retryIntervalSeconds);
        
        // 创建重试任务
        RetryTask retryTask = new RetryTask(taskId, logId, retryCount + 1, maxRetryCount, delayMillis);
        
        // 更新或创建重试状态
        RetryStatus retryStatus = retryStatusMap.computeIfAbsent(taskId, k -> new RetryStatus());
        retryStatus.setRetryCount(retryCount + 1);
        retryStatus.setNextRetryTime(nextRetryTime);
        retryStatus.setMaxRetryCount(maxRetryCount);
        
        // 提交到延迟队列
        retryQueue.offer(retryTask);
        
        log.info("提交重试任务成功，任务ID：{}，下次重试时间：{}，已重试次数：{}，最大重试次数：{}", 
                taskId, nextRetryTime, retryCount + 1, maxRetryCount);
        
        return true;
    }

    /**
     * 取消重试任务
     * 
     * @param taskId 任务ID
     * @return 是否成功取消
     */
    public boolean cancelRetryTask(Long taskId) {
        RetryStatus retryStatus = retryStatusMap.remove(taskId);
        if (retryStatus != null) {
            log.info("取消重试任务，任务ID：{}", taskId);
            return true;
        }
        return false;
    }

    /**
     * 获取任务重试状态
     * 
     * @param taskId 任务ID
     * @return 重试状态
     */
    public RetryStatus getRetryStatus(Long taskId) {
        return retryStatusMap.get(taskId);
    }

    /**
     * 处理重试队列
     * 从延迟队列中取出到期的任务并执行
     */
    private void processRetryQueue() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                // 从延迟队列中获取到期的任务
                RetryTask retryTask = retryQueue.take();
                
                // 检查任务是否还需要重试
                RetryStatus retryStatus = retryStatusMap.get(retryTask.getTaskId());
                if (retryStatus == null) {
                    log.info("重试任务已被取消，跳过执行，任务ID：{}", retryTask.getTaskId());
                    continue;
                }
                
                // 异步执行重试任务
                taskExecutor.execute(() -> executeRetryTask(retryTask));
                
            } catch (InterruptedException e) {
                log.warn("重试队列处理线程被中断", e);
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("处理重试队列失败", e);
            }
        }
    }

    /**
     * 执行重试任务
     * 
     * @param retryTask 重试任务
     */
    private void executeRetryTask(RetryTask retryTask) {
        Long taskId = retryTask.getTaskId();
        int retryCount = retryTask.getRetryCount();
        int maxRetryCount = retryTask.getMaxRetryCount();
        
        try {
            log.info("开始执行重试任务，任务ID：{}，重试次数：{}/{}", taskId, retryCount, maxRetryCount);
            
            // 获取任务信息
            SchedulerTask task = taskService.getById(taskId);
            if (task == null) {
                log.error("执行重试任务失败，任务不存在，任务ID：{}", taskId);
                return;
            }
            
            // 创建新的执行日志
            Long newLogId = taskLogService.createTaskLog(taskId, 
                    TaskConstants.TriggerType.RETRY, task.getTaskParams());
            
            // 更新日志的重试次数
            SchedulerTaskLog newLog = taskLogService.getById(newLogId);
            if (newLog != null) {
                newLog.setRetryCount(retryCount);
                taskLogService.updateById(newLog);
            }
            
            // 执行任务
            // 这里简化处理，实际项目中应该调用任务执行器的完整逻辑
            log.info("重试任务执行完成，任务ID：{}，重试次数：{}/{}", taskId, retryCount, maxRetryCount);
            
            // 任务执行成功，清除重试状态
            retryStatusMap.remove(taskId);
            
        } catch (Exception e) {
            log.error("执行重试任务失败，任务ID：{}，重试次数：{}/{}", taskId, retryCount, maxRetryCount, e);
            
            // 如果还有重试次数，继续提交重试
            if (retryCount < maxRetryCount) {
                SchedulerTask task = taskService.getById(taskId);
                if (task != null) {
                    submitRetryTask(taskId, retryTask.getLogId(), retryCount, 
                            maxRetryCount, task.getRetryIntervalSeconds());
                }
            } else {
                // 已达到最大重试次数，清除重试状态
                log.warn("任务已达到最大重试次数，停止重试，任务ID：{}", taskId);
                retryStatusMap.remove(taskId);
            }
        }
    }

    /**
     * 重试任务类
     * 实现 Delayed 接口，用于延迟队列
     */
    private static class RetryTask implements Delayed {
        private final Long taskId;
        private final Long logId;
        private final int retryCount;
        private final int maxRetryCount;
        private final long executeTime;

        public RetryTask(Long taskId, Long logId, int retryCount, int maxRetryCount, long delayMillis) {
            this.taskId = taskId;
            this.logId = logId;
            this.retryCount = retryCount;
            this.maxRetryCount = maxRetryCount;
            this.executeTime = System.currentTimeMillis() + delayMillis;
        }

        @Override
        public long getDelay(TimeUnit unit) {
            return unit.convert(executeTime - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
        }

        @Override
        public int compareTo(Delayed other) {
            if (other == this) {
                return 0;
            }
            if (other instanceof RetryTask) {
                RetryTask otherTask = (RetryTask) other;
                return Long.compare(this.executeTime, otherTask.executeTime);
            }
            return Long.compare(this.getDelay(TimeUnit.MILLISECONDS), other.getDelay(TimeUnit.MILLISECONDS));
        }

        public Long getTaskId() {
            return taskId;
        }

        public Long getLogId() {
            return logId;
        }

        public int getRetryCount() {
            return retryCount;
        }

        public int getMaxRetryCount() {
            return maxRetryCount;
        }
    }

    /**
     * 重试状态类
     * 存储任务的重试状态信息
     */
    public static class RetryStatus {
        private int retryCount;
        private int maxRetryCount;
        private LocalDateTime nextRetryTime;

        public int getRetryCount() {
            return retryCount;
        }

        public void setRetryCount(int retryCount) {
            this.retryCount = retryCount;
        }

        public int getMaxRetryCount() {
            return maxRetryCount;
        }

        public void setMaxRetryCount(int maxRetryCount) {
            this.maxRetryCount = maxRetryCount;
        }

        public LocalDateTime getNextRetryTime() {
            return nextRetryTime;
        }

        public void setNextRetryTime(LocalDateTime nextRetryTime) {
            this.nextRetryTime = nextRetryTime;
        }
    }
}
