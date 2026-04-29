package com.scheduler;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 分布式定时任务调度平台主启动类
 * 
 * 功能概述：
 * 1. 支持 Cron 表达式 / 固定频率配置任务
 * 2. 任务集群部署
 * 3. 任务依赖配置
 * 4. 失败重试策略
 * 5. 执行日志留存
 * 6. 任务启停管控
 * 7. 并发任务隔离
 * 8. 任务执行状态实时监控与告警
 * 9. 权限分级明确
 * 
 * 技术栈：
 * - Spring Boot 2.7.x
 * - Spring Security
 * - Quartz
 * - MyBatis-Plus
 * - MySQL
 * - Redis (Redisson)
 * - WebSocket
 * 
 * @author scheduler
 * @version 1.0.0
 */
@SpringBootApplication
@EnableScheduling
@MapperScan("com.scheduler.mapper")
public class DistributedTaskSchedulerApplication {

    public static void main(String[] args) {
        SpringApplication.run(DistributedTaskSchedulerApplication.class, args);
        System.out.println("=======================================");
        System.out.println("  分布式定时任务调度平台启动成功！");
        System.out.println("  功能：Cron表达式/固定频率、集群部署、任务依赖、失败重试、日志留存、启停管控、并发隔离、实时监控与告警");
        System.out.println("  技术栈：Spring Boot + MyBatis-Plus + Quartz + Redis + WebSocket");
        System.out.println("=======================================");
    }
}
