package com.mobile.assistant.user.auth.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.exceptions.MybatisPlusException;
import com.mobile.assistant.common.auth.entity.UserLoginIdentity;
import com.mobile.assistant.common.auth.mapper.UserLoginIdentityMapper;
import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.common.sms.SmsProperties;
import com.mobile.assistant.common.sms.SmsService;
import com.mobile.assistant.common.tencent.TencentImService;
import com.mobile.assistant.common.util.JwtUtil;
import com.mobile.assistant.common.util.PasswordEncoder;
import com.mobile.assistant.common.wechat.WechatProperties;
import com.mobile.assistant.user.auth.dto.PasswordLoginRequest;
import com.mobile.assistant.user.auth.dto.PhoneLoginRequest;
import com.mobile.assistant.user.auth.dto.SmsCodeRequest;
import com.mobile.assistant.user.auth.dto.WechatLoginRequest;
import com.mobile.assistant.user.auth.dto.WechatPhoneRequest;
import com.mobile.assistant.user.auth.vo.LoginResponse;
import com.mobile.assistant.user.auth.vo.UserInfoVO;
import com.mobile.assistant.user.entity.User;
import com.mobile.assistant.user.mapper.UserMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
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
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class AuthController {

    private static final String WECHAT_SESSION_KEY_PREFIX = "wechat:session:";
    private static final String SMS_CODE_KEY_PREFIX = "sms:code:";
    private static final String SMS_LIMIT_KEY_PREFIX = "sms:limit:";
    private static final String IDENTITY_PHONE = "phone";
    private static final String IDENTITY_WECHAT_OPENID = "wechat_openid";
    private static final String IDENTITY_WECHAT_UNIONID = "wechat_unionid";
    private static final String IDENTITY_APPID = "";
    private static final long WECHAT_SESSION_EXPIRE_DAYS = 7;
    private static final int SMS_CODE_EXPIRE_MINUTES = 5;
    private static final int SMS_SEND_INTERVAL = 60;

    private final UserMapper userMapper;
    private final UserLoginIdentityMapper identityMapper;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;
    private final WechatProperties wechatProperties;
    private final TencentImService tencentImService;
    private final SmsService smsService;
    private final SmsProperties smsProperties;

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

    @PostMapping("/sms/send-code")
    public Result<Void> sendSmsCode(@Valid @RequestBody SmsCodeRequest request) {
        String phone = request.getPhone();
        String limitKey = SMS_LIMIT_KEY_PREFIX + phone;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(limitKey))) {
            return Result.error(1001, "验证码已发送，请60秒后重试");
        }

        String code = generateSmsCode();
        redisTemplate.opsForValue().set(SMS_CODE_KEY_PREFIX + phone, code, SMS_CODE_EXPIRE_MINUTES, TimeUnit.MINUTES);
        redisTemplate.opsForValue().set(limitKey, "1", SMS_SEND_INTERVAL, TimeUnit.SECONDS);
        smsService.sendVerifyCode(phone, code);
        log.info("[AUTH] sms code sent phone={}", phone);
        return Result.success(null, "验证码已发送");
    }

    @PostMapping("/auth/phone/login")
    @Transactional(rollbackFor = Exception.class)
    public Result<LoginResponse> phoneLogin(@Valid @RequestBody PhoneLoginRequest request) {
        String cachedCode = redisTemplate.opsForValue().get(SMS_CODE_KEY_PREFIX + request.getPhone());
        if (cachedCode == null) {
            return Result.error(1002, "验证码已过期");
        }
        if (!cachedCode.equals(request.getCode())) {
            return Result.error(1003, "验证码错误");
        }
        redisTemplate.delete(SMS_CODE_KEY_PREFIX + request.getPhone());

        User user = resolvePhoneUser(request.getPhone());
        if (isDisabled(user)) {
            return Result.error(1008, user.getDisableReason());
        }

        bindIdentity(user.getId(), IDENTITY_PHONE, request.getPhone());
        touchUserPhone(user, request.getPhone());
        userMapper.updateById(user);
        return successLogin(user);
    }

    @PostMapping("/auth/password/login")
    @Transactional(rollbackFor = Exception.class)
    public Result<LoginResponse> passwordLogin(@Valid @RequestBody PasswordLoginRequest request) {
        User user = findUserByPhone(request.getPhone());
        if (user == null) {
            return Result.error(1004, "手机号或密码错误");
        }
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            return Result.error(1008, "账号未设置密码，请先使用验证码登录后在设置中设置密码");
        }
        if (PasswordEncoder.matches("123456", user.getPassword())) {
            return Result.error(1008, "默认密码已停用，请使用验证码登录后重新设置密码");
        }
        if (!PasswordEncoder.matches(request.getPassword(), user.getPassword())) {
            return Result.error(1004, "手机号或密码错误");
        }
        if (isDisabled(user)) {
            return Result.error(1008, user.getDisableReason());
        }
        bindIdentity(user.getId(), IDENTITY_PHONE, request.getPhone());
        return successLogin(user);
    }

    @PostMapping("/auth/wechat/login")
    @Transactional(rollbackFor = Exception.class)
    public Result<LoginResponse> wechatLogin(@Valid @RequestBody WechatLoginRequest request) {
        Map<String, Object> wechatResp = requestWechatSession(request.getCode());
        String openid = stringValue(wechatResp.get("openid"));
        String unionid = stringValue(wechatResp.get("unionid"));
        String sessionKey = stringValue(wechatResp.get("session_key"));
        if (openid == null || openid.isBlank()) {
            String errcode = stringValue(wechatResp.get("errcode"));
            String errmsg = stringValue(wechatResp.getOrDefault("errmsg", "wechat login failed"));
            log.warn("[AUTH] wechat login failed: errcode={}, errmsg={}", errcode, errmsg);
            return Result.error(401, errmsg);
        }

        String phoneNumber = null;
        if (request.getPhoneCode() != null && !request.getPhoneCode().isBlank()) {
            try {
                phoneNumber = requestWechatPhoneNumber(request.getPhoneCode());
            } catch (Exception e) {
                return Result.error(1006, e.getMessage());
            }
        }

        User user = resolveWechatUser(openid, unionid, phoneNumber);
        if (isDisabled(user)) {
            return Result.error(1008, user.getDisableReason());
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

        if (sessionKey != null && !sessionKey.isBlank()) {
            redisTemplate.opsForValue().set(WECHAT_SESSION_KEY_PREFIX + user.getId(), sessionKey, WECHAT_SESSION_EXPIRE_DAYS, TimeUnit.DAYS);
        }

        return successLogin(user, openid);
    }

    @PostMapping("/auth/wechat/bindPhone")
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> bindPhone(@Valid @RequestBody WechatPhoneRequest request,
                                    @RequestHeader("Authorization") String authHeader) {
        Long userId = jwtUtil.getUserIdFromToken(authHeader.substring(7));
        String sessionKey = redisTemplate.opsForValue().get(WECHAT_SESSION_KEY_PREFIX + userId);
        if (sessionKey == null) {
            return Result.error(1005, "session expired, please login again");
        }

        try {
            String phoneNumber = requestWechatPhoneNumber(request.getCode());
            User user = userMapper.selectById(userId);
            if (user == null) {
                return Result.error(2001, "user not found");
            }
            User other = findUserByPhone(phoneNumber);
            if (other != null && !other.getId().equals(userId)) {
                // 手机号已绑定其他账号，执行账号合并：将微信身份迁移到旧账号
                log.info("[AUTH] bindPhone合并账号: 将微信身份从用户{}迁移到用户{}", userId, other.getId());
                if (user.getOpenid() != null && !user.getOpenid().isBlank()) {
                    rebindIdentity(userId, other.getId(), IDENTITY_WECHAT_OPENID, user.getOpenid());
                    other.setOpenid(user.getOpenid());
                }
                if (user.getUnionid() != null && !user.getUnionid().isBlank()) {
                    rebindIdentity(userId, other.getId(), IDENTITY_WECHAT_UNIONID, user.getUnionid());
                    other.setUnionid(user.getUnionid());
                }
                // 逻辑删除当前微信账号
                user.setIsDeleted(1);
                user.setUpdatedAt(LocalDateTime.now());
                userMapper.updateById(user);

                // 更新旧账号信息
                other.setUpdatedAt(LocalDateTime.now());
                userMapper.updateById(other);

                // 生成新 token 返回给前端（用户ID已变更）
                String token = jwtUtil.generateToken(other.getId(), other.getOpenid());
                String userSig = tencentImService.genUserSig("user_" + other.getId());
                UserInfoVO userInfoVO = buildUserInfo(other);
                Map<String, Object> result = new HashMap<>();
                result.put("token", token);
                result.put("userInfo", userInfoVO);
                result.put("userSig", userSig);
                result.put("sdkAppId", tencentImService.getSdkAppIdStr());
                return Result.success(result, "账号已合并");
            }

            bindIdentity(userId, IDENTITY_PHONE, phoneNumber);
            touchUserPhone(user, phoneNumber);
            user.setUpdatedAt(LocalDateTime.now());
            userMapper.updateById(user);

            UserInfoVO userInfoVO = buildUserInfo(user);
            Map<String, Object> result = new HashMap<>();
            result.put("userInfo", userInfoVO);
            return Result.success(result, "phone bound");
        } catch (Exception e) {
            return Result.error(500, e.getMessage());
        }
    }

    @GetMapping("/im/usersig")
    public Result<Map<String, Object>> getUserSig(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Result.error(401, "not logged in");
        }
        try {
            Long userId = jwtUtil.getUserIdFromToken(authHeader.substring(7));
            String imUserId = "user_" + userId;
            Map<String, Object> result = Map.of(
                    "sdkAppId", tencentImService.getSdkAppIdStr(),
                    "userId", imUserId,
                    "userSig", tencentImService.genUserSig(imUserId)
            );
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(500, "failed to generate signature");
        }
    }

    private Result<LoginResponse> successLogin(User user) {
        return successLogin(user, user.getOpenid());
    }

    private Result<LoginResponse> successLogin(User user, String openid) {
        String token = jwtUtil.generateToken(user.getId(), openid);
        String userSig = tencentImService.genUserSig("user_" + user.getId());
        UserInfoVO userInfoVO = buildUserInfo(user);
        LoginResponse response = LoginResponse.builder()
                .token(token)
                .isNewUser(false)
                .userInfo(userInfoVO)
                .userSig(userSig)
                .sdkAppId(tencentImService.getSdkAppIdStr())
                .build();
        return Result.success(response, "login success");
    }

    private UserInfoVO buildUserInfo(User user) {
        return UserInfoVO.builder()
                .id(user.getId())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .phone(user.getPhone())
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

        // 找到多个不同用户（如 openid 指向新账号，手机号指向旧账号），需要合并
        // 优先保留手机号对应的旧账号（更完整），将微信身份迁移过去
        User target = byPhone != null ? byPhone : firstFound;
        User toRemove = null;
        if (byOpenid != null && !byOpenid.getId().equals(target.getId())) {
            toRemove = byOpenid;
        } else if (byUnionid != null && !byUnionid.getId().equals(target.getId())) {
            toRemove = byUnionid;
        }

        if (toRemove != null) {
            log.info("[AUTH] 合并账号: 将微信身份从用户{}迁移到用户{}", toRemove.getId(), target.getId());
            // 将待删除账号的微信身份迁移到目标账号
            if (toRemove.getOpenid() != null && !toRemove.getOpenid().isBlank()) {
                rebindIdentity(toRemove.getId(), target.getId(), IDENTITY_WECHAT_OPENID, toRemove.getOpenid());
            }
            if (toRemove.getUnionid() != null && !toRemove.getUnionid().isBlank()) {
                rebindIdentity(toRemove.getId(), target.getId(), IDENTITY_WECHAT_UNIONID, toRemove.getUnionid());
            }
            // 更新目标账号的 openid/unionid
            if (toRemove.getOpenid() != null && !toRemove.getOpenid().isBlank()) {
                target.setOpenid(toRemove.getOpenid());
            }
            if (toRemove.getUnionid() != null && !toRemove.getUnionid().isBlank()) {
                target.setUnionid(toRemove.getUnionid());
            }
            // 逻辑删除被合并的账号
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
        if (IDENTITY_PHONE.equals(identityType)) {
            return findUserByPhone(identifier);
        }
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (IDENTITY_WECHAT_OPENID.equals(identityType)) {
            wrapper.eq(User::getOpenid, identifier);
        } else if (IDENTITY_WECHAT_UNIONID.equals(identityType)) {
            wrapper.eq(User::getUnionid, identifier);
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
        UserLoginIdentity identity = identityMapper.selectActiveIdentity(identityType, IDENTITY_APPID, identifier);
        if (identity != null) {
            if (!identity.getUserId().equals(userId)) {
                throw new MybatisPlusException("identity already bound");
            }
            identityMapper.markLogin(identity.getId());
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
                throw new MybatisPlusException("identity already bound");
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

    private String requestWechatPhoneNumber(String phoneCode) {
        String accessToken = getWechatAccessToken();
        String phoneUrl = "https://api.weixin.qq.com/wxa/business/getuserphonenumber?access_token=" + accessToken;
        Map<String, String> phoneBody = new HashMap<>();
        phoneBody.put("code", phoneCode);
        @SuppressWarnings("unchecked")
        Map<String, Object> phoneResp = restTemplate.postForObject(phoneUrl, phoneBody, Map.class);
        if (phoneResp == null || !Integer.valueOf(0).equals(phoneResp.get("errcode"))) {
            String errMsg = phoneResp != null ? String.valueOf(phoneResp.getOrDefault("errmsg", "get phone number failed")) : "get phone number failed";
            throw new RuntimeException(errMsg);
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> phoneInfo = (Map<String, Object>) phoneResp.get("phone_info");
        String phoneNumber = phoneInfo == null ? null : (String) phoneInfo.get("purePhoneNumber");
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new RuntimeException("phone number missing");
        }
        return phoneNumber;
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
            throw new RuntimeException("failed to get access token");
        }
        return (String) resp.get("access_token");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> requestWechatSession(String code) {
        String appid = wechatProperties.getAppid();
        String secret = wechatProperties.getSecret();
        String url = String.format(
                "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
                appid,
                secret,
                code
        );
        log.info("[AUTH] wechat jscode2session request: appid={}, code={}", appid, code);
        Map<String, Object> resp = restTemplate.getForObject(url, Map.class);
        log.info("[AUTH] wechat jscode2session response: {}", resp);
        return resp;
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
