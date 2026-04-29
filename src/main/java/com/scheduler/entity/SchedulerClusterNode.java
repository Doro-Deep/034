package com.scheduler.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 集群节点实体类
 * 对应数据库表：scheduler_cluster_node
 * 用于存储集群中的节点信息
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("scheduler_cluster_node")
public class SchedulerClusterNode extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 节点名称
     */
    private String nodeName;

    /**
     * 节点地址（IP:端口）
     */
    private String nodeAddress;

    /**
     * 节点权重
     */
    private Integer nodeWeight;

    /**
     * 节点状态
     * 0: 离线
     * 1: 在线
     */
    private Integer status;

    /**
     * 最后心跳时间
     */
    private LocalDateTime lastHeartbeatTime;
}
