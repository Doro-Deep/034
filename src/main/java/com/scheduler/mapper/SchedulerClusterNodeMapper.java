package com.scheduler.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scheduler.entity.SchedulerClusterNode;
import org.apache.ibatis.annotations.Mapper;

/**
 * 集群节点 Mapper 接口
 * 继承 BaseMapper，提供基本的 CRUD 操作
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Mapper
public interface SchedulerClusterNodeMapper extends BaseMapper<SchedulerClusterNode> {
}
