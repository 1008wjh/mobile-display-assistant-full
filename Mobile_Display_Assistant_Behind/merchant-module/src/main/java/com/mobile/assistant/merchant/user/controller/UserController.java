package com.mobile.assistant.merchant.user.controller;

import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.common.util.UserContext;
import com.mobile.assistant.merchant.user.dto.MerchantSettingsDTO;
import com.mobile.assistant.merchant.user.dto.UpdatePhoneDTO;
import com.mobile.assistant.merchant.user.service.UserService;
import com.mobile.assistant.merchant.user.vo.MerchantSettingsVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 商家设置与账户安全控制器
 */
@RestController
@RequestMapping("/v1/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // ==================== 设置 ====================

    /**
     * 获取商家设置信息（回显到设置页面）
     */
    @GetMapping("/settings")
    public Result<MerchantSettingsVO> getSettings() {
        Long userId = UserContext.getUserId();
        return Result.success(userService.getSettings(userId), "查询成功");
    }

    /**
     * 更新业务与通用设置
     */
    @PutMapping("/settings")
    public Result<Void> updateSettings(@Valid @RequestBody MerchantSettingsDTO dto) {
        Long userId = UserContext.getUserId();
        userService.updateSettings(userId, dto);
        return Result.success(null, "保存成功");
    }

    // ==================== 安全 ====================

    /**
     * 更换绑定手机
     */
    @PutMapping("/phone")
    public Result<Void> updatePhone(@Valid @RequestBody UpdatePhoneDTO dto) {
        Long userId = UserContext.getUserId();
        userService.updatePhone(userId, dto);
        return Result.success(null, "手机号更换成功");
    }

    /**
     * 注销账号（逻辑删除）
     */
    @DeleteMapping("/account")
    public Result<Void> deactivateAccount() {
        Long userId = UserContext.getUserId();
        userService.deactivateAccount(userId);
        return Result.success(null, "账号已注销");
    }

    /**
     * 解绑微信（清空 openid/unionid；要求已绑定手机号）
     */
    @DeleteMapping("/wechat-bind")
    public Result<Void> unbindWechat() {
        Long userId = UserContext.getUserId();
        userService.unbindWechat(userId);
        return Result.success(null, "微信解绑成功");
    }
}
