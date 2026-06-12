package com.mobile.assistant.admin.auth.service.impl;

import com.mobile.assistant.admin.auth.dto.ChangePasswordRequest;
import com.mobile.assistant.admin.auth.service.AuthService;
import com.mobile.assistant.admin.auth.util.AdminJwtUtil;
import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.config.AdminLockConfig;
import com.mobile.assistant.admin.entity.Admin;
import com.mobile.assistant.admin.log.service.AuditLogService;
import com.mobile.assistant.admin.mapper.AdminMapper;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.result.ResultCode;
import com.mobile.assistant.admin.auth.util.AdminPasswordEncoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AdminMapper adminMapper;
    private final AdminJwtUtil adminJwtUtil;
    private final StringRedisTemplate redisTemplate;
    private final AuditLogService auditLogService;
    private final AdminLockConfig adminLockConfig;

    @Override
    public Map<String, Object> login(String username, String password, String ip) {
        Admin admin = adminMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Admin>()
                        .eq(Admin::getUsername, username));

        if (admin == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }

        log.info("[AUTH DEBUG] 用户查询成功: id={}, username={}, hash={}, status={}, failCount={}, lockedUntil={}",
                admin.getId(), admin.getUsername(), admin.getPasswordHash(),
                admin.getStatus(), admin.getLoginFailCount(), admin.getLockedUntil());
        log.info("[AUTH DEBUG] 接收到的密码: {}", password);
        log.info("[AUTH DEBUG] 密码长度: {}", password != null ? password.length() : 0);

        boolean matches = AdminPasswordEncoder.matches(password, admin.getPasswordHash());
        log.info("[AUTH DEBUG] 密码验证结果: {}", matches);

        if (admin.getStatus() == 0) {
            throw new BusinessException(ResultCode.USER_DISABLED, "该账号已被禁用");
        }

        if (admin.getLockedUntil() != null && admin.getLockedUntil().isAfter(LocalDateTime.now())) {
            throw new BusinessException(ResultCode.ADMIN_LOCKED);
        }

        if (!matches) {
            int failCount = admin.getLoginFailCount() + 1;
            admin.setLoginFailCount(failCount);

            if (failCount >= adminLockConfig.getMaxFailAttempts()) {
                admin.setLockedUntil(LocalDateTime.now().plusSeconds(adminLockConfig.getLockDurationSeconds()));
                log.warn("[AUTH] 连续{}次失败，账号锁定{}秒, adminId={}",
                        adminLockConfig.getMaxFailAttempts(),
                        adminLockConfig.getLockDurationSeconds(),
                        admin.getId());
            }

            adminMapper.updateById(admin);
            auditLogService.record(admin.getId(), admin.getRole(), "login_failed", null, null, "登录失败：密码错误", ip);
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }

        admin.setLoginFailCount(0);
        admin.setLockedUntil(null);
        adminMapper.updateById(admin);

        String sessionKey = "admin:session:" + admin.getId();
        String oldToken = redisTemplate.opsForValue().get(sessionKey);
        if (oldToken != null) {
            redisTemplate.opsForValue().set("admin:blacklist:" + oldToken, "", 8, TimeUnit.HOURS);
            log.info("[AUTH] 旧会话已踢下线, adminId={}", admin.getId());
        }

        String token = adminJwtUtil.generateToken(admin.getId(), admin.getRole());
        redisTemplate.opsForValue().set(sessionKey, token, 8, TimeUnit.HOURS);

        auditLogService.record(admin.getId(), admin.getRole(), "login", null, null, null, ip);

        log.info("[AUTH] 登录成功, adminId={}, role={}", admin.getId(), admin.getRole());

        boolean isSuper = "super_admin".equals(admin.getRole());
        Map<String, Object> adminInfo = new HashMap<>();
        adminInfo.put("id", admin.getId());
        adminInfo.put("username", admin.getUsername());
        adminInfo.put("nickname", admin.getNickname());
        adminInfo.put("role", admin.getRole());
        adminInfo.put("roleText", isSuper ? "超级管理员" : "运营");

        Map<String, Boolean> permissions = new HashMap<>();
        permissions.put("canManageAdmins", isSuper);
        permissions.put("canViewLogs", isSuper);
        permissions.put("canViewAllData", isSuper);
        permissions.put("canUnban", isSuper);

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("adminInfo", adminInfo);
        data.put("permissions", permissions);

        return data;
    }

    @Override
    public void logout() {
        String token = AdminContext.getToken();
        if (token != null) {
            redisTemplate.opsForValue().set("admin:blacklist:" + token, "", 8, TimeUnit.HOURS);
            Long adminId = AdminContext.getAdminId();
            if (adminId != null) {
                redisTemplate.delete("admin:session:" + adminId);
            }
            log.info("[AUTH] 登出成功, adminId={}", adminId);
        }
    }

    @Override
    public void changePassword(ChangePasswordRequest req) {
        long adminId = AdminContext.requiredAdminId();

        Admin admin = adminMapper.selectById(adminId);
        if (admin == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "管理员不存在");
        }

        if (!AdminPasswordEncoder.matches(req.getOldPassword(), admin.getPasswordHash())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "原密码错误");
        }

        String newPassword = req.getNewPassword();
        if (newPassword.length() < 8) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "新密码至少8位");
        }
        if (!newPassword.matches(".*[a-zA-Z].*") || !newPassword.matches(".*[0-9].*")) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "新密码必须包含字母和数字");
        }

        admin.setPasswordHash(AdminPasswordEncoder.encode(newPassword));
        adminMapper.updateById(admin);

        log.info("[AUTH] 密码修改成功, adminId={}", adminId);
    }
}
