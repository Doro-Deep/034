package com.scheduler.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scheduler.entity.SysUser;

import java.util.Set;

/**
 * 用户 Service 接口
 * 继承 IService，提供基本的 CRUD 操作
 * 额外添加了用户权限相关的业务方法
 * 
 * @author scheduler
 * @version 1.0.0
 */
public interface ISysUserService extends IService<SysUser> {

    /**
     * 分页查询用户列表
     * 
     * @param page 分页参数
     * @param username 用户名（模糊查询）
     * @param nickname 昵称（模糊查询）
     * @param status 状态
     * @return 分页结果
     */
    Page<SysUser> pageUsers(Page<SysUser> page, String username, String nickname, Integer status);

    /**
     * 根据用户名查询用户信息
     * 
     * @param username 用户名
     * @return 用户信息
     */
    SysUser getByUsername(String username);

    /**
     * 获取用户的角色编码集合
     * 
     * @param userId 用户ID
     * @return 角色编码集合
     */
    Set<String> getUserRoleCodes(Long userId);

    /**
     * 获取用户的权限编码集合
     * 
     * @param userId 用户ID
     * @return 权限编码集合
     */
    Set<String> getUserPermissionCodes(Long userId);

    /**
     * 验证用户名和密码
     * 
     * @param username 用户名
     * @param password 密码（明文）
     * @return 用户信息（验证成功），null（验证失败）
     */
    SysUser authenticate(String username, String password);

    /**
     * 重置用户密码
     * 
     * @param userId 用户ID
     * @param newPassword 新密码（明文）
     * @return 是否成功
     */
    boolean resetPassword(Long userId, String newPassword);

    /**
     * 修改用户密码
     * 
     * @param userId 用户ID
     * @param oldPassword 旧密码（明文）
     * @param newPassword 新密码（明文）
     * @return 是否成功
     */
    boolean changePassword(Long userId, String oldPassword, String newPassword);

    /**
     * 检查用户名是否唯一
     * 
     * @param user 用户信息
     * @return 是否唯一
     */
    boolean checkUsernameUnique(SysUser user);

    /**
     * 更新用户登录信息
     * 
     * @param userId 用户ID
     * @param loginIp 登录IP
     * @return 是否成功
     */
    boolean updateLoginInfo(Long userId, String loginIp);
}
