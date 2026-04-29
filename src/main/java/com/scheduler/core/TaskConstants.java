package com.scheduler.core;

/**
 * 任务调度常量类
 * 定义任务调度相关的常量
 * 
 * @author scheduler
 * @version 1.0.0
 */
public class TaskConstants {

    /**
     * 任务类型
     */
    public static class TaskType {
        /**
         * Cron表达式
         */
        public static final int CRON = 1;
        
        /**
         * 固定频率
         */
        public static final int FIXED_RATE = 2;
    }

    /**
     * 任务状态
     */
    public static class TaskStatus {
        /**
         * 停止
         */
        public static final int STOPPED = 0;
        
        /**
         * 运行
         */
        public static final int RUNNING = 1;
    }

    /**
     * 错过触发策略
     */
    public static class MisfirePolicy {
        /**
         * 忽略
         */
        public static final int IGNORE = 1;
        
        /**
         * 立即执行
         */
        public static final int IMMEDIATELY = 2;
        
        /**
         * 一次执行
         */
        public static final int ONCE = 3;
    }

    /**
     * 并发执行策略
     */
    public static class Concurrent {
        /**
         * 不允许并发
         */
        public static final int DISALLOWED = 0;
        
        /**
         * 允许并发
         */
        public static final int ALLOWED = 1;
    }

    /**
     * 路由策略
     */
    public static class RouteStrategy {
        /**
         * 轮询
         */
        public static final int ROUND_ROBIN = 1;
        
        /**
         * 随机
         */
        public static final int RANDOM = 2;
        
        /**
         * 一致性哈希
         */
        public static final int CONSISTENT_HASH = 3;
        
        /**
         * 最不经常使用
         */
        public static final int LEAST_FREQUENTLY_USED = 4;
        
        /**
         * 最近最少使用
         */
        public static final int LEAST_RECENTLY_USED = 5;
        
        /**
         * 故障转移
         */
        public static final int FAILOVER = 6;
    }

    /**
     * 执行状态
     */
    public static class ExecutionStatus {
        /**
         * 待执行
         */
        public static final int PENDING = 0;
        
        /**
         * 执行中
         */
        public static final int RUNNING = 1;
        
        /**
         * 成功
         */
        public static final int SUCCESS = 2;
        
        /**
         * 失败
         */
        public static final int FAILED = 3;
        
        /**
         * 超时
         */
        public static final int TIMEOUT = 4;
        
        /**
         * 取消
         */
        public static final int CANCELLED = 5;
    }

    /**
     * 触发类型
     */
    public static class TriggerType {
        /**
         * 自动触发
         */
        public static final int AUTOMATIC = 1;
        
        /**
         * 手动触发
         */
        public static final int MANUAL = 2;
        
        /**
         * API触发
         */
        public static final int API = 3;
        
        /**
         * 重试触发
         */
        public static final int RETRY = 4;
    }

    /**
     * 依赖类型
     */
    public static class DependencyType {
        /**
         * 成功依赖
         */
        public static final int SUCCESS = 1;
        
        /**
         * 完成依赖
         */
        public static final int COMPLETION = 2;
    }

    /**
     * 告警类型
     */
    public static class AlertType {
        /**
         * 执行失败
         */
        public static final int EXECUTION_FAILED = 1;
        
        /**
         * 执行超时
         */
        public static final int EXECUTION_TIMEOUT = 2;
        
        /**
         * 连续失败
         */
        public static final int CONSECUTIVE_FAILURE = 3;
    }

    /**
     * 告警级别
     */
    public static class AlertLevel {
        /**
         * 低
         */
        public static final int LOW = 1;
        
        /**
         * 中
         */
        public static final int MEDIUM = 2;
        
        /**
         * 高
         */
        public static final int HIGH = 3;
    }

    /**
     * 节点状态
     */
    public static class NodeStatus {
        /**
         * 离线
         */
        public static final int OFFLINE = 0;
        
        /**
         * 在线
         */
        public static final int ONLINE = 1;
    }

    /**
     * 用户状态
     */
    public static class UserStatus {
        /**
         * 禁用
         */
        public static final int DISABLED = 0;
        
        /**
         * 启用
         */
        public static final int ENABLED = 1;
    }

    /**
     * 权限类型
     */
    public static class PermissionType {
        /**
         * 菜单
         */
        public static final int MENU = 1;
        
        /**
         * 按钮
         */
        public static final int BUTTON = 2;
        
        /**
         * API
         */
        public static final int API = 3;
    }

    /**
     * 任务调度相关的 Job 数据键
     */
    public static class JobDataKey {
        /**
         * 任务ID
         */
        public static final String TASK_ID = "taskId";
        
        /**
         * 任务名称
         */
        public static final String TASK_NAME = "taskName";
        
        /**
         * 任务组
         */
        public static final String TASK_GROUP = "taskGroup";
        
        /**
         * 任务处理器
         */
        public static final String TASK_HANDLER = "taskHandler";
        
        /**
         * 任务参数
         */
        public static final String TASK_PARAMS = "taskParams";
        
        /**
         * 并发执行策略
         */
        public static final String CONCURRENT = "concurrent";
        
        /**
         * 最大重试次数
         */
        public static final String MAX_RETRY_COUNT = "maxRetryCount";
        
        /**
         * 重试间隔（秒）
         */
        public static final String RETRY_INTERVAL_SECONDS = "retryIntervalSeconds";
        
        /**
         * 超时时间（秒）
         */
        public static final String TIMEOUT_SECONDS = "timeoutSeconds";
    }

    /**
     * 锁 Key 前缀
     */
    public static class LockKeyPrefix {
        /**
         * 任务执行锁前缀
         */
        public static final String TASK_EXECUTION = "task:execution:";
        
        /**
         * 任务调度锁前缀
         */
        public static final String TASK_SCHEDULER = "task:scheduler:";
        
        /**
         * 集群节点锁前缀
         */
        public static final String CLUSTER_NODE = "cluster:node:";
    }
}
