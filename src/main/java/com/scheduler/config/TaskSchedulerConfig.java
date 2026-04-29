package com.scheduler.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 任务调度配置类
 * 配置任务执行线程池和相关参数
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Configuration
public class TaskSchedulerConfig {

    /**
     * 核心线程数
     */
    @Value("${task-scheduler.thread-pool.core-size:5}")
    private int corePoolSize;

    /**
     * 最大线程数
     */
    @Value("${task-scheduler.thread-pool.max-size:20}")
    private int maxPoolSize;

    /**
     * 队列容量
     */
    @Value("${task-scheduler.thread-pool.queue-capacity:100}")
    private int queueCapacity;

    /**
     * 线程空闲时间（秒）
     */
    @Value("${task-scheduler.thread-pool.keep-alive-seconds:60}")
    private int keepAliveSeconds;

    /**
     * 节点名称
     */
    @Value("${task-scheduler.node-name:node-1}")
    private String nodeName;

    /**
     * 配置任务执行线程池
     * 
     * @return Executor
     */
    @Bean("taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 核心线程数
        executor.setCorePoolSize(corePoolSize);
        // 最大线程数
        executor.setMaxPoolSize(maxPoolSize);
        // 队列容量
        executor.setQueueCapacity(queueCapacity);
        // 线程空闲时间
        executor.setKeepAliveSeconds(keepAliveSeconds);
        // 线程名称前缀
        executor.setThreadNamePrefix("task-executor-");
        // 拒绝策略：由调用线程处理
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 等待所有任务完成后再关闭线程池
        executor.setWaitForTasksToCompleteOnShutdown(true);
        // 等待时间
        executor.setAwaitTerminationSeconds(60);
        // 初始化线程池
        executor.initialize();
        return executor;
    }

    /**
     * 获取节点名称
     * 
     * @return 节点名称
     */
    public String getNodeName() {
        return nodeName;
    }

    /**
     * 获取核心线程数
     * 
     * @return 核心线程数
     */
    public int getCorePoolSize() {
        return corePoolSize;
    }

    /**
     * 获取最大线程数
     * 
     * @return 最大线程数
     */
    public int getMaxPoolSize() {
        return maxPoolSize;
    }
}
