package com.scheduler.service;

import com.scheduler.entity.SchedulerTaskLog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * 任务状态推送服务
 * 用于通过 WebSocket 实时推送任务执行状态
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Slf4j
@Service
public class TaskStatusPushService {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 推送任务开始执行
     * 
     * @param taskLog 任务日志
     */
    public void pushTaskStart(SchedulerTaskLog taskLog) {
        Map<String, Object> message = buildTaskStatusMessage(taskLog, "START");
        // 推送到所有订阅者
        messagingTemplate.convertAndSend("/topic/task/status", message);
        log.debug("推送任务开始执行状态，任务ID：{}，任务名称：{}", taskLog.getTaskId(), taskLog.getTaskName());
    }

    /**
     * 推送任务执行完成
     * 
     * @param taskLog 任务日志
     */
    public void pushTaskComplete(SchedulerTaskLog taskLog) {
        Map<String, Object> message = buildTaskStatusMessage(taskLog, "COMPLETE");
        // 推送到所有订阅者
        messagingTemplate.convertAndSend("/topic/task/status", message);
        log.debug("推送任务执行完成状态，任务ID：{}，任务名称：{}", taskLog.getTaskId(), taskLog.getTaskName());
    }

    /**
     * 推送任务执行失败
     * 
     * @param taskLog 任务日志
     */
    public void pushTaskFailed(SchedulerTaskLog taskLog) {
        Map<String, Object> message = buildTaskStatusMessage(taskLog, "FAILED");
        // 推送到所有订阅者
        messagingTemplate.convertAndSend("/topic/task/status", message);
        log.debug("推送任务执行失败状态，任务ID：{}，任务名称：{}", taskLog.getTaskId(), taskLog.getTaskName());
    }

    /**
     * 推送告警信息
     * 
     * @param taskLog 任务日志
     * @param alertType 告警类型
     * @param alertTitle 告警标题
     * @param alertContent 告警内容
     */
    public void pushAlert(SchedulerTaskLog taskLog, Integer alertType, String alertTitle, String alertContent) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "ALERT");
        message.put("taskId", taskLog.getTaskId());
        message.put("taskName", taskLog.getTaskName());
        message.put("taskGroup", taskLog.getTaskGroup());
        message.put("alertType", alertType);
        message.put("alertTitle", alertTitle);
        message.put("alertContent", alertContent);
        message.put("timestamp", System.currentTimeMillis());
        
        // 推送到所有订阅者
        messagingTemplate.convertAndSend("/topic/task/alert", message);
        log.debug("推送告警信息，任务ID：{}，告警类型：{}，告警标题：{}", taskLog.getTaskId(), alertType, alertTitle);
    }

    /**
     * 构建任务状态消息
     * 
     * @param taskLog 任务日志
     * @param status 状态（START/COMPLETE/FAILED）
     * @return 消息Map
     */
    private Map<String, Object> buildTaskStatusMessage(SchedulerTaskLog taskLog, String status) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "TASK_STATUS");
        message.put("taskId", taskLog.getTaskId());
        message.put("taskName", taskLog.getTaskName());
        message.put("taskGroup", taskLog.getTaskGroup());
        message.put("status", status);
        message.put("executionStatus", taskLog.getExecutionStatus());
        message.put("triggerTime", taskLog.getTriggerTime() != null ? 
                taskLog.getTriggerTime().format(FORMATTER) : null);
        message.put("executionMillis", taskLog.getExecutionMillis());
        message.put("errorMsg", taskLog.getErrorMsg());
        message.put("timestamp", System.currentTimeMillis());
        
        return message;
    }

    /**
     * 推送任务统计信息
     * 
     * @param statistics 统计信息
     */
    public void pushStatistics(Map<String, Object> statistics) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "STATISTICS");
        message.put("statistics", statistics);
        message.put("timestamp", System.currentTimeMillis());
        
        // 推送到所有订阅者
        messagingTemplate.convertAndSend("/topic/task/statistics", message);
        log.debug("推送任务统计信息");
    }
}
