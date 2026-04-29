package com.scheduler.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scheduler.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 权限 Mapper 接口
 * 继承 BaseMapper，提供基本的 CRUD 操作
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Mapper
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    /**
     * 根据角色ID查询权限列表
     * 
     * @param roleId 角色ID
     * @return 权限列表
     */
    @Select("SELECT p.* FROM sys_role_permission rp " +
            "INNER JOIN sys_permission p ON rp.permission_id = p.id " +
            "WHERE rp.role_id = #{roleId} AND p.deleted = 0 AND p.status = 1 " +
            "ORDER BY p.sort ASC")
    List<SysPermission> selectPermissionsByRoleId(@Param("roleId") Long roleId);

    /**
     * 查询所有菜单权限
     * 
     * @return 菜单权限列表
     */
    @Select("SELECT * FROM sys_permission WHERE permission_type = 1 AND deleted = 0 AND status = 1 ORDER BY sort ASC")
    List<SysPermission> selectAllMenus();

    /**
     * 根据用户ID查询菜单权限
     * 
     * @param userId 用户ID
     * @return 菜单权限列表
     */
    @Select("SELECT DISTINCT p.* FROM sys_user_role ur " +
            "INNER JOIN sys_role_permission rp ON ur.role_id = rp.role_id " +
            "INNER JOIN sys_permission p ON rp.permission_id = p.id " +
            "WHERE ur.user_id = #{userId} AND p.permission_type = 1 " +
            "AND p.deleted = 0 AND p.status = 1 ORDER BY p.sort ASC")
    List<SysPermission> selectMenusByUserId(@Param("userId") Long userId);
}
