package com.scheduler.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scheduler.entity.SchedulerTaskLog;

import java.time.LocalDateTime;

/**
 * 任务执行日志 Service 接口
 * 继承 IService，提供基本的 CRUD 操作
 * 额外添加了日志查询和统计相关的业务方法
 * 
 * @author scheduler
 * @version 1.0.0
 */
public interface ISchedulerTaskLogService extends IService<SchedulerTaskLog> {

    /**
     * 分页查询任务日志列表
     * 
     * @param page 分页参数
     * @param taskId 任务ID
     * @param taskName 任务名称（模糊查询）
     * @param executionStatus 执行状态
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 分页结果
     */
    Page<SchedulerTaskLog> pageTaskLogs(Page<SchedulerTaskLog> page, Long taskId, String taskName, 
                                         Integer executionStatus, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 清理过期日志
     * 
     * @param retentionDays 保留天数
     * @return 清理的记录数
     */
    int cleanExpiredLogs(int retentionDays);

    /**
     * 获取任务最近执行的日志列表
     * 
     * @param taskId 任务ID
     * @param limit 限制条数
     * @return 日志列表
     */
    java.util.List<SchedulerTaskLog> getRecentLogs(Long taskId, int limit);

    /**
     * 统计任务执行状态
     * 
     * @param taskId 任务ID
     * @return 统计结果（成功次数、失败次数等）
     */
    java.util.Map<String, Object> statisticsTaskExecution(Long taskId);

    /**
     * 创建任务执行日志
     * 
     * @param taskId 任务ID
     * @param triggerType 触发类型
     * @param taskParams 任务参数
     * @return 日志ID
     */
    Long createTaskLog(Long taskId, Integer triggerType, String taskParams);

    /**
     * 更新任务执行日志状态
     * 
     * @param logId 日志ID
     * @param executionStatus 执行状态
     * @param executionMillis 执行耗时（毫秒）
     * @param resultData 执行结果数据
     * @param errorMsg 错误信息
     * @return 是否成功
     */
    boolean updateTaskLogStatus(Long logId, Integer executionStatus, Long executionMillis, 
                                 String resultData, String errorMsg);
}
