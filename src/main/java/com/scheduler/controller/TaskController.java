package com.scheduler.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scheduler.common.Result;
import com.scheduler.entity.SchedulerTask;
import com.scheduler.entity.SchedulerTaskDependency;
import com.scheduler.entity.SchedulerTaskLog;
import com.scheduler.exception.BusinessException;
import com.scheduler.service.ISchedulerTaskDependencyService;
import com.scheduler.service.ISchedulerTaskLogService;
import com.scheduler.service.ISchedulerTaskService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务管理控制器
 * 提供任务相关的 RESTful API 接口
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Api(tags = "任务管理接口")
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    @Autowired
    private ISchedulerTaskService taskService;

    @Autowired
    private ISchedulerTaskLogService taskLogService;

    @Autowired
    private ISchedulerTaskDependencyService taskDependencyService;

    /**
     * 分页查询任务列表
     */
    @ApiOperation("分页查询任务列表")
    @GetMapping
    @PreAuthorize("hasAuthority('task:list:query')")
    public Result<Page<SchedulerTask>> pageTasks(
            @ApiParam("页码") @RequestParam(defaultValue = "1") Integer current,
            @ApiParam("每页大小") @RequestParam(defaultValue = "10") Integer size,
            @ApiParam("任务名称（模糊查询）") @RequestParam(required = false) String taskName,
            @ApiParam("任务组") @RequestParam(required = false) String taskGroup,
            @ApiParam("状态") @RequestParam(required = false) Integer status) {
        
        Page<SchedulerTask> page = new Page<>(current, size);
        Page<SchedulerTask> result = taskService.pageTasks(page, taskName, taskGroup, status);
        return Result.success(result);
    }

    /**
     * 根据ID查询任务详情
     */
    @ApiOperation("根据ID查询任务详情")
    @GetMapping("/{taskId}")
    @PreAuthorize("hasAuthority('task:list:query')")
    public Result<SchedulerTask> getTaskById(@ApiParam("任务ID") @PathVariable Long taskId) {
        SchedulerTask task = taskService.getById(taskId);
        if (task == null) {
            throw new BusinessException("任务不存在");
        }
        return Result.success(task);
    }

    /**
     * 创建任务
     */
    @ApiOperation("创建任务")
    @PostMapping
    @PreAuthorize("hasAuthority('task:list:add')")
    public Result<SchedulerTask> createTask(@ApiParam("任务信息") @Valid @RequestBody SchedulerTask task) {
        // 验证任务名称是否唯一
        if (!taskService.checkTaskNameUnique(task)) {
            throw new BusinessException("任务名称已存在");
        }
        
        // 验证 Cron 表达式（如果是 Cron 类型任务）
        if (task.getTaskType() != null && task.getTaskType() == 1) {
            if (!taskService.validateCronExpression(task.getCronExpression())) {
                throw new BusinessException("Cron 表达式无效");
            }
        }
        
        // 保存任务
        taskService.save(task);
        
        // 如果状态为运行，则启动任务
        if (task.getStatus() != null && task.getStatus() == 1) {
            taskService.startTask(task.getId());
        }
        
        return Result.success(task, "任务创建成功");
    }

    /**
     * 更新任务
     */
    @ApiOperation("更新任务")
    @PutMapping("/{taskId}")
    @PreAuthorize("hasAuthority('task:list:edit')")
    public Result<SchedulerTask> updateTask(
            @ApiParam("任务ID") @PathVariable Long taskId,
            @ApiParam("任务信息") @Valid @RequestBody SchedulerTask task) {
        
        // 检查任务是否存在
        SchedulerTask existingTask = taskService.getById(taskId);
        if (existingTask == null) {
            throw new BusinessException("任务不存在");
        }
        
        // 设置任务ID
        task.setId(taskId);
        
        // 验证任务名称是否唯一
        if (!taskService.checkTaskNameUnique(task)) {
            throw new BusinessException("任务名称已存在");
        }
        
        // 验证 Cron 表达式（如果是 Cron 类型任务）
        if (task.getTaskType() != null && task.getTaskType() == 1) {
            if (!taskService.validateCronExpression(task.getCronExpression())) {
                throw new BusinessException("Cron 表达式无效");
            }
        }
        
        // 如果任务状态发生变化，需要重新调度
        boolean statusChanged = !existingTask.getStatus().equals(task.getStatus());
        
        // 更新任务
        taskService.updateById(task);
        
        // 如果状态发生变化，重新调度
        if (statusChanged) {
            if (task.getStatus() == 1) {
                // 状态变为运行，启动任务
                taskService.startTask(taskId);
            } else {
                // 状态变为停止，停止任务
                taskService.stopTask(taskId);
            }
        }
        
        return Result.success(task, "任务更新成功");
    }

    /**
     * 删除任务
     */
    @ApiOperation("删除任务")
    @DeleteMapping("/{taskId}")
    @PreAuthorize("hasAuthority('task:list:delete')")
    public Result<Void> deleteTask(@ApiParam("任务ID") @PathVariable Long taskId) {
        boolean success = taskService.deleteTask(taskId);
        if (success) {
            return Result.success("任务删除成功");
        } else {
            throw new BusinessException("任务删除失败");
        }
    }

    /**
     * 启动任务
     */
    @ApiOperation("启动任务")
    @PostMapping("/{taskId}/start")
    @PreAuthorize("hasAuthority('task:list:start')")
    public Result<Void> startTask(@ApiParam("任务ID") @PathVariable Long taskId) {
        boolean success = taskService.startTask(taskId);
        if (success) {
            return Result.success("任务启动成功");
        } else {
            throw new BusinessException("任务启动失败");
        }
    }

    /**
     * 停止任务
     */
    @ApiOperation("停止任务")
    @PostMapping("/{taskId}/stop")
    @PreAuthorize("hasAuthority('task:list:stop')")
    public Result<Void> stopTask(@ApiParam("任务ID") @PathVariable Long taskId) {
        boolean success = taskService.stopTask(taskId);
        if (success) {
            return Result.success("任务停止成功");
        } else {
            throw new BusinessException("任务停止失败");
        }
    }

    /**
     * 立即执行任务
     */
    @ApiOperation("立即执行任务")
    @PostMapping("/{taskId}/run")
    @PreAuthorize("hasAuthority('task:list:run')")
    public Result<Void> runTaskNow(@ApiParam("任务ID") @PathVariable Long taskId) {
        boolean success = taskService.runTaskNow(taskId);
        if (success) {
            return Result.success("任务已触发执行");
        } else {
            throw new BusinessException("任务触发失败");
        }
    }

    /**
     * 验证 Cron 表达式
     */
    @ApiOperation("验证 Cron 表达式")
    @PostMapping("/validate-cron")
    public Result<Map<String, Object>> validateCronExpression(
            @ApiParam("Cron 表达式") @RequestParam String cronExpression) {
        
        boolean valid = taskService.validateCronExpression(cronExpression);
        
        Map<String, Object> result = new HashMap<>();
        result.put("valid", valid);
        result.put("cronExpression", cronExpression);
        
        if (valid) {
            return Result.success(result, "Cron 表达式有效");
        } else {
            return Result.success(result, "Cron 表达式无效");
        }
    }

    /**
     * 分页查询任务执行日志
     */
    @ApiOperation("分页查询任务执行日志")
    @GetMapping("/{taskId}/logs")
    @PreAuthorize("hasAuthority('task:log:query')")
    public Result<Page<SchedulerTaskLog>> pageTaskLogs(
            @ApiParam("任务ID") @PathVariable Long taskId,
            @ApiParam("页码") @RequestParam(defaultValue = "1") Integer current,
            @ApiParam("每页大小") @RequestParam(defaultValue = "10") Integer size,
            @ApiParam("执行状态") @RequestParam(required = false) Integer executionStatus,
            @ApiParam("开始时间") @RequestParam(required = false) 
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @ApiParam("结束时间") @RequestParam(required = false) 
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        
        Page<SchedulerTaskLog> page = new Page<>(current, size);
        Page<SchedulerTaskLog> result = taskLogService.pageTaskLogs(
                page, taskId, null, executionStatus, startTime, endTime);
        return Result.success(result);
    }

    /**
     * 获取任务统计信息
     */
    @ApiOperation("获取任务统计信息")
    @GetMapping("/{taskId}/statistics")
    @PreAuthorize("hasAuthority('task:list:query')")
    public Result<Map<String, Object>> getTaskStatistics(@ApiParam("任务ID") @PathVariable Long taskId) {
        Map<String, Object> statistics = taskLogService.statisticsTaskExecution(taskId);
        return Result.success(statistics);
    }

    /**
     * 获取任务的前置依赖列表
     */
    @ApiOperation("获取任务的前置依赖列表")
    @GetMapping("/{taskId}/dependencies/pre")
    @PreAuthorize("hasAuthority('task:list:query')")
    public Result<List<SchedulerTaskDependency>> getPreDependencies(@ApiParam("任务ID") @PathVariable Long taskId) {
        List<SchedulerTaskDependency> dependencies = taskDependencyService.getPreDependencies(taskId);
        return Result.success(dependencies);
    }

    /**
     * 获取依赖于该任务的任务列表
     */
    @ApiOperation("获取依赖于该任务的任务列表")
    @GetMapping("/{taskId}/dependencies/post")
    @PreAuthorize("hasAuthority('task:list:query')")
    public Result<List<SchedulerTaskDependency>> getPostDependencies(@ApiParam("任务ID") @PathVariable Long taskId) {
        List<SchedulerTaskDependency> dependencies = taskDependencyService.getPostDependencies(taskId);
        return Result.success(dependencies);
    }

    /**
     * 添加任务依赖
     */
    @ApiOperation("添加任务依赖")
    @PostMapping("/{taskId}/dependencies")
    @PreAuthorize("hasAuthority('task:list:edit')")
    public Result<Void> addDependency(
            @ApiParam("任务ID") @PathVariable Long taskId,
            @ApiParam("前置任务ID") @RequestParam Long preTaskId,
            @ApiParam("依赖类型（1-成功依赖，2-完成依赖）") @RequestParam(defaultValue = "1") Integer dependencyType) {
        
        // 检查是否是自身依赖
        if (taskId.equals(preTaskId)) {
            throw new BusinessException("不能添加自身作为依赖");
        }
        
        boolean success = taskDependencyService.addDependency(taskId, preTaskId, dependencyType);
        if (success) {
            return Result.success("任务依赖添加成功");
        } else {
            throw new BusinessException("任务依赖添加失败（可能存在循环依赖）");
        }
    }

    /**
     * 移除任务依赖
     */
    @ApiOperation("移除任务依赖")
    @DeleteMapping("/{taskId}/dependencies/{preTaskId}")
    @PreAuthorize("hasAuthority('task:list:edit')")
    public Result<Void> removeDependency(
            @ApiParam("任务ID") @PathVariable Long taskId,
            @ApiParam("前置任务ID") @PathVariable Long preTaskId) {
        
        boolean success = taskDependencyService.removeDependency(taskId, preTaskId);
        if (success) {
            return Result.success("任务依赖移除成功");
        } else {
            throw new BusinessException("任务依赖移除失败");
        }
    }
}
