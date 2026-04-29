-- =============================================
-- 分布式定时任务调度平台 数据库初始化脚本
-- 数据库名：task_scheduler
-- 字符集：utf8mb4
-- 创建时间：2026-04-29
-- =============================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS task_scheduler DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE task_scheduler;

-- =============================================
-- 1. Quartz 调度框架核心表（11张）
-- 用于 Quartz 持久化任务调度信息
-- =============================================

-- 调度器状态表
CREATE TABLE IF NOT EXISTS QRTZ_SCHEDULER_STATE (
  SCHED_NAME VARCHAR(120) NOT NULL COMMENT '调度器名称',
  INSTANCE_NAME VARCHAR(200) NOT NULL COMMENT '实例名称',
  LAST_CHECKIN_TIME BIGINT(13) NOT NULL COMMENT '最后检查时间',
  CHECKIN_INTERVAL BIGINT(13) NOT NULL COMMENT '检查间隔',
  PRIMARY KEY (SCHED_NAME, INSTANCE_NAME)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='调度器状态表';

-- 触发器表
CREATE TABLE IF NOT EXISTS QRTZ_TRIGGERS (
  SCHED_NAME VARCHAR(120) NOT NULL COMMENT '调度器名称',
  TRIGGER_NAME VARCHAR(200) NOT NULL COMMENT '触发器名称',
  TRIGGER_GROUP VARCHAR(200) NOT NULL COMMENT '触发器组',
  JOB_NAME VARCHAR(200) NOT NULL COMMENT '任务名称',
  JOB_GROUP VARCHAR(200) NOT NULL COMMENT '任务组',
  DESCRIPTION VARCHAR(250) DEFAULT NULL COMMENT '描述',
  NEXT_FIRE_TIME BIGINT(13) DEFAULT NULL COMMENT '下次触发时间',
  PREV_FIRE_TIME BIGINT(13) DEFAULT NULL COMMENT '上次触发时间',
  PRIORITY INTEGER DEFAULT NULL COMMENT '优先级',
  TRIGGER_STATE VARCHAR(16) NOT NULL COMMENT '触发器状态',
  TRIGGER_TYPE VARCHAR(8) NOT NULL COMMENT '触发器类型',
  START_TIME BIGINT(13) NOT NULL COMMENT '开始时间',
  END_TIME BIGINT(13) DEFAULT NULL COMMENT '结束时间',
  CALENDAR_NAME VARCHAR(200) DEFAULT NULL COMMENT '日历名称',
  MISFIRE_INSTR SMALLINT(2) DEFAULT NULL COMMENT '错过触发策略',
  JOB_DATA BLOB DEFAULT NULL COMMENT '任务数据',
  PRIMARY KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
  KEY SCHED_NAME (SCHED_NAME, JOB_NAME, JOB_GROUP),
  CONSTRAINT QRTZ_TRIGGERS_IBFK_1 FOREIGN KEY (SCHED_NAME, JOB_NAME, JOB_GROUP) 
    REFERENCES QRTZ_JOB_DETAILS (SCHED_NAME, JOB_NAME, JOB_GROUP)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='触发器表';

-- 任务详情表
CREATE TABLE IF NOT EXISTS QRTZ_JOB_DETAILS (
  SCHED_NAME VARCHAR(120) NOT NULL COMMENT '调度器名称',
  JOB_NAME VARCHAR(200) NOT NULL COMMENT '任务名称',
  JOB_GROUP VARCHAR(200) NOT NULL COMMENT '任务组',
  DESCRIPTION VARCHAR(250) DEFAULT NULL COMMENT '描述',
  JOB_CLASS_NAME VARCHAR(250) NOT NULL COMMENT '任务执行类',
  IS_DURABLE VARCHAR(1) NOT NULL COMMENT '是否持久化',
  IS_NONCONCURRENT VARCHAR(1) NOT NULL COMMENT '是否非并发',
  IS_UPDATE_DATA VARCHAR(1) NOT NULL COMMENT '是否更新数据',
  REQUESTS_RECOVERY VARCHAR(1) NOT NULL COMMENT '是否请求恢复',
  JOB_DATA BLOB DEFAULT NULL COMMENT '任务数据',
  PRIMARY KEY (SCHED_NAME, JOB_NAME, JOB_GROUP)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务详情表';

-- Cron 触发器表
CREATE TABLE IF NOT EXISTS QRTZ_CRON_TRIGGERS (
  SCHED_NAME VARCHAR(120) NOT NULL COMMENT '调度器名称',
  TRIGGER_NAME VARCHAR(200) NOT NULL COMMENT '触发器名称',
  TRIGGER_GROUP VARCHAR(200) NOT NULL COMMENT '触发器组',
  CRON_EXPRESSION VARCHAR(200) NOT NULL COMMENT 'Cron表达式',
  TIME_ZONE_ID VARCHAR(80) DEFAULT NULL COMMENT '时区ID',
  PRIMARY KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
  CONSTRAINT QRTZ_CRON_TRIGGERS_IBFK_1 FOREIGN KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP) 
    REFERENCES QRTZ_TRIGGERS (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Cron触发器表';

-- 简单触发器表
CREATE TABLE IF NOT EXISTS QRTZ_SIMPLE_TRIGGERS (
  SCHED_NAME VARCHAR(120) NOT NULL COMMENT '调度器名称',
  TRIGGER_NAME VARCHAR(200) NOT NULL COMMENT '触发器名称',
  TRIGGER_GROUP VARCHAR(200) NOT NULL COMMENT '触发器组',
  REPEAT_COUNT BIGINT(7) NOT NULL COMMENT '重复次数',
  REPEAT_INTERVAL BIGINT(12) NOT NULL COMMENT '重复间隔',
  TIMES_TRIGGERED BIGINT(10) NOT NULL COMMENT '已触发次数',
  PRIMARY KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
  CONSTRAINT QRTZ_SIMPLE_TRIGGERS_IBFK_1 FOREIGN KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP) 
    REFERENCES QRTZ_TRIGGERS (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='简单触发器表';

-- 日历触发器表
CREATE TABLE IF NOT EXISTS QRTZ_CALENDARS (
  SCHED_NAME VARCHAR(120) NOT NULL COMMENT '调度器名称',
  CALENDAR_NAME VARCHAR(200) NOT NULL COMMENT '日历名称',
  CALENDAR BLOB NOT NULL COMMENT '日历数据',
  PRIMARY KEY (SCHED_NAME, CALENDAR_NAME)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='日历触发器表';

-- 暂停的触发器组表
CREATE TABLE IF NOT EXISTS QRTZ_PAUSED_TRIGGER_GRPS (
  SCHED_NAME VARCHAR(120) NOT NULL COMMENT '调度器名称',
  TRIGGER_GROUP VARCHAR(200) NOT NULL COMMENT '触发器组',
  PRIMARY KEY (SCHED_NAME, TRIGGER_GROUP)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='暂停的触发器组表';

-- 已锁定的触发器表
CREATE TABLE IF NOT EXISTS QRTZ_LOCKS (
  SCHED_NAME VARCHAR(120) NOT NULL COMMENT '调度器名称',
  LOCK_NAME VARCHAR(40) NOT NULL COMMENT '锁名称',
  PRIMARY KEY (SCHED_NAME, LOCK_NAME)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='已锁定的触发器表';

-- 触发器监听器表
CREATE TABLE IF NOT EXISTS QRTZ_FIRED_TRIGGERS (
  SCHED_NAME VARCHAR(120) NOT NULL COMMENT '调度器名称',
  ENTRY_ID VARCHAR(95) NOT NULL COMMENT '条目ID',
  TRIGGER_NAME VARCHAR(200) NOT NULL COMMENT '触发器名称',
  TRIGGER_GROUP VARCHAR(200) NOT NULL COMMENT '触发器组',
  INSTANCE_NAME VARCHAR(200) NOT NULL COMMENT '实例名称',
  FIRED_TIME BIGINT(13) NOT NULL COMMENT '触发时间',
  SCHED_TIME BIGINT(13) NOT NULL COMMENT '计划时间',
  PRIORITY INTEGER NOT NULL COMMENT '优先级',
  STATE VARCHAR(16) NOT NULL COMMENT '状态',
  JOB_NAME VARCHAR(200) DEFAULT NULL COMMENT '任务名称',
  JOB_GROUP VARCHAR(200) DEFAULT NULL COMMENT '任务组',
  IS_NONCONCURRENT VARCHAR(1) DEFAULT NULL COMMENT '是否非并发',
  REQUESTS_RECOVERY VARCHAR(1) DEFAULT NULL COMMENT '是否请求恢复',
  PRIMARY KEY (SCHED_NAME, ENTRY_ID)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='已触发的触发器表';

-- 模糊触发器表（用于更复杂的调度场景）
CREATE TABLE IF NOT EXISTS QRTZ_BLOB_TRIGGERS (
  SCHED_NAME VARCHAR(120) NOT NULL COMMENT '调度器名称',
  TRIGGER_NAME VARCHAR(200) NOT NULL COMMENT '触发器名称',
  TRIGGER_GROUP VARCHAR(200) NOT NULL COMMENT '触发器组',
  BLOB_DATA BLOB DEFAULT NULL COMMENT '二进制数据',
  PRIMARY KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP),
  KEY SCHED_NAME (SCHED_NAME),
  CONSTRAINT QRTZ_BLOB_TRIGGERS_IBFK_1 FOREIGN KEY (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP) 
    REFERENCES QRTZ_TRIGGERS (SCHED_NAME, TRIGGER_NAME, TRIGGER_GROUP)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='二进制触发器表';

-- 调度器锁表
CREATE TABLE IF NOT EXISTS QRTZ_SCHEDULER_STATE (
  SCHED_NAME VARCHAR(120) NOT NULL COMMENT '调度器名称',
  INSTANCE_NAME VARCHAR(200) NOT NULL COMMENT '实例名称',
  LAST_CHECKIN_TIME BIGINT(13) NOT NULL COMMENT '最后检查时间',
  CHECKIN_INTERVAL BIGINT(13) NOT NULL COMMENT '检查间隔',
  PRIMARY KEY (SCHED_NAME, INSTANCE_NAME)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='调度器状态表';

-- =============================================
-- 2. 业务核心表（7张）
-- 用于存储任务、日志、依赖关系等业务数据
-- =============================================

-- 任务信息表
CREATE TABLE IF NOT EXISTS scheduler_task (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  task_name VARCHAR(100) NOT NULL COMMENT '任务名称',
  task_group VARCHAR(100) DEFAULT 'DEFAULT' COMMENT '任务组',
  task_type TINYINT(1) NOT NULL DEFAULT 1 COMMENT '任务类型：1-Cron表达式，2-固定频率',
  cron_expression VARCHAR(100) DEFAULT NULL COMMENT 'Cron表达式（任务类型为1时有效）',
  fixed_rate BIGINT(20) DEFAULT NULL COMMENT '固定频率（毫秒，任务类型为2时有效）',
  task_handler VARCHAR(200) NOT NULL COMMENT '任务处理器（完整类名或Bean名称）',
  task_params TEXT DEFAULT NULL COMMENT '任务参数（JSON格式）',
  description VARCHAR(500) DEFAULT NULL COMMENT '任务描述',
  status TINYINT(1) NOT NULL DEFAULT 1 COMMENT '状态：0-停止，1-运行',
  misfire_policy TINYINT(1) NOT NULL DEFAULT 1 COMMENT '错过触发策略：1-忽略，2-立即执行，3-一次执行',
  concurrent TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否允许并发执行：0-不允许，1-允许',
  max_retry_count INT(11) NOT NULL DEFAULT 3 COMMENT '最大重试次数',
  retry_interval_seconds INT(11) NOT NULL DEFAULT 60 COMMENT '重试间隔（秒）',
  timeout_seconds INT(11) NOT NULL DEFAULT 300 COMMENT '任务超时时间（秒）',
  route_strategy TINYINT(1) NOT NULL DEFAULT 1 COMMENT '路由策略：1-轮询，2-随机，3-一致性哈希，4-最不经常使用，5-最近最少使用，6-故障转移',
  alarm_enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用告警：0-禁用，1-启用',
  alarm_threshold INT(11) NOT NULL DEFAULT 3 COMMENT '告警阈值（连续失败次数）',
  alarm_emails VARCHAR(500) DEFAULT NULL COMMENT '告警接收邮箱（多个用逗号分隔）',
  create_by BIGINT(20) DEFAULT NULL COMMENT '创建人ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by BIGINT(20) DEFAULT NULL COMMENT '更新人ID',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除，1-已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_task_name_group (task_name, task_group, deleted),
  KEY idx_task_type (task_type),
  KEY idx_status (status),
  KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务信息表';

-- 任务执行日志表
CREATE TABLE IF NOT EXISTS scheduler_task_log (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  task_id BIGINT(20) NOT NULL COMMENT '任务ID',
  task_name VARCHAR(100) NOT NULL COMMENT '任务名称',
  task_group VARCHAR(100) DEFAULT 'DEFAULT' COMMENT '任务组',
  executor_address VARCHAR(100) DEFAULT NULL COMMENT '执行器地址',
  trigger_time DATETIME NOT NULL COMMENT '触发时间',
  start_time DATETIME DEFAULT NULL COMMENT '开始执行时间',
  end_time DATETIME DEFAULT NULL COMMENT '结束执行时间',
  execution_status TINYINT(1) NOT NULL DEFAULT 0 COMMENT '执行状态：0-待执行，1-执行中，2-成功，3-失败，4-超时，5-取消',
  trigger_type TINYINT(1) NOT NULL DEFAULT 1 COMMENT '触发类型：1-自动触发，2-手动触发，3-API触发，4-重试触发',
  retry_count INT(11) NOT NULL DEFAULT 0 COMMENT '重试次数',
  execution_millis BIGINT(20) DEFAULT NULL COMMENT '执行耗时（毫秒）',
  task_params TEXT DEFAULT NULL COMMENT '任务参数（JSON格式）',
  result_data TEXT DEFAULT NULL COMMENT '执行结果数据（JSON格式）',
  error_msg TEXT DEFAULT NULL COMMENT '错误信息',
  alarm_status TINYINT(1) NOT NULL DEFAULT 0 COMMENT '告警状态：0-未告警，1-已告警',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_task_id (task_id),
  KEY idx_task_name (task_name),
  KEY idx_execution_status (execution_status),
  KEY idx_trigger_time (trigger_time),
  KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务执行日志表';

-- 任务依赖关系表
CREATE TABLE IF NOT EXISTS scheduler_task_dependency (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  task_id BIGINT(20) NOT NULL COMMENT '任务ID',
  pre_task_id BIGINT(20) NOT NULL COMMENT '前置任务ID',
  dependency_type TINYINT(1) NOT NULL DEFAULT 1 COMMENT '依赖类型：1-成功依赖，2-完成依赖（无论成功失败）',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_task_pre (task_id, pre_task_id),
  KEY idx_task_id (task_id),
  KEY idx_pre_task_id (pre_task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务依赖关系表';

-- 集群节点表
CREATE TABLE IF NOT EXISTS scheduler_cluster_node (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  node_name VARCHAR(100) NOT NULL COMMENT '节点名称',
  node_address VARCHAR(100) NOT NULL COMMENT '节点地址（IP:端口）',
  node_weight INT(11) NOT NULL DEFAULT 1 COMMENT '节点权重',
  status TINYINT(1) NOT NULL DEFAULT 1 COMMENT '节点状态：0-离线，1-在线',
  last_heartbeat_time DATETIME DEFAULT NULL COMMENT '最后心跳时间',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_node_name (node_name),
  UNIQUE KEY uk_node_address (node_address),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='集群节点表';

-- 告警记录表
CREATE TABLE IF NOT EXISTS scheduler_alert_record (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  task_id BIGINT(20) NOT NULL COMMENT '任务ID',
  task_log_id BIGINT(20) NOT NULL COMMENT '任务日志ID',
  alert_type TINYINT(1) NOT NULL COMMENT '告警类型：1-执行失败，2-执行超时，3-连续失败',
  alert_title VARCHAR(200) NOT NULL COMMENT '告警标题',
  alert_content TEXT NOT NULL COMMENT '告警内容',
  alert_level TINYINT(1) NOT NULL DEFAULT 1 COMMENT '告警级别：1-低，2-中，3-高',
  alert_emails VARCHAR(500) DEFAULT NULL COMMENT '告警接收邮箱',
  send_status TINYINT(1) NOT NULL DEFAULT 0 COMMENT '发送状态：0-未发送，1-已发送，2-发送失败',
  send_time DATETIME DEFAULT NULL COMMENT '发送时间',
  send_error_msg TEXT DEFAULT NULL COMMENT '发送错误信息',
  read_status TINYINT(1) NOT NULL DEFAULT 0 COMMENT '读取状态：0-未读，1-已读',
  read_time DATETIME DEFAULT NULL COMMENT '读取时间',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_task_id (task_id),
  KEY idx_alert_type (alert_type),
  KEY idx_send_status (send_status),
  KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警记录表';

-- 任务锁表（用于分布式任务调度）
CREATE TABLE IF NOT EXISTS scheduler_task_lock (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  lock_key VARCHAR(100) NOT NULL COMMENT '锁Key',
  lock_value VARCHAR(100) NOT NULL COMMENT '锁Value（用于释放锁验证）',
  expire_time DATETIME NOT NULL COMMENT '过期时间',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_lock_key (lock_key),
  KEY idx_expire_time (expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务锁表';

-- =============================================
-- 3. 权限管理表（5张）
-- 用于存储用户、角色、权限等权限管理数据
-- =============================================

-- 用户表
CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  username VARCHAR(50) NOT NULL COMMENT '用户名',
  password VARCHAR(100) NOT NULL COMMENT '密码（BCrypt加密）',
  nickname VARCHAR(50) DEFAULT NULL COMMENT '昵称',
  email VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  phone VARCHAR(20) DEFAULT NULL COMMENT '手机号',
  avatar VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
  status TINYINT(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  last_login_time DATETIME DEFAULT NULL COMMENT '最后登录时间',
  last_login_ip VARCHAR(50) DEFAULT NULL COMMENT '最后登录IP',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除，1-已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username, deleted),
  KEY idx_email (email),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 角色表
CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  role_name VARCHAR(50) NOT NULL COMMENT '角色名称',
  role_code VARCHAR(50) NOT NULL COMMENT '角色编码',
  description VARCHAR(200) DEFAULT NULL COMMENT '角色描述',
  sort INT(11) NOT NULL DEFAULT 0 COMMENT '排序',
  status TINYINT(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除，1-已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (role_code, deleted),
  KEY idx_sort (sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 权限表
CREATE TABLE IF NOT EXISTS sys_permission (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  parent_id BIGINT(20) NOT NULL DEFAULT 0 COMMENT '父权限ID',
  permission_name VARCHAR(50) NOT NULL COMMENT '权限名称',
  permission_code VARCHAR(100) NOT NULL COMMENT '权限编码',
  permission_type TINYINT(1) NOT NULL COMMENT '权限类型：1-菜单，2-按钮，3-API',
  path VARCHAR(255) DEFAULT NULL COMMENT '路由路径（菜单类型时有效）',
  component VARCHAR(255) DEFAULT NULL COMMENT '组件路径（菜单类型时有效）',
  icon VARCHAR(100) DEFAULT NULL COMMENT '图标（菜单类型时有效）',
  sort INT(11) NOT NULL DEFAULT 0 COMMENT '排序',
  status TINYINT(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除，1-已删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_permission_code (permission_code, deleted),
  KEY idx_parent_id (parent_id),
  KEY idx_sort (sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表';

-- 用户角色关联表
CREATE TABLE IF NOT EXISTS sys_user_role (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id BIGINT(20) NOT NULL COMMENT '用户ID',
  role_id BIGINT(20) NOT NULL COMMENT '角色ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (user_id, role_id),
  KEY idx_user_id (user_id),
  KEY idx_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- 角色权限关联表
CREATE TABLE IF NOT EXISTS sys_role_permission (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  role_id BIGINT(20) NOT NULL COMMENT '角色ID',
  permission_id BIGINT(20) NOT NULL COMMENT '权限ID',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_permission (role_id, permission_id),
  KEY idx_role_id (role_id),
  KEY idx_permission_id (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';

-- =============================================
-- 4. 初始化数据
-- =============================================

-- 插入默认角色
INSERT INTO sys_role (role_name, role_code, description, sort, status) VALUES
('超级管理员', 'SUPER_ADMIN', '拥有系统所有权限', 1, 1),
('管理员', 'ADMIN', '拥有大部分管理权限', 2, 1),
('普通用户', 'USER', '拥有基本操作权限', 3, 1);

-- 插入默认权限（菜单类型）
INSERT INTO sys_permission (parent_id, permission_name, permission_code, permission_type, path, component, icon, sort, status) VALUES
(0, '系统管理', 'system', 1, '/system', 'Layout', 'setting', 1, 1),
(1, '用户管理', 'system:user', 1, '/system/user', 'system/user/index', 'user', 1, 1),
(1, '角色管理', 'system:role', 1, '/system/role', 'system/role/index', 'role', 2, 1),
(1, '权限管理', 'system:permission', 1, '/system/permission', 'system/permission/index', 'permission', 3, 1),
(0, '任务管理', 'task', 1, '/task', 'Layout', 'schedule', 2, 1),
(5, '任务列表', 'task:list', 1, '/task/list', 'task/list/index', 'list', 1, 1),
(5, '任务日志', 'task:log', 1, '/task/log', 'task/log/index', 'log', 2, 1),
(5, '告警记录', 'task:alert', 1, '/task/alert', 'task/alert/index', 'alert', 3, 1),
(5, '集群管理', 'task:cluster', 1, '/task/cluster', 'task/cluster/index', 'cluster', 4, 1);

-- 插入默认权限（按钮和API类型）
INSERT INTO sys_permission (parent_id, permission_name, permission_code, permission_type, sort, status) VALUES
(2, '用户查询', 'system:user:query', 2, 1, 1),
(2, '用户新增', 'system:user:add', 2, 2, 1),
(2, '用户编辑', 'system:user:edit', 2, 3, 1),
(2, '用户删除', 'system:user:delete', 2, 4, 1),
(2, '用户重置密码', 'system:user:resetPwd', 2, 5, 1),
(3, '角色查询', 'system:role:query', 2, 1, 1),
(3, '角色新增', 'system:role:add', 2, 2, 1),
(3, '角色编辑', 'system:role:edit', 2, 3, 1),
(3, '角色删除', 'system:role:delete', 2, 4, 1),
(6, '任务查询', 'task:list:query', 2, 1, 1),
(6, '任务新增', 'task:list:add', 2, 2, 1),
(6, '任务编辑', 'task:list:edit', 2, 3, 1),
(6, '任务删除', 'task:list:delete', 2, 4, 1),
(6, '任务启动', 'task:list:start', 2, 5, 1),
(6, '任务停止', 'task:list:stop', 2, 6, 1),
(6, '任务立即执行', 'task:list:run', 2, 7, 1),
(7, '日志查询', 'task:log:query', 2, 1, 1),
(7, '日志删除', 'task:log:delete', 2, 2, 1),
(8, '告警查询', 'task:alert:query', 2, 1, 1),
(8, '告警已读', 'task:alert:read', 2, 2, 1),
(9, '集群查询', 'task:cluster:query', 2, 1, 1);

-- 插入默认用户（用户名：admin，密码：admin123，BCrypt加密后的密码）
-- 注意：实际使用时请修改密码
INSERT INTO sys_user (username, password, nickname, email, phone, status) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5', '超级管理员', 'admin@example.com', '13800138000', 1);

-- 为默认用户分配超级管理员角色
INSERT INTO sys_user_role (user_id, role_id) VALUES (1, 1);

-- 为超级管理员角色分配所有权限
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 1, id FROM sys_permission;

-- 为管理员角色分配任务管理权限
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 2, id FROM sys_permission WHERE parent_id IN (5, 6, 7, 8, 9) OR id = 5;

-- 为普通用户分配任务查询权限
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 3, id FROM sys_permission WHERE permission_code IN ('task:list:query', 'task:log:query', 'task:alert:query');

-- 插入测试任务示例
INSERT INTO scheduler_task (task_name, task_group, task_type, cron_expression, task_handler, description, status, misfire_policy, concurrent, max_retry_count, retry_interval_seconds, timeout_seconds, route_strategy, alarm_enabled, alarm_threshold) VALUES
('测试Cron任务', 'TEST_GROUP', 1, '0 0/1 * * * ?', 'com.scheduler.handler.DemoTaskHandler', '这是一个测试Cron表达式的任务，每分钟执行一次', 1, 1, 1, 3, 60, 300, 1, 1, 3),
('测试固定频率任务', 'TEST_GROUP', 2, NULL, 30000, 'com.scheduler.handler.DemoTaskHandler', '这是一个测试固定频率的任务，每30秒执行一次', 1, 1, 0, 3, 60, 300, 1, 1, 3);

-- 插入Quartz锁表初始数据
INSERT INTO QRTZ_LOCKS (SCHED_NAME, LOCK_NAME) VALUES
('DistributedTaskScheduler', 'TRIGGER_ACCESS'),
('DistributedTaskScheduler', 'JOB_ACCESS'),
('DistributedTaskScheduler', 'CALENDAR_ACCESS'),
('DistributedTaskScheduler', 'STATE_ACCESS'),
('DistributedTaskScheduler', 'MISFIRE_ACCESS');

-- =============================================
-- 数据库初始化完成
-- =============================================
