package com.scheduler.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scheduler.entity.SchedulerTask;

/**
 * 任务信息 Service 接口
 * 继承 IService，提供基本的 CRUD 操作
 * 额外添加了任务调度相关的业务方法
 * 
 * @author scheduler
 * @version 1.0.0
 */
public interface ISchedulerTaskService extends IService<SchedulerTask> {

    /**
     * 分页查询任务列表
     * 
     * @param page 分页参数
     * @param taskName 任务名称（模糊查询）
     * @param taskGroup 任务组
     * @param status 状态
     * @return 分页结果
     */
    Page<SchedulerTask> pageTasks(Page<SchedulerTask> page, String taskName, String taskGroup, Integer status);

    /**
     * 启动任务
     * 
     * @param taskId 任务ID
     * @return 是否成功
     */
    boolean startTask(Long taskId);

    /**
     * 停止任务
     * 
     * @param taskId 任务ID
     * @return 是否成功
     */
    boolean stopTask(Long taskId);

    /**
     * 立即执行任务
     * 
     * @param taskId 任务ID
     * @return 是否成功
     */
    boolean runTaskNow(Long taskId);

    /**
     * 验证 Cron 表达式
     * 
     * @param cronExpression Cron 表达式
     * @return 是否有效
     */
    boolean validateCronExpression(String cronExpression);

    /**
     * 检查任务名称是否唯一
     * 
     * @param task 任务信息
     * @return 是否唯一
     */
    boolean checkTaskNameUnique(SchedulerTask task);

    /**
     * 删除任务（物理删除）
     * 
     * @param taskId 任务ID
     * @return 是否成功
     */
    boolean deleteTask(Long taskId);
}
