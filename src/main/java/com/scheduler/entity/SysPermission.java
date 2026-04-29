package com.scheduler.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 权限实体类
 * 对应数据库表：sys_permission
 * 用于存储系统权限信息
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_permission")
public class SysPermission extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 父权限ID
     * 顶级权限为 0
     */
    private Long parentId;

    /**
     * 权限名称
     */
    private String permissionName;

    /**
     * 权限编码
     */
    private String permissionCode;

    /**
     * 权限类型
     * 1: 菜单
     * 2: 按钮
     * 3: API
     */
    private Integer permissionType;

    /**
     * 路由路径（菜单类型时有效）
     */
    private String path;

    /**
     * 组件路径（菜单类型时有效）
     */
    private String component;

    /**
     * 图标（菜单类型时有效）
     */
    private String icon;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 状态
     * 0: 禁用
     * 1: 启用
     */
    private Integer status;
}
