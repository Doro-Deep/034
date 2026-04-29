package com.scheduler.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 任务信息实体类
 * 对应数据库表：scheduler_task
 * 用于存储任务的基本信息
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("scheduler_task")
public class SchedulerTask extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 任务名称
     */
    private String taskName;

    /**
     * 任务组
     * 默认值：DEFAULT
     */
    private String taskGroup;

    /**
     * 任务类型
     * 1: Cron表达式
     * 2: 固定频率
     */
    private Integer taskType;

    /**
     * Cron表达式
     * 任务类型为1时有效
     */
    private String cronExpression;

    /**
     * 固定频率（毫秒）
     * 任务类型为2时有效
     */
    private Long fixedRate;

    /**
     * 任务处理器
     * 完整类名或Bean名称
     */
    private String taskHandler;

    /**
     * 任务参数（JSON格式）
     */
    private String taskParams;

    /**
     * 任务描述
     */
    private String description;

    /**
     * 任务状态
     * 0: 停止
     * 1: 运行
     */
    private Integer status;

    /**
     * 错过触发策略
     * 1: 忽略
     * 2: 立即执行
     * 3: 一次执行
     */
    private Integer misfirePolicy;

    /**
     * 是否允许并发执行
     * 0: 不允许
     * 1: 允许
     */
    private Integer concurrent;

    /**
     * 最大重试次数
     */
    private Integer maxRetryCount;

    /**
     * 重试间隔（秒）
     */
    private Integer retryIntervalSeconds;

    /**
     * 任务超时时间（秒）
     */
    private Integer timeoutSeconds;

    /**
     * 路由策略
     * 1: 轮询
     * 2: 随机
     * 3: 一致性哈希
     * 4: 最不经常使用
     * 5: 最近最少使用
     * 6: 故障转移
     */
    private Integer routeStrategy;

    /**
     * 是否启用告警
     * 0: 禁用
     * 1: 启用
     */
    private Integer alarmEnabled;

    /**
     * 告警阈值（连续失败次数）
     */
    private Integer alarmThreshold;

    /**
     * 告警接收邮箱（多个用逗号分隔）
     */
    private String alarmEmails;
}
