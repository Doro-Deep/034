package com.scheduler.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scheduler.core.TaskConstants;
import com.scheduler.entity.SchedulerTask;
import com.scheduler.entity.SchedulerTaskLog;
import com.scheduler.mapper.SchedulerTaskLogMapper;
import com.scheduler.mapper.SchedulerTaskMapper;
import com.scheduler.service.ISchedulerTaskLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务执行日志 Service 实现类
 * 实现任务日志相关的业务逻辑
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Slf4j
@Service
public class SchedulerTaskLogServiceImpl extends ServiceImpl<SchedulerTaskLogMapper, SchedulerTaskLog> 
        implements ISchedulerTaskLogService {

    @Autowired
    private SchedulerTaskMapper taskMapper;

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
    @Override
    public Page<SchedulerTaskLog> pageTaskLogs(Page<SchedulerTaskLog> page, Long taskId, String taskName, 
                                                  Integer executionStatus, LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<SchedulerTaskLog> wrapper = new LambdaQueryWrapper<>();
        
        // 条件查询
        if (taskId != null) {
            wrapper.eq(SchedulerTaskLog::getTaskId, taskId);
        }
        
        if (StringUtils.hasText(taskName)) {
            wrapper.like(SchedulerTaskLog::getTaskName, taskName);
        }
        
        if (executionStatus != null) {
            wrapper.eq(SchedulerTaskLog::getExecutionStatus, executionStatus);
        }
        
        if (startTime != null) {
            wrapper.ge(SchedulerTaskLog::getTriggerTime, startTime);
        }
        
        if (endTime != null) {
            wrapper.le(SchedulerTaskLog::getTriggerTime, endTime);
        }
        
        // 按触发时间倒序排列
        wrapper.orderByDesc(SchedulerTaskLog::getTriggerTime);
        
        return this.page(page, wrapper);
    }

    /**
     * 清理过期日志
     * 
     * @param retentionDays 保留天数
     * @return 清理的记录数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int cleanExpiredLogs(int retentionDays) {
        LocalDateTime expireTime = LocalDateTime.now().minusDays(retentionDays);
        
        LambdaQueryWrapper<SchedulerTaskLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.lt(SchedulerTaskLog::getCreateTime, expireTime);
        
        int count = this.count(wrapper);
        if (count > 0) {
            this.remove(wrapper);
            log.info("清理过期任务日志完成，清理记录数：{}，过期时间：{}", count, expireTime);
        }
        
        return count;
    }

    /**
     * 获取任务最近执行的日志列表
     * 
     * @param taskId 任务ID
     * @param limit 限制条数
     * @return 日志列表
     */
    @Override
    public List<SchedulerTaskLog> getRecentLogs(Long taskId, int limit) {
        LambdaQueryWrapper<SchedulerTaskLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SchedulerTaskLog::getTaskId, taskId)
                .orderByDesc(SchedulerTaskLog::getTriggerTime)
                .last("LIMIT " + limit);
        
        return this.list(wrapper);
    }

    /**
     * 统计任务执行状态
     * 
     * @param taskId 任务ID
     * @return 统计结果（成功次数、失败次数等）
     */
    @Override
    public Map<String, Object> statisticsTaskExecution(Long taskId) {
        Map<String, Object> result = new HashMap<>();
        
        // 总执行次数
        LambdaQueryWrapper<SchedulerTaskLog> totalWrapper = new LambdaQueryWrapper<>();
        totalWrapper.eq(SchedulerTaskLog::getTaskId, taskId);
        Long totalCount = this.count(totalWrapper);
        result.put("totalCount", totalCount);
        
        // 成功次数
        LambdaQueryWrapper<SchedulerTaskLog> successWrapper = new LambdaQueryWrapper<>();
        successWrapper.eq(SchedulerTaskLog::getTaskId, taskId)
                .eq(SchedulerTaskLog::getExecutionStatus, TaskConstants.ExecutionStatus.SUCCESS);
        Long successCount = this.count(successWrapper);
        result.put("successCount", successCount);
        
        // 失败次数
        LambdaQueryWrapper<SchedulerTaskLog> failedWrapper = new LambdaQueryWrapper<>();
        failedWrapper.eq(SchedulerTaskLog::getTaskId, taskId)
                .eq(SchedulerTaskLog::getExecutionStatus, TaskConstants.ExecutionStatus.FAILED);
        Long failedCount = this.count(failedWrapper);
        result.put("failedCount", failedCount);
        
        // 超时次数
        LambdaQueryWrapper<SchedulerTaskLog> timeoutWrapper = new LambdaQueryWrapper<>();
        timeoutWrapper.eq(SchedulerTaskLog::getTaskId, taskId)
                .eq(SchedulerTaskLog::getExecutionStatus, TaskConstants.ExecutionStatus.TIMEOUT);
        Long timeoutCount = this.count(timeoutWrapper);
        result.put("timeoutCount", timeoutCount);
        
        // 成功率
        double successRate = totalCount > 0 ? (double) successCount / totalCount * 100 : 0;
        result.put("successRate", String.format("%.2f%%", successRate));
        
        // 最近一次执行状态
        LambdaQueryWrapper<SchedulerTaskLog> recentWrapper = new LambdaQueryWrapper<>();
        recentWrapper.eq(SchedulerTaskLog::getTaskId, taskId)
                .orderByDesc(SchedulerTaskLog::getTriggerTime)
                .last("LIMIT 1");
        SchedulerTaskLog recentLog = this.getOne(recentWrapper);
        if (recentLog != null) {
            result.put("lastExecutionStatus", recentLog.getExecutionStatus());
            result.put("lastExecutionTime", recentLog.getTriggerTime());
        }
        
        return result;
    }

    /**
     * 创建任务执行日志
     * 
     * @param taskId 任务ID
     * @param triggerType 触发类型
     * @param taskParams 任务参数
     * @return 日志ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createTaskLog(Long taskId, Integer triggerType, String taskParams) {
        // 获取任务信息
        SchedulerTask task = taskMapper.selectById(taskId);
        if (task == null) {
            log.error("创建任务日志失败，任务不存在，任务ID：{}", taskId);
            return null;
        }
        
        // 创建日志对象
        SchedulerTaskLog log = new SchedulerTaskLog();
        log.setTaskId(taskId);
        log.setTaskName(task.getTaskName());
        log.setTaskGroup(task.getTaskGroup());
        log.setTriggerTime(LocalDateTime.now());
        log.setExecutionStatus(TaskConstants.ExecutionStatus.RUNNING);
        log.setTriggerType(triggerType);
        log.setRetryCount(0);
        log.setTaskParams(taskParams);
        log.setAlarmStatus(0);
        
        // 保存日志
        this.save(log);
        
        log.debug("创建任务执行日志成功，任务ID：{}，日志ID：{}", taskId, log.getId());
        
        return log.getId();
    }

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
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateTaskLogStatus(Long logId, Integer executionStatus, Long executionMillis, 
                                         String resultData, String errorMsg) {
        SchedulerTaskLog log = this.getById(logId);
        if (log == null) {
            log.error("更新任务日志状态失败，日志不存在，日志ID：{}", logId);
            return false;
        }
        
        // 更新日志信息
        log.setExecutionStatus(executionStatus);
        log.setEndTime(LocalDateTime.now());
        
        if (executionMillis != null) {
            log.setExecutionMillis(executionMillis);
        }
        
        if (resultData != null) {
            log.setResultData(resultData);
        }
        
        if (errorMsg != null) {
            // 限制错误信息长度，避免超出数据库字段限制
            if (errorMsg.length() > 2000) {
                errorMsg = errorMsg.substring(0, 2000);
            }
            log.setErrorMsg(errorMsg);
        }
        
        // 保存更新
        boolean success = this.updateById(log);
        
        if (success) {
            log.debug("更新任务日志状态成功，日志ID：{}，状态：{}", logId, executionStatus);
        } else {
            log.error("更新任务日志状态失败，日志ID：{}", logId);
        }
        
        return success;
    }
}
