package com.scheduler.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scheduler.entity.SysUser;
import com.scheduler.mapper.SysUserMapper;
import com.scheduler.service.ISysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 用户 Service 实现类
 * 实现用户相关的业务逻辑
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Slf4j
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> 
        implements ISysUserService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * 分页查询用户列表
     * 
     * @param page 分页参数
     * @param username 用户名（模糊查询）
     * @param nickname 昵称（模糊查询）
     * @param status 状态
     * @return 分页结果
     */
    @Override
    public Page<SysUser> pageUsers(Page<SysUser> page, String username, String nickname, Integer status) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        
        // 条件查询
        if (StringUtils.hasText(username)) {
            wrapper.like(SysUser::getUsername, username);
        }
        
        if (StringUtils.hasText(nickname)) {
            wrapper.like(SysUser::getNickname, nickname);
        }
        
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        
        // 按创建时间倒序排列
        wrapper.orderByDesc(SysUser::getCreateTime);
        
        return this.page(page, wrapper);
    }

    /**
     * 根据用户名查询用户信息
     * 
     * @param username 用户名
     * @return 用户信息
     */
    @Override
    public SysUser getByUsername(String username) {
        if (!StringUtils.hasText(username)) {
            return null;
        }
        return baseMapper.selectByUsername(username);
    }

    /**
     * 获取用户的角色编码集合
     * 
     * @param userId 用户ID
     * @return 角色编码集合
     */
    @Override
    public Set<String> getUserRoleCodes(Long userId) {
        List<String> roleCodes = baseMapper.selectRoleCodesByUserId(userId);
        return new HashSet<>(roleCodes);
    }

    /**
     * 获取用户的权限编码集合
     * 
     * @param userId 用户ID
     * @return 权限编码集合
     */
    @Override
    public Set<String> getUserPermissionCodes(Long userId) {
        List<String> permissionCodes = baseMapper.selectPermissionCodesByUserId(userId);
        return new HashSet<>(permissionCodes);
    }

    /**
     * 验证用户名和密码
     * 
     * @param username 用户名
     * @param password 密码（明文）
     * @return 用户信息（验证成功），null（验证失败）
     */
    @Override
    public SysUser authenticate(String username, String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            log.warn("用户名或密码为空，认证失败");
            return null;
        }
        
        // 根据用户名查询用户
        SysUser user = getByUsername(username);
        if (user == null) {
            log.warn("用户不存在，认证失败，用户名：{}", username);
            return null;
        }
        
        // 检查用户状态
        if (user.getStatus() == 0) {
            log.warn("用户已被禁用，认证失败，用户名：{}", username);
            return null;
        }
        
        // 验证密码
        if (!passwordEncoder.matches(password, user.getPassword())) {
            log.warn("密码错误，认证失败，用户名：{}", username);
            return null;
        }
        
        log.info("用户认证成功，用户名：{}", username);
        return user;
    }

    /**
     * 重置用户密码
     * 
     * @param userId 用户ID
     * @param newPassword 新密码（明文）
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean resetPassword(Long userId, String newPassword) {
        if (userId == null || !StringUtils.hasText(newPassword)) {
            log.error("重置密码失败，参数无效，用户ID：{}", userId);
            return false;
        }
        
        // 获取用户信息
        SysUser user = this.getById(userId);
        if (user == null) {
            log.error("重置密码失败，用户不存在，用户ID：{}", userId);
            return false;
        }
        
        // 加密密码
        String encodedPassword = passwordEncoder.encode(newPassword);
        
        // 更新密码
        user.setPassword(encodedPassword);
        boolean success = this.updateById(user);
        
        if (success) {
            log.info("重置密码成功，用户ID：{}", userId);
        } else {
            log.error("重置密码失败，用户ID：{}", userId);
        }
        
        return success;
    }

    /**
     * 修改用户密码
     * 
     * @param userId 用户ID
     * @param oldPassword 旧密码（明文）
     * @param newPassword 新密码（明文）
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changePassword(Long userId, String oldPassword, String newPassword) {
        if (userId == null || !StringUtils.hasText(oldPassword) || !StringUtils.hasText(newPassword)) {
            log.error("修改密码失败，参数无效，用户ID：{}", userId);
            return false;
        }
        
        // 获取用户信息
        SysUser user = this.getById(userId);
        if (user == null) {
            log.error("修改密码失败，用户不存在，用户ID：{}", userId);
            return false;
        }
        
        // 验证旧密码
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            log.warn("修改密码失败，旧密码错误，用户ID：{}", userId);
            return false;
        }
        
        // 加密新密码
        String encodedPassword = passwordEncoder.encode(newPassword);
        
        // 更新密码
        user.setPassword(encodedPassword);
        boolean success = this.updateById(user);
        
        if (success) {
            log.info("修改密码成功，用户ID：{}", userId);
        } else {
            log.error("修改密码失败，用户ID：{}", userId);
        }
        
        return success;
    }

    /**
     * 检查用户名是否唯一
     * 
     * @param user 用户信息
     * @return 是否唯一
     */
    @Override
    public boolean checkUsernameUnique(SysUser user) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getUsername, user.getUsername());
        
        // 如果是更新操作，排除自身
        if (user.getId() != null) {
            wrapper.ne(SysUser::getId, user.getId());
        }
        
        return this.count(wrapper) == 0;
    }

    /**
     * 更新用户登录信息
     * 
     * @param userId 用户ID
     * @param loginIp 登录IP
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateLoginInfo(Long userId, String loginIp) {
        if (userId == null) {
            return false;
        }
        
        // 获取用户信息
        SysUser user = this.getById(userId);
        if (user == null) {
            return false;
        }
        
        // 更新登录信息
        user.setLastLoginTime(LocalDateTime.now());
        user.setLastLoginIp(loginIp);
        
        return this.updateById(user);
    }
}
