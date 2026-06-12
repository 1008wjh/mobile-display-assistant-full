package com.mobile.assistant.user.service;

import com.mobile.assistant.user.dto.UpdateProfileRequest;
import com.mobile.assistant.user.vo.UserProfileVO;
import com.mobile.assistant.phone.vo.PhoneSimpleVO;

import java.util.List;
import java.util.Map;

/**
 * 用户服务接口
 */
public interface UserService {

    /**
     * 获取用户个人信息
     */
    UserProfileVO getProfile(Long userId);

    /**
     * 更新用户信息
     */
    void updateProfile(Long userId, UpdateProfileRequest request);

    /**
     * 获取收藏列表
     */
    List<PhoneSimpleVO> getFavorites(Long userId);

    /**
     * 切换收藏状态
     */
    Map<String, Boolean> toggleFavorite(Long userId, Long phoneId);

    /**
     * 获取浏览历史
     */
    List<PhoneSimpleVO> getHistory(Long userId);

    /**
     * 上报浏览历史
     */
    Map<String, Object> reportHistory(Long userId, Long phoneId);
}
