package com.scheduler.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scheduler.entity.SchedulerTaskDependency;
import org.apache.ibatis.annotations.Mapper;

/**
 * 任务依赖关系 Mapper 接口
 * 继承 BaseMapper，提供基本的 CRUD 操作
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Mapper
public interface SchedulerTaskDependencyMapper extends BaseMapper<SchedulerTaskDependency> {
}
