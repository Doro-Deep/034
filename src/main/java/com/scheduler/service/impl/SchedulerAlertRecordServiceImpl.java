package com.scheduler.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scheduler.core.TaskConstants;
import com.scheduler.entity.SchedulerAlertRecord;
import com.scheduler.entity.SchedulerTask;
import com.scheduler.entity.SchedulerTaskLog;
import com.scheduler.mapper.SchedulerAlertRecordMapper;
import com.scheduler.mapper.SchedulerTaskLogMapper;
import com.scheduler.mapper.SchedulerTaskMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 告警记录 Service 实现类
 * 实现告警相关的业务逻辑
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Slf4j
@Service
public class SchedulerAlertRecordServiceImpl extends ServiceImpl<SchedulerAlertRecordMapper, SchedulerAlertRecord> {

    @Autowired
    private SchedulerTaskMapper taskMapper;

    @Autowired
    private SchedulerTaskLogMapper taskLogMapper;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String mailFrom;

    @Value("${task-scheduler.alert.email-to:}")
    private String defaultEmailTo;

    @Value("${task-scheduler.alert.enabled:true}")
    private boolean alertEnabled;

    /**
     * 分页查询告警记录列表
     * 
     * @param page 分页参数
     * @param taskId 任务ID
     * @param alertType 告警类型
     * @param sendStatus 发送状态
     * @param readStatus 读取状态
     * @return 分页结果
     */
    public Page<SchedulerAlertRecord> pageAlertRecords(Page<SchedulerAlertRecord> page, Long taskId, 
                                                          Integer alertType, Integer sendStatus, Integer readStatus) {
        LambdaQueryWrapper<SchedulerAlertRecord> wrapper = new LambdaQueryWrapper<>();
        
        // 条件查询
        if (taskId != null) {
            wrapper.eq(SchedulerAlertRecord::getTaskId, taskId);
        }
        
        if (alertType != null) {
            wrapper.eq(SchedulerAlertRecord::getAlertType, alertType);
        }
        
        if (sendStatus != null) {
            wrapper.eq(SchedulerAlertRecord::getSendStatus, sendStatus);
        }
        
        if (readStatus != null) {
            wrapper.eq(SchedulerAlertRecord::getReadStatus, readStatus);
        }
        
        // 按创建时间倒序排列
        wrapper.orderByDesc(SchedulerAlertRecord::getCreateTime);
        
        return this.page(page, wrapper);
    }

