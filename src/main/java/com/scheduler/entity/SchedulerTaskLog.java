package com.scheduler.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 任务执行日志实体类
 * 对应数据库表：scheduler_task_log
 * 用于存储任务执行的详细日志
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("scheduler_task_log")
public class SchedulerTaskLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 任务ID
     */
    private Long taskId;

    /**
     * 任务名称
     */
    private String taskName;

    /**
     * 任务组
     */
    private String taskGroup;

    /**
     * 执行器地址
     */
    private String executorAddress;

    /**
     * 触发时间
     */
    private LocalDateTime triggerTime;

    /**
     * 开始执行时间
     */
    private LocalDateTime startTime;

    /**
     * 结束执行时间
     */
    private LocalDateTime endTime;

    /**
     * 执行状态
     * 0: 待执行
     * 1: 执行中
     * 2: 成功
     * 3: 失败
     * 4: 超时
     * 5: 取消
     */
    private Integer executionStatus;

    /**
     * 触发类型
     * 1: 自动触发
     * 2: 手动触发
     * 3: API触发
     * 4: 重试触发
     */
    private Integer triggerType;

    /**
     * 重试次数
     */
    private Integer retryCount;

    /**
     * 执行耗时（毫秒）
     */
    private Long executionMillis;

    /**
     * 任务参数（JSON格式）
     */
    private String taskParams;

    /**
     * 执行结果数据（JSON格式）
     */
    private String resultData;

    /**
     * 错误信息
     */
    private String errorMsg;

    /**
     * 告警状态
     * 0: 未告警
     * 1: 已告警
     */
    private Integer alarmStatus;
}
