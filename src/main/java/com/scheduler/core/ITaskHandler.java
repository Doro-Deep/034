package com.scheduler.core;

/**
 * 任务处理器接口
 * 所有自定义任务处理器必须实现此接口
 * 
 * @author scheduler
 * @version 1.0.0
 */
public interface ITaskHandler {

    /**
     * 执行任务
     * 
     * @param params 任务参数（JSON格式）
     * @return 执行结果（JSON格式）
     * @throws Exception 执行异常
     */
    String execute(String params) throws Exception;

    /**
     * 获取任务处理器名称
     * 
     * @return 任务处理器名称
     */
    default String getHandlerName() {
        return this.getClass().getSimpleName();
    }

    /**
     * 获取任务处理器描述
     * 
     * @return 任务处理器描述
     */
    default String getHandlerDescription() {
        return "自定义任务处理器";
    }
}