    /**
     * 检查并发送告警
     * 
     * @param taskLogId 任务日志ID
     * @param alertType 告警类型
     * @return 是否发送成功
     */
    @Async
    @Transactional(rollbackFor = Exception.class)
    public boolean checkAndSendAlert(Long taskLogId, Integer alertType) {
        if (!alertEnabled) {
            log.info("告警功能已禁用，跳过告警检查，任务日志ID：{}", taskLogId);
            return false;
        }
        
        // 获取任务日志信息
        SchedulerTaskLog taskLog = taskLogMapper.selectById(taskLogId);
        if (taskLog == null) {
            log.error("发送告警失败，任务日志不存在，任务日志ID：{}", taskLogId);
            return false;
        }
        
        // 获取任务信息
        SchedulerTask task = taskMapper.selectById(taskLog.getTaskId());
        if (task == null) {
            log.error("发送告警失败，任务不存在，任务ID：{}", taskLog.getTaskId());
            return false;
        }
        
        // 检查是否启用告警
        if (task.getAlarmEnabled() == 0) {
            log.info("任务告警已禁用，跳过告警发送，任务ID：{}", task.getId());
            return false;
        }
        
        // 检查是否需要发送告警
        boolean needAlert = false;
        String alertTitle = "";
        String alertContent = "";
        Integer alertLevel = TaskConstants.AlertLevel.MEDIUM;
        
        if (alertType == TaskConstants.AlertType.EXECUTION_FAILED) {
            // 执行失败告警
            alertTitle = "任务执行失败告警";
            alertContent = buildFailedAlertContent(task, taskLog);
            needAlert = true;
        } else if (alertType == TaskConstants.AlertType.EXECUTION_TIMEOUT) {
            // 执行超时告警
            alertTitle = "任务执行超时告警";
            alertContent = buildTimeoutAlertContent(task, taskLog);
            needAlert = true;
        } else if (alertType == TaskConstants.AlertType.CONSECUTIVE_FAILURE) {
            // 连续失败告警
            int consecutiveFailures = countConsecutiveFailures(task.getId());
            if (consecutiveFailures >= task.getAlarmThreshold()) {
                alertTitle = "任务连续失败告警";
                alertContent = buildConsecutiveFailureAlertContent(task, consecutiveFailures);
                alertLevel = TaskConstants.AlertLevel.HIGH;
                needAlert = true;
            }
        }
        
        if (!needAlert) {
            log.info("不需要发送告警，任务ID：{}，告警类型：{}", task.getId(), alertType);
            return false;
        }
        
        // 创建告警记录
        SchedulerAlertRecord alertRecord = new SchedulerAlertRecord();
        alertRecord.setTaskId(task.getId());
        alertRecord.setTaskLogId(taskLogId);
        alertRecord.setAlertType(alertType);
        alertRecord.setAlertTitle(alertTitle);
        alertRecord.setAlertContent(alertContent);
        alertRecord.setAlertLevel(alertLevel);
        
        // 确定告警接收邮箱
        String emailTo = task.getAlarmEmails();
        if (!StringUtils.hasText(emailTo)) {
            emailTo = defaultEmailTo;
        }
        alertRecord.setAlertEmails(emailTo);
        
        alertRecord.setSendStatus(0);
        alertRecord.setReadStatus(0);
        
        // 保存告警记录
        this.save(alertRecord);
        
        // 发送告警邮件
        boolean sendSuccess = false;
        String sendErrorMsg = null;
        
        if (StringUtils.hasText(emailTo) && mailSender != null) {
            try {
                sendAlertEmail(emailTo, alertTitle, alertContent);
                sendSuccess = true;
                log.info("告警邮件发送成功，任务ID：{}，收件人：{}", task.getId(), emailTo);
            } catch (Exception e) {
                log.error("告警邮件发送失败，任务ID：{}", task.getId(), e);
                sendErrorMsg = e.getMessage();
            }
        }
        
        // 更新告警记录状态
        alertRecord.setSendStatus(sendSuccess ? 1 : 2);
        alertRecord.setSendTime(LocalDateTime.now());
        alertRecord.setSendErrorMsg(sendErrorMsg);
        this.updateById(alertRecord);
        
        // 更新任务日志的告警状态
        taskLog.setAlarmStatus(1);
        taskLogMapper.updateById(taskLog);
        
        return sendSuccess;
    }

