package com.scheduler.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 任务依赖关系实体类
 * 对应数据库表：scheduler_task_dependency
 * 用于存储任务之间的依赖关系
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("scheduler_task_dependency")
public class SchedulerTaskDependency extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 任务ID
     */
    private Long taskId;

    /**
     * 前置任务ID
     */
    private Long preTaskId;

    /**
     * 依赖类型
     * 1: 成功依赖（前置任务成功后才执行）
     * 2: 完成依赖（无论前置任务成功失败都执行）
     */
    private Integer dependencyType;
}
