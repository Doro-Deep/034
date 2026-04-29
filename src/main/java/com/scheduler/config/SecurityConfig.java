package com.scheduler.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scheduler.common.Result;
import com.scheduler.service.ISysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Spring Security 配置类
 * 配置认证和授权相关的逻辑
 * 
 * @author scheduler
 * @version 1.0.0
 */
@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    @Autowired
    private ISysUserService userService;

    /**
     * 密码编码器
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 自定义用户详情服务
     */
    @Bean
    @Override
    public UserDetailsService userDetailsService() {
        return new UserDetailsService() {
            @Override
            public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
                // 根据用户名查询用户
                com.scheduler.entity.SysUser user = userService.getByUsername(username);
                if (user == null) {
                    throw new UsernameNotFoundException("用户不存在：" + username);
                }
                
                // 检查用户状态
                if (user.getStatus() == 0) {
                    throw new UsernameNotFoundException("用户已被禁用：" + username);
                }
                
                // 获取用户的角色和权限
                Set<String> roleCodes = userService.getUserRoleCodes(user.getId());
                Set<String> permissionCodes = userService.getUserPermissionCodes(user.getId());
                
                // 构建权限列表
                List<GrantedAuthority> authorities = new ArrayList<>();
                
                // 添加角色权限（以 ROLE_ 前缀）
                for (String roleCode : roleCodes) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + roleCode));
                }
                
                // 添加功能权限
                for (String permissionCode : permissionCodes) {
                    authorities.add(new SimpleGrantedAuthority(permissionCode));
                }
                
                // 返回 UserDetails
                return new User(
                        user.getUsername(),
                        user.getPassword(),
                        user.getStatus() == 1,
                        true,
                        true,
                        true,
                        authorities
                );
            }
        };
    }

    /**
     * 配置认证管理器
     */
    @Override
    protected void configure(AuthenticationManagerBuilder auth) throws Exception {
        auth.userDetailsService(userDetailsService())
                .passwordEncoder(passwordEncoder());
    }

    /**
     * 配置 HTTP 安全
     */
    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
            // 禁用 CSRF（前后端分离项目通常禁用）
            .csrf().disable()
            
            // 配置会话管理为无状态（前后端分离项目）
            .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
            
            .and()
            
            // 配置登录
            .formLogin()
                .loginProcessingUrl("/api/login")
                .successHandler(authenticationSuccessHandler())
                .failureHandler(authenticationFailureHandler())
                .permitAll()
            
            .and()
            
            // 配置登出
            .logout()
                .logoutUrl("/api/logout")
                .logoutSuccessHandler(logoutSuccessHandler())
                .permitAll()
            
            .and()
            
            // 配置授权
            .authorizeRequests()
                // 登录接口允许匿名访问
                .antMatchers("/api/login").permitAll()
                // 登出接口允许匿名访问
                .antMatchers("/api/logout").permitAll()
                // 其他接口需要认证
                .anyRequest().authenticated();
    }

    /**
     * 登录成功处理器
     */
    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler() {
        return new AuthenticationSuccessHandler() {
            @Override
            public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, 
                                                  Authentication authentication) throws IOException, ServletException {
                // 获取用户信息
                User user = (User) authentication.getPrincipal();
                
                // 构建返回数据
                Map<String, Object> data = new HashMap<>();
                data.put("username", user.getUsername());
                data.put("authorities", user.getAuthorities());
                
                // 更新用户登录信息
                String loginIp = getClientIp(request);
                com.scheduler.entity.SysUser sysUser = userService.getByUsername(user.getUsername());
                if (sysUser != null) {
                    userService.updateLoginInfo(sysUser.getId(), loginIp);
                }
                
                // 返回成功响应
                response.setContentType("application/json;charset=UTF-8");
                response.setStatus(HttpServletResponse.SC_OK);
                
                Result<Map<String, Object>> result = Result.success(data, "登录成功");
                ObjectMapper objectMapper = new ObjectMapper();
                response.getWriter().write(objectMapper.writeValueAsString(result));
            }
        };
    }

    /**
     * 登录失败处理器
     */
    @Bean
    public AuthenticationFailureHandler authenticationFailureHandler() {
        return new AuthenticationFailureHandler() {
            @Override
            public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response, 
                                                  AuthenticationException exception) throws IOException, ServletException {
                // 返回失败响应
                response.setContentType("application/json;charset=UTF-8");
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                
                Result<Void> result = Result.error(401, "登录失败：" + exception.getMessage());
                ObjectMapper objectMapper = new ObjectMapper();
                response.getWriter().write(objectMapper.writeValueAsString(result));
            }
        };
    }

    /**
     * 登出成功处理器
     */
    @Bean
    public LogoutSuccessHandler logoutSuccessHandler() {
        return new LogoutSuccessHandler() {
            @Override
            public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response, 
                                         Authentication authentication) throws IOException, ServletException {
                // 返回成功响应
                response.setContentType("application/json;charset=UTF-8");
                response.setStatus(HttpServletResponse.SC_OK);
                
                Result<Void> result = Result.success("登出成功");
                ObjectMapper objectMapper = new ObjectMapper();
                response.getWriter().write(objectMapper.writeValueAsString(result));
            }
        };
    }

    /**
     * 获取客户端 IP 地址
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 多个代理时，取第一个 IP
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