    /**
     * 标记告警为已读
     * 
     * @param alertId 告警ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean markAsRead(Long alertId) {
        SchedulerAlertRecord alertRecord = this.getById(alertId);
        if (alertRecord == null) {
            log.error("标记告警为已读失败，告警不存在，告警ID：{}", alertId);
            return false;
        }
        
        alertRecord.setReadStatus(1);
        alertRecord.setReadTime(LocalDateTime.now());
        
        boolean success = this.updateById(alertRecord);
        
        if (success) {
            log.info("标记告警为已读成功，告警ID：{}", alertId);
        } else {
            log.error("标记告警为已读失败，告警ID：{}", alertId);
        }
        
        return success;
    }

    /**
     * 统计未读告警数量
     * 
     * @return 未读告警数量
     */
    public long countUnreadAlerts() {
        LambdaQueryWrapper<SchedulerAlertRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SchedulerAlertRecord::getReadStatus, 0);
        return this.count(wrapper);
    }

    /**
     * 构建执行失败告警内容
     * 
     * @param task 任务信息
     * @param taskLog 任务日志
     * @return 告警内容
     */
    private String buildFailedAlertContent(SchedulerTask task, SchedulerTaskLog taskLog) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        StringBuilder content = new StringBuilder();
        
        content.append("任务执行失败告警通知\n");
        content.append("========================================\n");
        content.append("任务名称：").append(task.getTaskName()).append("\n");
        content.append("任务组：").append(task.getTaskGroup()).append("\n");
        content.append("触发时间：").append(taskLog.getTriggerTime().format(formatter)).append("\n");
        
        if (taskLog.getExecutionMillis() != null) {
            content.append("执行耗时：").append(taskLog.getExecutionMillis()).append("毫秒\n");
        }
        
        if (StringUtils.hasText(taskLog.getErrorMsg())) {
            content.append("错误信息：").append(taskLog.getErrorMsg()).append("\n");
        }
        
        content.append("========================================\n");
        content.append("请及时检查任务执行情况！\n");
        
        return content.toString();
    }

    /**
     * 构建执行超时告警内容
     * 
     * @param task 任务信息
     * @param taskLog 任务日志
     * @return 告警内容
     */
    private String buildTimeoutAlertContent(SchedulerTask task, SchedulerTaskLog taskLog) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        StringBuilder content = new StringBuilder();
        
        content.append("任务执行超时告警通知\n");
        content.append("========================================\n");
        content.append("任务名称：").append(task.getTaskName()).append("\n");
        content.append("任务组：").append(task.getTaskGroup()).append("\n");
        content.append("触发时间：").append(taskLog.getTriggerTime().format(formatter)).append("\n");
        content.append("超时时间：").append(task.getTimeoutSeconds()).append("秒\n");
        
        if (taskLog.getExecutionMillis() != null) {
            content.append("实际执行耗时：").append(taskLog.getExecutionMillis() / 1000).append("秒\n");
        }
        
        content.append("========================================\n");
        content.append("请检查任务是否存在死锁或性能问题！\n");
        
        return content.toString();
    }

    /**
     * 构建连续失败告警内容
     * 
     * @param task 任务信息
     * @param consecutiveFailures 连续失败次数
     * @return 告警内容
     */
    private String buildConsecutiveFailureAlertContent(SchedulerTask task, int consecutiveFailures) {
        StringBuilder content = new StringBuilder();
        
        content.append("任务连续失败告警通知\n");
        content.append("========================================\n");
        content.append("任务名称：").append(task.getTaskName()).append("\n");
        content.append("任务组：").append(task.getTaskGroup()).append("\n");
        content.append("连续失败次数：").append(consecutiveFailures).append("次\n");
        content.append("告警阈值：").append(task.getAlarmThreshold()).append("次\n");
        content.append("========================================\n");
        content.append("任务连续失败次数已超过告警阈值，请立即检查！\n");
        
        return content.toString();
    }

    /**
     * 统计连续失败次数
     * 
     * @param taskId 任务ID
     * @return 连续失败次数
     */
    private int countConsecutiveFailures(Long taskId) {
        // 获取最近的执行日志（按时间倒序）
        LambdaQueryWrapper<SchedulerTaskLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SchedulerTaskLog::getTaskId, taskId)
                .orderByDesc(SchedulerTaskLog::getTriggerTime)
                .last("LIMIT 100");
        
        List<SchedulerTaskLog> logs = taskLogMapper.selectList(wrapper);
        
        int consecutiveFailures = 0;
        for (SchedulerTaskLog log : logs) {
            if (log.getExecutionStatus() == TaskConstants.ExecutionStatus.FAILED || 
                log.getExecutionStatus() == TaskConstants.ExecutionStatus.TIMEOUT) {
                consecutiveFailures++;
            } else if (log.getExecutionStatus() == TaskConstants.ExecutionStatus.SUCCESS) {
                // 遇到成功的执行，停止计数
                break;
            }
            // 其他状态（如运行中、待执行）继续计数
        }
        
        return consecutiveFailures;
    }

    /**
     * 发送告警邮件
     * 
     * @param emailTo 收件人邮箱（多个用逗号分隔）
     * @param subject 邮件主题
     * @param content 邮件内容
     */
    private void sendAlertEmail(String emailTo, String subject, String content) {
        if (!StringUtils.hasText(emailTo)) {
            log.warn("收件人邮箱为空，跳过邮件发送");
            return;
        }
        
        // 分割多个收件人
        String[] toEmails = emailTo.split(",");
        List<String> validEmails = new ArrayList<>();
        
        for (String email : toEmails) {
            email = email.trim();
            if (StringUtils.hasText(email) && email.contains("@")) {
                validEmails.add(email);
            }
        }
        
        if (validEmails.isEmpty()) {
            log.warn("没有有效的收件人邮箱，跳过邮件发送");
            return;
        }
        
        // 创建邮件消息
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(validEmails.toArray(new String[0]));
        message.setSubject("[任务调度平台] " + subject);
        message.setText(content);
        message.setSentDate(new java.util.Date());
        
        // 发送邮件
        mailSender.send(message);
    }
}
