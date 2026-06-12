package com.mobile.assistant.merchant.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.exceptions.MybatisPlusException;
import com.mobile.assistant.common.auth.entity.UserLoginIdentity;
import com.mobile.assistant.common.auth.mapper.UserLoginIdentityMapper;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.result.ResultCode;
import com.mobile.assistant.common.sms.SmsProperties;
import com.mobile.assistant.common.sms.SmsService;
import com.mobile.assistant.common.util.JwtUtil;
import com.mobile.assistant.common.wechat.WechatProperties;
import com.mobile.assistant.merchant.auth.dto.PhoneLoginRequest;
import com.mobile.assistant.merchant.auth.dto.SmsCodeRequest;
import com.mobile.assistant.merchant.auth.dto.WechatLoginRequest;
import com.mobile.assistant.merchant.auth.service.AuthService;
import com.mobile.assistant.merchant.auth.vo.LoginResponse;
import com.mobile.assistant.merchant.auth.vo.UserInfoVO;
import com.mobile.assistant.merchant.entity.User;
import com.mobile.assistant.merchant.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String SMS_CODE_KEY_PREFIX = "sms:code:";
    private static final String SMS_LIMIT_KEY_PREFIX = "sms:limit:";
    private static final String IDENTITY_PHONE = "phone";
    private static final String IDENTITY_WECHAT_OPENID = "wechat_openid";
    private static final String IDENTITY_WECHAT_UNIONID = "wechat_unionid";
    private static final String IDENTITY_APPID = "";
    private static final int SMS_CODE_EXPIRE_MINUTES = 5;
    private static final int SMS_SEND_INTERVAL = 60;

    private final UserMapper userMapper;
    private final UserLoginIdentityMapper identityMapper;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;
    private final SmsService smsService;
    private final SmsProperties smsProperties;
    private final WechatProperties wechatProperties;

    private final RestTemplate restTemplate = buildRestTemplate();

    private static RestTemplate buildRestTemplate() {
        RestTemplate rt = new RestTemplate();
        MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter();
        List<MediaType> supportedTypes = new ArrayList<>(converter.getSupportedMediaTypes());
        supportedTypes.add(MediaType.TEXT_PLAIN);
        converter.setSupportedMediaTypes(supportedTypes);
        rt.getMessageConverters().add(converter);
        return rt;
    }

    @Override
    public void sendSmsCode(SmsCodeRequest request) {
        String phone = request.getPhone();
        String limitKey = SMS_LIMIT_KEY_PREFIX + phone;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(limitKey))) {
            throw new BusinessException(ResultCode.SMS_SEND_FAILED, "验证码已发送，请60秒后重试");
        }

        String code = generateSmsCode();
        redisTemplate.opsForValue().set(SMS_CODE_KEY_PREFIX + phone, code, SMS_CODE_EXPIRE_MINUTES, TimeUnit.MINUTES);
        redisTemplate.opsForValue().set(limitKey, "1", SMS_SEND_INTERVAL, TimeUnit.SECONDS);

        log.info("[AUTH] sms code sent phone={}", phone);
        smsService.sendVerifyCode(phone, code);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginResponse loginByPhone(PhoneLoginRequest request) {
        String phone = request.getPhone();
        String cachedCode = redisTemplate.opsForValue().get(SMS_CODE_KEY_PREFIX + phone);
        if (cachedCode == null) {
            throw new BusinessException(ResultCode.SMS_CODE_EXPIRED);
        }
        if (!cachedCode.equals(request.getCode())) {
            throw new BusinessException(ResultCode.SMS_CODE_ERROR);
        }
        redisTemplate.delete(SMS_CODE_KEY_PREFIX + phone);

        User user = resolvePhoneUser(phone);
        if (isDisabled(user)) {
            throw new BusinessException(ResultCode.USER_DISABLED, user.getDisableReason());
        }
        bindIdentity(user.getId(), IDENTITY_PHONE, phone);
        touchUserPhone(user, phone);
        userMapper.updateById(user);
        return buildLoginResponse(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginResponse loginByWechat(WechatLoginRequest request) {
        Map<String, Object> wechatResp = requestWechatSession(request.getCode());
        String openid = stringValue(wechatResp.get("openid"));
        String unionid = stringValue(wechatResp.get("unionid"));

        if (openid == null || openid.isBlank()) {
            String errMsg = stringValue(wechatResp.getOrDefault("errmsg", "wechat login failed"));
            throw new BusinessException(ResultCode.UNAUTHORIZED, errMsg);
        }

        String phoneNumber = null;
        if (request.getPhoneCode() != null && !request.getPhoneCode().isBlank()) {
            phoneNumber = requestWechatPhoneNumber(request.getPhoneCode());
        }

        User user = resolveWechatUser(openid, unionid, phoneNumber);
        if (isDisabled(user)) {
            throw new BusinessException(ResultCode.USER_DISABLED, user.getDisableReason());
        }

        applyWechatProfile(user, request.getNickname(), request.getAvatar());
        bindIdentity(user.getId(), IDENTITY_WECHAT_OPENID, openid);
        if (unionid != null && !unionid.isBlank()) {
            bindIdentity(user.getId(), IDENTITY_WECHAT_UNIONID, unionid);
        }
        if (phoneNumber != null && !phoneNumber.isBlank()) {
            bindIdentity(user.getId(), IDENTITY_PHONE, phoneNumber);
            touchUserPhone(user, phoneNumber);
        }
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);

        return buildLoginResponse(user, openid);
    }

    @Override
    public void logout(String token) {
        log.info("[AUTH] logout");
    }

    private LoginResponse buildLoginResponse(User user) {
        return buildLoginResponse(user, user.getOpenid());
    }

    private LoginResponse buildLoginResponse(User user, String openid) {
        String token = jwtUtil.generateToken(user.getId(), openid);
        UserInfoVO userInfoVO = UserInfoVO.builder()
                .id(user.getId())
                .nickname(user.getNickname())
                .phone(user.getPhone())
                .avatar(user.getAvatar())
                .role(user.getRole())
                .status(user.getStatus())
                .build();
        return LoginResponse.builder()
                .token(token)
                .userInfo(userInfoVO)
                .role(user.getRole())
                .build();
    }

    private User resolvePhoneUser(String phone) {
        User user = findUserByPhone(phone);
        if (user != null) {
            return user;
        }
        User created = new User();
        created.setPhone(phone);
        created.setNickname("用户" + suffix(phone));
        created.setAvatar("");
        created.setRole("user");
        created.setStatus(1);
        created.setCreatedAt(LocalDateTime.now());
        created.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(created);
        bindIdentity(created.getId(), IDENTITY_PHONE, phone);
        return created;
    }

    private User resolveWechatUser(String openid, String unionid, String phoneNumber) {
        User byUnionid = findUserByIdentity(IDENTITY_WECHAT_UNIONID, unionid);
        User byOpenid = findUserByIdentity(IDENTITY_WECHAT_OPENID, openid);
        User byPhone = phoneNumber == null || phoneNumber.isBlank() ? null : findUserByPhone(phoneNumber);

        // 收集所有找到的不同用户
        LinkedHashSet<Long> candidateIds = new LinkedHashSet<>();
        User firstFound = null;
        if (byUnionid != null) { candidateIds.add(byUnionid.getId()); firstFound = byUnionid; }
        if (byOpenid != null) { candidateIds.add(byOpenid.getId()); if (firstFound == null) firstFound = byOpenid; }
        if (byPhone != null) { candidateIds.add(byPhone.getId()); if (firstFound == null) firstFound = byPhone; }

        if (candidateIds.isEmpty()) {
            // 全部未找到，创建新用户
            User created = new User();
            created.setOpenid(openid);
            created.setUnionid(unionid);
            created.setPhone(phoneNumber);
            created.setNickname("微信用户" + suffix(phoneNumber != null ? phoneNumber : openid));
            created.setAvatar("");
            created.setRole("user");
            created.setStatus(1);
            created.setCreatedAt(LocalDateTime.now());
            created.setUpdatedAt(LocalDateTime.now());
            userMapper.insert(created);
            return created;
        }

        if (candidateIds.size() == 1) {
            // 只找到一个用户，直接返回
            return firstFound;
        }

        // 找到多个不同用户，需要合并：优先保留手机号对应的旧账号
        User target = byPhone != null ? byPhone : firstFound;
        User toRemove = null;
        if (byOpenid != null && !byOpenid.getId().equals(target.getId())) {
            toRemove = byOpenid;
        } else if (byUnionid != null && !byUnionid.getId().equals(target.getId())) {
            toRemove = byUnionid;
        }

        if (toRemove != null) {
            log.info("[AUTH] 合并账号: 将微信身份从用户{}迁移到用户{}", toRemove.getId(), target.getId());
            if (toRemove.getOpenid() != null && !toRemove.getOpenid().isBlank()) {
                rebindIdentity(toRemove.getId(), target.getId(), IDENTITY_WECHAT_OPENID, toRemove.getOpenid());
                target.setOpenid(toRemove.getOpenid());
            }
            if (toRemove.getUnionid() != null && !toRemove.getUnionid().isBlank()) {
                rebindIdentity(toRemove.getId(), target.getId(), IDENTITY_WECHAT_UNIONID, toRemove.getUnionid());
                target.setUnionid(toRemove.getUnionid());
            }
            toRemove.setIsDeleted(1);
            toRemove.setUpdatedAt(LocalDateTime.now());
            userMapper.updateById(toRemove);
        }

        return target;
    }

    /**
     * 将身份记录从一个用户迁移到另一个用户
     */
    private void rebindIdentity(Long fromUserId, Long toUserId, String identityType, String identifier) {
        UserLoginIdentity identity = identityMapper.selectActiveIdentity(identityType, IDENTITY_APPID, identifier);
        if (identity != null && identity.getUserId().equals(fromUserId)) {
            identity.setUserId(toUserId);
            identity.setUpdatedAt(LocalDateTime.now());
            identityMapper.updateById(identity);
        }
    }

    private User findUserByPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        UserLoginIdentity identity = identityMapper.selectActiveIdentity(IDENTITY_PHONE, IDENTITY_APPID, phone);
        if (identity != null) {
            User user = userMapper.selectById(identity.getUserId());
            if (user != null) {
                return user;
            }
        }
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getPhone, phone);
        User user = userMapper.selectOne(wrapper);
        if (user != null) {
            bindIdentity(user.getId(), IDENTITY_PHONE, phone);
        }
        return user;
    }

    private User findUserByIdentity(String identityType, String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return null;
        }
        UserLoginIdentity identity = identityMapper.selectActiveIdentity(identityType, IDENTITY_APPID, identifier);
        if (identity != null) {
            User user = userMapper.selectById(identity.getUserId());
            if (user != null) {
                return user;
            }
        }
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (IDENTITY_WECHAT_OPENID.equals(identityType)) {
            wrapper.eq(User::getOpenid, identifier);
        } else if (IDENTITY_WECHAT_UNIONID.equals(identityType)) {
            wrapper.eq(User::getUnionid, identifier);
        } else {
            return null;
        }
        User user = userMapper.selectOne(wrapper);
        if (user != null) {
            bindIdentity(user.getId(), identityType, identifier);
        }
        return user;
    }

    private void bindIdentity(Long userId, String identityType, String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return;
        }
        UserLoginIdentity existing = identityMapper.selectActiveIdentity(identityType, IDENTITY_APPID, identifier);
        if (existing != null) {
            if (!existing.getUserId().equals(userId)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "登录凭证已绑定其他账号");
            }
            identityMapper.markLogin(existing.getId());
            return;
        }

        UserLoginIdentity created = new UserLoginIdentity();
        created.setUserId(userId);
        created.setIdentityType(identityType);
        created.setAppid(IDENTITY_APPID);
        created.setIdentifier(identifier);
        created.setVerified(1);
        created.setStatus(1);
        created.setCreatedAt(LocalDateTime.now());
        created.setUpdatedAt(LocalDateTime.now());
        try {
            identityMapper.insert(created);
        } catch (DuplicateKeyException ex) {
            UserLoginIdentity latest = identityMapper.selectActiveIdentity(identityType, IDENTITY_APPID, identifier);
            if (latest != null && !latest.getUserId().equals(userId)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "登录凭证已绑定其他账号");
            }
            if (latest == null) {
                throw new MybatisPlusException("failed to bind identity");
            }
        }
    }

    private void applyWechatProfile(User user, String nickname, String avatar) {
        if (nickname != null && !nickname.isBlank()) {
            user.setNickname(nickname.trim());
        } else if (user.getNickname() == null || user.getNickname().isBlank()) {
            user.setNickname("微信用户" + suffix(user.getPhone() != null ? user.getPhone() : user.getOpenid()));
        }
        if (avatar != null && !avatar.isBlank()) {
            String trimmed = avatar.trim();
            // 只接受腾讯云COS域名的URL，拒绝 http://tmp/ 等临时路径
            if (trimmed.startsWith("https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/")) {
                user.setAvatar(trimmed);
            }
        }
    }

    private void touchUserPhone(User user, String phone) {
        if (phone != null && !phone.isBlank()) {
            user.setPhone(phone);
        }
        user.setUpdatedAt(LocalDateTime.now());
    }

    private boolean isDisabled(User user) {
        return user.getStatus() != null && user.getStatus() == 0;
    }

    private String generateSmsCode() {
        java.security.SecureRandom random = new java.security.SecureRandom();
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            code.append(random.nextInt(10));
        }
        return code.toString();
    }

    private String getWechatAccessToken() {
        String url = String.format(
                "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid=%s&secret=%s",
                wechatProperties.getAppid(),
                wechatProperties.getSecret()
        );
        @SuppressWarnings("unchecked")
        Map<String, Object> resp = restTemplate.getForObject(url, Map.class);
        if (resp == null || resp.get("access_token") == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "failed to get access token");
        }
        return (String) resp.get("access_token");
    }

    @SuppressWarnings("unchecked")
    private String requestWechatPhoneNumber(String phoneCode) {
        String accessToken = getWechatAccessToken();
        String phoneUrl = "https://api.weixin.qq.com/wxa/business/getuserphonenumber?access_token=" + accessToken;
        Map<String, String> phoneBody = new HashMap<>();
        phoneBody.put("code", phoneCode);
        Map<String, Object> phoneResp = restTemplate.postForObject(phoneUrl, phoneBody, Map.class);
        if (phoneResp == null || !Integer.valueOf(0).equals(phoneResp.get("errcode"))) {
            String errMsg = phoneResp != null ? String.valueOf(phoneResp.getOrDefault("errmsg", "get phone number failed")) : "get phone number failed";
            throw new BusinessException(ResultCode.BAD_REQUEST, errMsg);
        }

        Map<String, Object> phoneInfo = (Map<String, Object>) phoneResp.get("phone_info");
        String phoneNumber = phoneInfo == null ? null : (String) phoneInfo.get("purePhoneNumber");
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "phone number missing");
        }
        return phoneNumber;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> requestWechatSession(String code) {
        String url = String.format(
                "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
                wechatProperties.getAppid(),
                wechatProperties.getSecret(),
                code
        );
        return restTemplate.getForObject(url, Map.class);
    }

    private String suffix(String value) {
        if (value == null || value.isBlank()) {
            return "0000";
        }
        return value.length() <= 4 ? value : value.substring(value.length() - 4);
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
