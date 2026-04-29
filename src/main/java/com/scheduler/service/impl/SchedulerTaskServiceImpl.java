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
     * 职责：将任务加入调度器，并更新数据库状态为 RUNNING
     * 说明：createAndStartTask 内部已包含分布式锁保护，确保检查-删除-创建的原子性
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
        
        // 创建并启动任务（内部已加分布式锁，确保原子性）
        // createAndStartTask 会自动：检查是否存在 -> 存在则删除 -> 创建新任务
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
     * 职责：从调度器中移除任务，并更新数据库状态为 STOPPED
     * 说明：使用 deleteTaskFromScheduler 只从调度器删除，不影响其他逻辑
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
        
        // 从调度器中删除任务（只操作调度器，不更新数据库状态）
        // 使用 deleteTaskFromScheduler，内部已加分布式锁
        boolean schedulerDeleted = taskSchedulerManager.deleteTaskFromScheduler(
                task.getTaskName(), task.getTaskGroup());
        
        if (!schedulerDeleted) {
            log.warn("从调度器删除任务失败或任务已不存在，任务ID：{}", taskId);
            // 即使调度器删除失败，仍继续更新数据库状态，保持状态一致性
        }
        
        // 更新任务状态为停止
        task.setStatus(TaskConstants.TaskStatus.STOPPED);
        this.updateById(task);
        
        log.info("任务停止成功，任务ID：{}，任务名称：{}", taskId, task.getTaskName());
        
        return true;
    }

    /**
     * 立即执行任务
     * 职责：立即触发一次任务执行
     * 重要：如果任务不在调度器中，会先启动任务（更新数据库状态为 RUNNING），确保状态一致
     * 避免：临时创建到调度器但不更新数据库状态，导致后续状态不一致
     * 
     * @param taskId 任务ID
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean runTaskNow(Long taskId) {
        // 获取任务信息
        SchedulerTask task = this.getById(taskId);
        if (task == null) {
            log.error("立即执行任务失败，任务不存在，任务ID：{}", taskId);
            return false;
        }
        
        // 检查任务是否已存在于调度器中
        boolean existsInScheduler = taskSchedulerManager.checkTaskExists(task.getTaskName(), task.getTaskGroup());
        boolean isRunningInDb = task.getStatus() == TaskConstants.TaskStatus.RUNNING;
        
        // 状态不一致检查和修复
        if (isRunningInDb && !existsInScheduler) {
            // 数据库状态是 RUNNING，但调度器中不存在任务
            // 这种情况可能是调度器重启或其他异常导致的
            // 需要重新创建任务到调度器
            log.warn("检测到状态不一致：数据库状态为 RUNNING，但调度器中不存在任务，任务ID：{}", taskId);
            boolean created = taskSchedulerManager.createAndStartTask(task);
            if (!created) {
                log.error("修复状态不一致失败，无法创建任务到调度器，任务ID：{}", taskId);
                return false;
            }
            log.info("状态不一致已修复，任务已重新创建到调度器，任务ID：{}", taskId);
        } else if (!isRunningInDb) {
            // 数据库状态不是 RUNNING
            if (existsInScheduler) {
                // 调度器中存在任务，但数据库状态不是 RUNNING
                // 这种情况也属于状态不一致，需要清理调度器中的任务
                log.warn("检测到状态不一致：数据库状态不是 RUNNING，但调度器中存在任务，任务ID：{}", taskId);
                taskSchedulerManager.deleteTaskFromScheduler(task.getTaskName(), task.getTaskGroup());
                log.info("状态不一致已修复，已从调度器删除任务，任务ID：{}", taskId);
            }
            
            // 用户想立即执行任务，但任务未启动
            // 方案：先启动任务（更新数据库状态为 RUNNING，创建到调度器），然后立即执行
            // 这样可以确保：
            // 1. 数据库状态和调度器状态一致
            // 2. 任务会被正常调度
            // 3. 用户可以看到任务是 RUNNING 状态
            log.info("任务未启动，先启动任务再立即执行，任务ID：{}", taskId);
            
            // 启动任务（会更新数据库状态为 RUNNING，并创建到调度器）
            boolean started = this.startTask(taskId);
            if (!started) {
                log.error("启动任务失败，无法立即执行，任务ID：{}", taskId);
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
     * 职责：从调度器中移除任务（如果存在），并从数据库中物理删除任务
     * 与 stopTask 的区别：
     * - stopTask：只停止调度，任务仍在数据库中，状态为 STOPPED
     * - deleteTask：彻底删除，调度器和数据库中都不存在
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
        
        // 从调度器中删除任务（如果存在）
        // 注意：不调用 stopTask，因为 stopTask 会更新数据库状态为 STOPPED
        // 而我们要的是彻底删除，不是停止
        boolean schedulerDeleted = taskSchedulerManager.deleteTaskFromScheduler(
                task.getTaskName(), task.getTaskGroup());
        
        if (!schedulerDeleted) {
            log.warn("从调度器删除任务失败或任务已不存在，继续执行数据库删除，任务ID：{}", taskId);
        }
        
        // 物理删除任务（从数据库删除）
        boolean success = this.removeById(taskId);
        
        if (success) {
            log.info("任务删除成功，任务ID：{}，任务名称：{}", taskId, task.getTaskName());
        } else {
            log.error("任务删除失败，任务ID：{}", taskId);
        }
        
        return success;
    }
}
