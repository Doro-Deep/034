package com.scheduler.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.scheduler.entity.SchedulerTaskDependency;

import java.util.List;

/**
 * 任务依赖关系 Service 接口
 * 继承 IService，提供基本的 CRUD 操作
 * 额外添加了任务依赖相关的业务方法
 * 
 * @author scheduler
 * @version 1.0.0
 */
public interface ISchedulerTaskDependencyService extends IService<SchedulerTaskDependency> {

    /**
     * 获取任务的前置依赖列表
     * 
     * @param taskId 任务ID
     * @return 前置依赖列表
     */
    List<SchedulerTaskDependency> getPreDependencies(Long taskId);

    /**
     * 获取依赖于该任务的任务列表
     * 
     * @param taskId 任务ID
     * @return 依赖任务列表
     */
    List<SchedulerTaskDependency> getPostDependencies(Long taskId);

    /**
     * 检查任务依赖是否存在循环
     * 
     * @param taskId 任务ID
     * @param preTaskId 前置任务ID
     * @return 是否存在循环
     */
    boolean checkCircularDependency(Long taskId, Long preTaskId);

    /**
     * 添加任务依赖
     * 
     * @param taskId 任务ID
     * @param preTaskId 前置任务ID
     * @param dependencyType 依赖类型
     * @return 是否成功
     */
    boolean addDependency(Long taskId, Long preTaskId, Integer dependencyType);

    /**
     * 移除任务依赖
     * 
     * @param taskId 任务ID
     * @param preTaskId 前置任务ID
     * @return 是否成功
     */
    boolean removeDependency(Long taskId, Long preTaskId);

    /**
     * 检查前置任务是否完成
     * 
     * @param taskId 任务ID
     * @return 是否可以执行（前置任务已完成）
     */
    boolean checkPreTasksCompleted(Long taskId);
}
