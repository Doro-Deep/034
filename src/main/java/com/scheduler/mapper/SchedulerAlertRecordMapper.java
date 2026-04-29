package com.scheduler.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scheduler.entity.SchedulerAlertRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 告警记录 Mapper 接口
 * 继承 BaseMapper，提供基本的 CRUD 操作
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Mapper
public interface SchedulerAlertRecordMapper extends BaseMapper<SchedulerAlertRecord> {
}
