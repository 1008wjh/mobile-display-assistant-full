package com.mobile.assistant.merchant.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mobile.assistant.common.auth.entity.UserLoginIdentity;
import com.mobile.assistant.common.auth.mapper.UserLoginIdentityMapper;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.result.ResultCode;
import com.mobile.assistant.merchant.entity.User;
import com.mobile.assistant.merchant.mapper.UserMapper;
import com.mobile.assistant.merchant.user.dto.MerchantSettingsDTO;
import com.mobile.assistant.merchant.user.dto.UpdatePhoneDTO;
import com.mobile.assistant.merchant.user.service.UserService;
import com.mobile.assistant.merchant.user.vo.MerchantSettingsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

/**
 * 用户服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final UserLoginIdentityMapper identityMapper;
    private final StringRedisTemplate redisTemplate;

    private static final String SMS_CODE_KEY_PREFIX = "sms:code:";

    // ==================== 设置相关 ====================

    @Override
    public MerchantSettingsVO getSettings(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        return MerchantSettingsVO.builder()
                .id(user.getId())
                .nickname(user.getNickname())
                .phone(user.getPhone())
                .avatar(user.getAvatar())
                .defaultContactPhone(user.getDefaultContactPhone())
                .isWatermarkOn(user.getIsWatermarkEnabled() != null && user.getIsWatermarkEnabled() == 1)
                .isNotificationOn(user.getIsNotificationEnabled() == null || user.getIsNotificationEnabled() == 1)
                .isWechatBound(user.getOpenid() != null && !user.getOpenid().isBlank())
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSettings(Long userId, MerchantSettingsDTO dto) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        user.setDefaultContactPhone(dto.getDefaultContactPhone());
        user.setIsWatermarkEnabled(Boolean.TRUE.equals(dto.getIsWatermarkOn()) ? 1 : 0);
        user.setIsNotificationEnabled(Boolean.TRUE.equals(dto.getIsNotificationOn()) ? 1 : 0);
        userMapper.updateById(user);

        log.info("商家设置更新成功: userId={}", userId);
    }

    // ==================== 安全相关 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePhone(Long userId, UpdatePhoneDTO dto) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        // 验证短信验证码
        String codeKey = SMS_CODE_KEY_PREFIX + dto.getNewPhone();
        String cachedCode = redisTemplate.opsForValue().get(codeKey);
        if (cachedCode == null || !cachedCode.equals(dto.getSmsCode())) {
            throw new BusinessException(ResultCode.SMS_CODE_ERROR);
        }

        // 检查新手机号是否已被其他用户绑定
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getPhone, dto.getNewPhone()).ne(User::getId, userId);
        if (userMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该手机号已被其他账号绑定");
        }

        // 更新手机号
        user.setPhone(dto.getNewPhone());
        userMapper.updateById(user);

        // 删除已使用的验证码
        redisTemplate.delete(codeKey);

        log.info("用户手机号更换成功: userId={}, newPhone={}", userId, dto.getNewPhone());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deactivateAccount(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        // 逻辑删除（@TableLogic 注解会自动将 deleteById 转为 UPDATE is_deleted = 1）
        userMapper.deleteById(userId);

        log.info("用户账号已注销: userId={}", userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindWechat(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        boolean hasOpenid = user.getOpenid() != null && !user.getOpenid().isBlank();
        boolean hasUnionid = user.getUnionid() != null && !user.getUnionid().isBlank();
        if (!hasOpenid && !hasUnionid) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前账号未绑定微信");
        }

        // 防止解绑后无任何登录方式：必须存在激活态手机号身份
        LambdaQueryWrapper<UserLoginIdentity> phoneWrapper = new LambdaQueryWrapper<>();
        phoneWrapper.eq(UserLoginIdentity::getUserId, userId)
                .eq(UserLoginIdentity::getIdentityType, "phone")
                .eq(UserLoginIdentity::getStatus, 1);
        if (identityMapper.selectCount(phoneWrapper) == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "解绑微信前请先绑定手机号");
        }

        // 清空 users 表的 openid/unionid
        user.setOpenid(null);
        user.setUnionid(null);
        userMapper.updateById(user);

        // 停用 wechat_openid / wechat_unionid 身份记录（status=0）
        LambdaUpdateWrapper<UserLoginIdentity> disableWrapper = new LambdaUpdateWrapper<>();
        disableWrapper.eq(UserLoginIdentity::getUserId, userId)
                .in(UserLoginIdentity::getIdentityType, "wechat_openid", "wechat_unionid")
                .set(UserLoginIdentity::getStatus, 0);
        identityMapper.update(null, disableWrapper);

        log.info("用户微信解绑成功: userId={}", userId);
    }
}
