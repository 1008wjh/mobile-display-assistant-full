package com.mobile.assistant.admin.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mobile.assistant.admin.auth.service.ManageService;
import com.mobile.assistant.admin.config.AdminContext;
import com.mobile.assistant.admin.entity.Admin;
import com.mobile.assistant.admin.log.service.AuditLogService;
import com.mobile.assistant.admin.mapper.AdminMapper;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.ResultCode;
import com.mobile.assistant.admin.auth.util.AdminPasswordEncoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ManageServiceImpl implements ManageService {

    private final AdminMapper adminMapper;
    private final AuditLogService auditLogService;

    private void checkSuperAdmin() {
        if (!AdminContext.isSuperAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "暂无操作权限");
        }
    }

    private void checkNotSelf(Long targetId) {
        if (targetId.equals(AdminContext.getAdminId())) {
            throw new BusinessException(ResultCode.CANNOT_OPERATE_SELF);
        }
    }

    @Override
    public PageResponse<Map<String, Object>> list(int page, int limit) {
        checkSuperAdmin();

        Page<Admin> adminPage = adminMapper.selectPage(
                new Page<>(page, limit),
                new LambdaQueryWrapper<Admin>().orderByDesc(Admin::getCreatedAt));

        List<Map<String, Object>> list = adminPage.getRecords().stream().map(a -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", a.getId());
            m.put("username", a.getUsername());
            m.put("nickname", a.getNickname());
            m.put("role", a.getRole());
            m.put("status", a.getStatus());
            m.put("createdAt", a.getCreatedAt());
            return m;
        }).collect(Collectors.toList());

        return PageResponse.of(adminPage.getTotal(), list);
    }

    @Override
    public Map<String, Object> create(String username, String password, String nickname, String role) {
        checkSuperAdmin();

        Long exists = adminMapper.selectCount(
                new LambdaQueryWrapper<Admin>().eq(Admin::getUsername, username));
        if (exists > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户名已存在");
        }

        Admin admin = new Admin();
        admin.setUsername(username);
        admin.setPasswordHash(AdminPasswordEncoder.encode(password));
        admin.setNickname(nickname);
        admin.setRole(role != null ? role : "admin");
        adminMapper.insert(admin);

        auditLogService.record(AdminContext.getAdminId(), AdminContext.getRole(),
                "create_admin", "admin", admin.getId(), "创建管理员：" + username, null);

        log.info("[MANAGE] 创建管理员成功, id={}, username={}", admin.getId(), username);
        return Map.of("id", admin.getId());
    }

    @Override
    public void update(Long id, String nickname, String role) {
        checkSuperAdmin();
        checkNotSelf(id);

        Admin admin = new Admin();
        admin.setId(id);
        admin.setNickname(nickname);
        admin.setRole(role);
        adminMapper.updateById(admin);

        log.info("[MANAGE] 更新管理员成功, id={}", id);
    }

    @Override
    public void toggleStatus(Long id, int status) {
        checkSuperAdmin();
        checkNotSelf(id);

        Admin admin = new Admin();
        admin.setId(id);
        admin.setStatus(status);
        adminMapper.updateById(admin);

        log.info("[MANAGE] 管理员状态变更, id={}, status={}", id, status);
    }

    @Override
    public void resetPassword(Long id, String newPassword) {
        checkSuperAdmin();
        checkNotSelf(id);

        Admin admin = new Admin();
        admin.setId(id);
        admin.setPasswordHash(AdminPasswordEncoder.encode(newPassword));
        adminMapper.updateById(admin);

        log.info("[MANAGE] 重置密码成功, id={}", id);
    }
}
