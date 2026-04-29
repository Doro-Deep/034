package com.scheduler.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 告警记录实体类
 * 对应数据库表：scheduler_alert_record
 * 用于存储任务执行过程中的告警信息
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("scheduler_alert_record")
public class SchedulerAlertRecord extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 任务ID
     */
    private Long taskId;

    /**
     * 任务日志ID
     */
    private Long taskLogId;

    /**
     * 告警类型
     * 1: 执行失败
     * 2: 执行超时
     * 3: 连续失败
     */
    private Integer alertType;

    /**
     * 告警标题
     */
    private String alertTitle;

    /**
     * 告警内容
     */
    private String alertContent;

    /**
     * 告警级别
     * 1: 低
     * 2: 中
     * 3: 高
     */
    private Integer alertLevel;

    /**
     * 告警接收邮箱
     */
    private String alertEmails;

    /**
     * 发送状态
     * 0: 未发送
     * 1: 已发送
     * 2: 发送失败
     */
    private Integer sendStatus;

    /**
     * 发送时间
     */
    private LocalDateTime sendTime;

    /**
     * 发送错误信息
     */
    private String sendErrorMsg;

    /**
     * 读取状态
     * 0: 未读
     * 1: 已读
     */
    private Integer readStatus;

    /**
     * 读取时间
     */
    private LocalDateTime readTime;
}
