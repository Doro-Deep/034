package com.scheduler.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scheduler.core.TaskConstants;
import com.scheduler.entity.SchedulerTask;
import com.scheduler.entity.SchedulerTaskDependency;
import com.scheduler.entity.SchedulerTaskLog;
import com.scheduler.mapper.SchedulerTaskDependencyMapper;
import com.scheduler.mapper.SchedulerTaskLogMapper;
import com.scheduler.mapper.SchedulerTaskMapper;
import com.scheduler.service.ISchedulerTaskDependencyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 任务依赖关系 Service 实现类
 * 实现任务依赖相关的业务逻辑
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Slf4j
@Service
public class SchedulerTaskDependencyServiceImpl extends ServiceImpl<SchedulerTaskDependencyMapper, SchedulerTaskDependency> 
        implements ISchedulerTaskDependencyService {

    @Autowired
    private SchedulerTaskMapper taskMapper;

    @Autowired
    private SchedulerTaskLogMapper taskLogMapper;

    /**
     * 获取任务的前置依赖列表
     * 
     * @param taskId 任务ID
     * @return 前置依赖列表
     */
    @Override
    public List<SchedulerTaskDependency> getPreDependencies(Long taskId) {
        LambdaQueryWrapper<SchedulerTaskDependency> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SchedulerTaskDependency::getTaskId, taskId);
        return this.list(wrapper);
    }

    /**
     * 获取依赖于该任务的任务列表
     * 
     * @param taskId 任务ID
     * @return 依赖任务列表
     */
    @Override
    public List<SchedulerTaskDependency> getPostDependencies(Long taskId) {
        LambdaQueryWrapper<SchedulerTaskDependency> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SchedulerTaskDependency::getPreTaskId, taskId);
        return this.list(wrapper);
    }

    /**
     * 检查任务依赖是否存在循环
     * 
     * @param taskId 任务ID
     * @param preTaskId 前置任务ID
     * @return 是否存在循环
     */
    @Override
    public boolean checkCircularDependency(Long taskId, Long preTaskId) {
        // 使用深度优先搜索（DFS）检查是否存在循环依赖
        Set<Long> visited = new HashSet<>();
        Set<Long> recursionStack = new HashSet<>();
        
        // 构建依赖图
        Map<Long, List<Long>> dependencyGraph = buildDependencyGraph();
        
        // 添加新的依赖关系
        dependencyGraph.computeIfAbsent(taskId, k -> new ArrayList<>()).add(preTaskId);
        
        // 检查循环
        boolean hasCycle = hasCycle(taskId, dependencyGraph, visited, recursionStack);
        
        if (hasCycle) {
            log.warn("检测到循环依赖，任务ID：{}，前置任务ID：{}", taskId, preTaskId);
        }
        
        return hasCycle;
    }

    /**
     * 添加任务依赖
     * 
     * @param taskId 任务ID
     * @param preTaskId 前置任务ID
     * @param dependencyType 依赖类型
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addDependency(Long taskId, Long preTaskId, Integer dependencyType) {
        // 检查任务是否存在
        SchedulerTask task = taskMapper.selectById(taskId);
        SchedulerTask preTask = taskMapper.selectById(preTaskId);
        
        if (task == null) {
            log.error("添加任务依赖失败，任务不存在，任务ID：{}", taskId);
            return false;
        }
        
        if (preTask == null) {
            log.error("添加任务依赖失败，前置任务不存在，前置任务ID：{}", preTaskId);
            return false;
        }
        
        // 检查是否存在循环依赖
        if (checkCircularDependency(taskId, preTaskId)) {
            log.error("添加任务依赖失败，存在循环依赖，任务ID：{}，前置任务ID：{}", taskId, preTaskId);
            return false;
        }
        
        // 检查依赖是否已存在
        LambdaQueryWrapper<SchedulerTaskDependency> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SchedulerTaskDependency::getTaskId, taskId)
                .eq(SchedulerTaskDependency::getPreTaskId, preTaskId);
        
        if (this.count(wrapper) > 0) {
            log.warn("任务依赖已存在，任务ID：{}，前置任务ID：{}", taskId, preTaskId);
            return true;
        }
        
        // 创建依赖关系
        SchedulerTaskDependency dependency = new SchedulerTaskDependency();
        dependency.setTaskId(taskId);
        dependency.setPreTaskId(preTaskId);
        dependency.setDependencyType(dependencyType);
        
        boolean success = this.save(dependency);
        
        if (success) {
            log.info("添加任务依赖成功，任务ID：{}，前置任务ID：{}，依赖类型：{}", 
                    taskId, preTaskId, dependencyType);
        } else {
            log.error("添加任务依赖失败，任务ID：{}，前置任务ID：{}", taskId, preTaskId);
        }
        
        return success;
    }

    /**
     * 移除任务依赖
     * 
     * @param taskId 任务ID
     * @param preTaskId 前置任务ID
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeDependency(Long taskId, Long preTaskId) {
        LambdaQueryWrapper<SchedulerTaskDependency> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SchedulerTaskDependency::getTaskId, taskId)
                .eq(SchedulerTaskDependency::getPreTaskId, preTaskId);
        
        boolean success = this.remove(wrapper);
        
        if (success) {
            log.info("移除任务依赖成功，任务ID：{}，前置任务ID：{}", taskId, preTaskId);
        } else {
            log.warn("移除任务依赖失败或依赖不存在，任务ID：{}，前置任务ID：{}", taskId, preTaskId);
        }
        
        return success;
    }

    /**
     * 检查前置任务是否完成
     * 
     * @param taskId 任务ID
     * @return 是否可以执行（前置任务已完成）
     */
    @Override
    public boolean checkPreTasksCompleted(Long taskId) {
        // 获取任务的所有前置依赖
        List<SchedulerTaskDependency> dependencies = getPreDependencies(taskId);
        
        if (dependencies.isEmpty()) {
            // 没有前置依赖，可以执行
            return true;
        }
        
        // 检查每个前置依赖
        for (SchedulerTaskDependency dependency : dependencies) {
            Long preTaskId = dependency.getPreTaskId();
            Integer dependencyType = dependency.getDependencyType();
            
            // 获取前置任务的最近执行记录
            LambdaQueryWrapper<SchedulerTaskLog> logWrapper = new LambdaQueryWrapper<>();
            logWrapper.eq(SchedulerTaskLog::getTaskId, preTaskId)
                    .orderByDesc(SchedulerTaskLog::getTriggerTime)
                    .last("LIMIT 1");
            
            SchedulerTaskLog preTaskLog = taskLogMapper.selectOne(logWrapper);
            
            if (preTaskLog == null) {
                // 前置任务从未执行过，不能执行当前任务
                log.warn("前置任务从未执行过，当前任务不能执行，任务ID：{}，前置任务ID：{}", taskId, preTaskId);
                return false;
            }
            
            // 根据依赖类型检查
            if (dependencyType == TaskConstants.DependencyType.SUCCESS) {
                // 成功依赖：前置任务必须执行成功
                if (preTaskLog.getExecutionStatus() != TaskConstants.ExecutionStatus.SUCCESS) {
                    log.warn("前置任务执行未成功，当前任务不能执行，任务ID：{}，前置任务ID：{}，前置任务状态：{}", 
                            taskId, preTaskId, preTaskLog.getExecutionStatus());
                    return false;
                }
            } else if (dependencyType == TaskConstants.DependencyType.COMPLETION) {
                // 完成依赖：前置任务必须执行完成（无论成功失败）
                if (preTaskLog.getExecutionStatus() == TaskConstants.ExecutionStatus.PENDING || 
                    preTaskLog.getExecutionStatus() == TaskConstants.ExecutionStatus.RUNNING) {
                    log.warn("前置任务尚未执行完成，当前任务不能执行，任务ID：{}，前置任务ID：{}，前置任务状态：{}", 
                            taskId, preTaskId, preTaskLog.getExecutionStatus());
                    return false;
                }
            }
        }
        
        // 所有前置依赖都满足条件
        log.info("所有前置任务依赖都满足条件，当前任务可以执行，任务ID：{}", taskId);
        return true;
    }

    /**
     * 构建依赖图
     * 
     * @return 依赖图（Map<任务ID, 前置任务ID列表>）
     */
    private Map<Long, List<Long>> buildDependencyGraph() {
        Map<Long, List<Long>> dependencyGraph = new HashMap<>();
        
        // 获取所有依赖关系
        List<SchedulerTaskDependency> allDependencies = this.list();
        
        for (SchedulerTaskDependency dependency : allDependencies) {
            Long taskId = dependency.getTaskId();
            Long preTaskId = dependency.getPreTaskId();
            
            dependencyGraph.computeIfAbsent(taskId, k -> new ArrayList<>()).add(preTaskId);
        }
        
        return dependencyGraph;
    }

    /**
     * 使用DFS检查是否存在循环
     * 
     * @param taskId 当前任务ID
     * @param dependencyGraph 依赖图
     * @param visited 已访问的节点
     * @param recursionStack 递归栈（用于检测循环）
     * @return 是否存在循环
     */
    private boolean hasCycle(Long taskId, Map<Long, List<Long>> dependencyGraph, 
                              Set<Long> visited, Set<Long> recursionStack) {
        // 如果当前节点在递归栈中，说明存在循环
        if (recursionStack.contains(taskId)) {
            return true;
        }
        
        // 如果已经访问过，且不在递归栈中，说明没有循环
        if (visited.contains(taskId)) {
            return false;
        }
        
        // 标记为已访问并加入递归栈
        visited.add(taskId);
        recursionStack.add(taskId);
        
        // 检查所有前置依赖
        List<Long> preTasks = dependencyGraph.getOrDefault(taskId, new ArrayList<>());
        for (Long preTaskId : preTasks) {
            if (hasCycle(preTaskId, dependencyGraph, visited, recursionStack)) {
                return true;
            }
        }
        
        // 从递归栈中移除
        recursionStack.remove(taskId);
        
        return false;
    }
}
