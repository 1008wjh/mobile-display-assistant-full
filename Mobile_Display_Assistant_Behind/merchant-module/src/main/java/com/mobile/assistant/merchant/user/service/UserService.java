package com.mobile.assistant.merchant.user.service;

import com.mobile.assistant.merchant.user.dto.MerchantSettingsDTO;
import com.mobile.assistant.merchant.user.dto.UpdatePhoneDTO;
import com.mobile.assistant.merchant.user.vo.MerchantSettingsVO;

/**
 * 用户服务接口
 */
public interface UserService {

    /**
     * 获取商家设置信息
     */
    MerchantSettingsVO getSettings(Long userId);

    /**
     * 更新设置
     */
    void updateSettings(Long userId, MerchantSettingsDTO dto);

    /**
     * 更换绑定手机
     */
    void updatePhone(Long userId, UpdatePhoneDTO dto);

    /**
     * 注销账号（逻辑删除 + 清除登录状态）
     */
    void deactivateAccount(Long userId);

    /**
     * 解绑微信：清空 openid/unionid 并停用对应身份记录
     * 要求用户必须已绑定手机号（否则将无法登录）
     */
    void unbindWechat(Long userId);
}
