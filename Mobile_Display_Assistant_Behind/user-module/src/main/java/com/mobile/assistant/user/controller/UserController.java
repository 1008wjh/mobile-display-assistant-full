package com.mobile.assistant.user.controller;

import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.common.util.UserContext;
import com.mobile.assistant.phone.vo.PhoneSimpleVO;
import com.mobile.assistant.user.dto.PhoneActionRequest;
import com.mobile.assistant.user.dto.UpdateProfileRequest;
import com.mobile.assistant.user.service.UserService;
import com.mobile.assistant.user.vo.UserProfileVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 用户控制器
 */
@RestController
@RequestMapping("/v1/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 获取用户个人信息
     */
    @GetMapping("/profile")
    public Result<UserProfileVO> getProfile() {
        Long userId = UserContext.getUserId();
        UserProfileVO profile = userService.getProfile(userId);
        return Result.success(profile, "查询成功");
    }

    /**
     * 更新用户信息
     */
    @PutMapping("/profile")
    public Result<Void> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        Long userId = UserContext.getUserId();
        userService.updateProfile(userId, request);
        return Result.success(null, "更新成功");
    }

    /**
     * 获取收藏列表
     */
    @GetMapping("/favorites")
    public Result<List<PhoneSimpleVO>> getFavorites() {
        Long userId = UserContext.getUserId();
        List<PhoneSimpleVO> favorites = userService.getFavorites(userId);
        return Result.success(favorites, "查询成功");
    }

    /**
     * 切换收藏状态
     */
    @PostMapping("/favorites/toggle")
    public Result<Map<String, Boolean>> toggleFavorite(@Valid @RequestBody PhoneActionRequest request) {
        Long userId = UserContext.getUserId();
        Map<String, Boolean> result = userService.toggleFavorite(userId, request.getPhoneId());
        return Result.success(result, "操作成功");
    }

    /**
     * 获取浏览历史
     */
    @GetMapping("/history")
    public Result<List<PhoneSimpleVO>> getHistory() {
        Long userId = UserContext.getUserId();
        List<PhoneSimpleVO> history = userService.getHistory(userId);
        return Result.success(history, "查询成功");
    }

    /**
     * 上报浏览历史
     */
    @PostMapping("/history")
    public Result<Map<String, Object>> reportHistory(@Valid @RequestBody PhoneActionRequest request) {
        Long userId = UserContext.getUserId();
        Map<String, Object> result = userService.reportHistory(userId, request.getPhoneId());
        return Result.success(result, "上报成功");
    }
}
