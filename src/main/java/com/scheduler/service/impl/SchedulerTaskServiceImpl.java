package com.scheduler.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scheduler.core.TaskConstants;
import com.scheduler.core.TaskSchedulerManager;
import com.scheduler.entity.SchedulerTask;
import com.scheduler.mapper.SchedulerTaskMapper;
import com.scheduler.service.ISchedulerTaskService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.CronExpression;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.text.ParseException;

/**
 * 任务信息 Service 实现类
 * 实现任务相关的业务逻辑
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Slf4j
@Service
public class SchedulerTaskServiceImpl extends ServiceImpl<SchedulerTaskMapper, SchedulerTask> 
        implements ISchedulerTaskService {

    @Autowired
    private TaskSchedulerManager taskSchedulerManager;

    /**
     * 分页查询任务列表
     * 
     * @param page 分页参数
     * @param taskName 任务名称（模糊查询）
     * @param taskGroup 任务组
     * @param status 状态
     * @return 分页结果
     */
    @Override
    public Page<SchedulerTask> pageTasks(Page<SchedulerTask> page, String taskName, String taskGroup, Integer status) {
        LambdaQueryWrapper<SchedulerTask> wrapper = new LambdaQueryWrapper<>();
        
        // 条件查询
        if (StringUtils.hasText(taskName)) {
            wrapper.like(SchedulerTask::getTaskName, taskName);
        }
        
        if (StringUtils.hasText(taskGroup)) {
            wrapper.eq(SchedulerTask::getTaskGroup, taskGroup);
        }
        
        if (status != null) {
            wrapper.eq(SchedulerTask::getStatus, status);
        }
        
        // 按创建时间倒序排列
        wrapper.orderByDesc(SchedulerTask::getCreateTime);
        
        return this.page(page, wrapper);
    }

    /**
     * 启动任务
     * 
     * @param taskId 任务ID
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean startTask(Long taskId) {
        // 获取任务信息
        SchedulerTask task = this.getById(taskId);
        if (task == null) {
            log.error("启动任务失败，任务不存在，任务ID：{}", taskId);
            return false;
        }
        
        // 检查任务状态
        if (task.getStatus() == TaskConstants.TaskStatus.RUNNING) {
            log.warn("任务已在运行中，无需再次启动，任务ID：{}", taskId);
            return true;
        }
        
        // 检查任务是否已存在于调度器中
        boolean exists = taskSchedulerManager.checkTaskExists(task.getTaskName(), task.getTaskGroup());
        if (exists) {
            // 如果存在，先删除旧的任务
            taskSchedulerManager.deleteTask(task);
        }
        
        // 创建并启动任务
        boolean success = taskSchedulerManager.createAndStartTask(task);
        if (!success) {
            log.error("创建并启动任务失败，任务ID：{}", taskId);
            return false;
        }
        
        // 更新任务状态为运行
        task.setStatus(TaskConstants.TaskStatus.RUNNING);
        this.updateById(task);
        
        log.info("任务启动成功，任务ID：{}，任务名称：{}", taskId, task.getTaskName());
        
        return true;
    }

    /**
     * 停止任务
     * 
     * @param taskId 任务ID
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean stopTask(Long taskId) {
        // 获取任务信息
        SchedulerTask task = this.getById(taskId);
        if (task == null) {
            log.error("停止任务失败，任务不存在，任务ID：{}", taskId);
            return false;
        }
        
        // 检查任务状态
        if (task.getStatus() == TaskConstants.TaskStatus.STOPPED) {
            log.warn("任务已停止，无需再次停止，任务ID：{}", taskId);
            return true;
        }
        
        // 暂停并删除任务
        boolean success = taskSchedulerManager.deleteTask(task);
        if (!success) {
            log.warn("删除任务失败，可能任务已不存在，任务ID：{}", taskId);
        }
        
        // 更新任务状态为停止
        task.setStatus(TaskConstants.TaskStatus.STOPPED);
        this.updateById(task);
        
        log.info("任务停止成功，任务ID：{}，任务名称：{}", taskId, task.getTaskName());
        
        return true;
    }

    /**
     * 立即执行任务
     * 
     * @param taskId 任务ID
     * @return 是否成功
     */
    @Override
    public boolean runTaskNow(Long taskId) {
        // 获取任务信息
        SchedulerTask task = this.getById(taskId);
        if (task == null) {
            log.error("立即执行任务失败，任务不存在，任务ID：{}", taskId);
            return false;
        }
        
        // 检查任务是否已存在于调度器中
        boolean exists = taskSchedulerManager.checkTaskExists(task.getTaskName(), task.getTaskGroup());
        if (!exists) {
            // 如果不存在，先创建任务
            boolean created = taskSchedulerManager.createAndStartTask(task);
            if (!created) {
                log.error("创建任务失败，任务ID：{}", taskId);
                return false;
            }
        }
        
        // 立即执行任务
        boolean success = taskSchedulerManager.runTaskNow(task);
        
        if (success) {
            log.info("任务立即执行成功，任务ID：{}，任务名称：{}", taskId, task.getTaskName());
        } else {
            log.error("任务立即执行失败，任务ID：{}", taskId);
        }
        
        return success;
    }

    /**
     * 验证 Cron 表达式
     * 
     * @param cronExpression Cron 表达式
     * @return 是否有效
     */
    @Override
    public boolean validateCronExpression(String cronExpression) {
        if (!StringUtils.hasText(cronExpression)) {
            return false;
        }
        
        try {
            // 使用 Quartz 的 CronExpression 类验证
            return CronExpression.isValidExpression(cronExpression);
        } catch (Exception e) {
            log.warn("Cron 表达式验证失败，表达式：{}", cronExpression, e);
            return false;
        }
    }

    /**
     * 检查任务名称是否唯一
     * 
     * @param task 任务信息
     * @return 是否唯一
     */
    @Override
    public boolean checkTaskNameUnique(SchedulerTask task) {
        LambdaQueryWrapper<SchedulerTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SchedulerTask::getTaskName, task.getTaskName())
                .eq(SchedulerTask::getTaskGroup, task.getTaskGroup());
        
        // 如果是更新操作，排除自身
        if (task.getId() != null) {
            wrapper.ne(SchedulerTask::getId, task.getId());
        }
        
        return this.count(wrapper) == 0;
    }

    /**
     * 删除任务（物理删除）
     * 
     * @param taskId 任务ID
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteTask(Long taskId) {
        // 获取任务信息
        SchedulerTask task = this.getById(taskId);
        if (task == null) {
            log.error("删除任务失败，任务不存在，任务ID：{}", taskId);
            return false;
        }
        
        // 先停止任务
        if (task.getStatus() == TaskConstants.TaskStatus.RUNNING) {
            boolean stopped = this.stopTask(taskId);
            if (!stopped) {
                log.warn("停止任务失败，继续执行删除操作，任务ID：{}", taskId);
            }
        }
        
        // 从调度器中删除任务
        taskSchedulerManager.deleteTask(task);
        
        // 物理删除任务
        boolean success = this.removeById(taskId);
        
        if (success) {
            log.info("任务删除成功，任务ID：{}，任务名称：{}", taskId, task.getTaskName());
        } else {
            log.error("任务删除失败，任务ID：{}", taskId);
        }
        
        return success;
    }
}
