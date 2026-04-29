package com.scheduler.handler;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.scheduler.core.ITaskHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 示例任务处理器
 * 演示如何实现 ITaskHandler 接口
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Slf4j
@Component
public class DemoTaskHandler implements ITaskHandler {

    /**
     * 执行任务
     * 
     * @param params 任务参数（JSON格式）
     * @return 执行结果（JSON格式）
     * @throws Exception 执行异常
     */
    @Override
    public String execute(String params) throws Exception {
        log.info("开始执行示例任务，参数：{}", params);
        
        // 解析参数
        JSONObject paramJson = JSON.parseObject(params);
        String taskName = paramJson.getString("taskName");
        Integer delaySeconds = paramJson.getInteger("delaySeconds");
        
        // 模拟任务执行
        if (delaySeconds != null && delaySeconds > 0) {
            log.info("任务执行延迟：{}秒", delaySeconds);
            Thread.sleep(delaySeconds * 1000);
        }
        
        // 构建返回结果
        JSONObject result = new JSONObject();
        result.put("success", true);
        result.put("message", "示例任务执行成功");
        result.put("taskName", taskName);
        result.put("executeTime", System.currentTimeMillis());
        
        log.info("示例任务执行完成，结果：{}", result.toJSONString());
        
        return result.toJSONString();
    }

    /**
     * 获取任务处理器名称
     * 
     * @return 任务处理器名称
     */
    @Override
    public String getHandlerName() {
        return "DemoTaskHandler";
    }

    /**
     * 获取任务处理器描述
     * 
     * @return 任务处理器描述
     */
    @Override
    public String getHandlerDescription() {
        return "示例任务处理器，用于演示如何实现自定义任务处理器";
    }
}
