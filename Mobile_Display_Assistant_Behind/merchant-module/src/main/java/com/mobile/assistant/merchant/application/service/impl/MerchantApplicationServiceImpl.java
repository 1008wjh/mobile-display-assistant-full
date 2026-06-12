package com.mobile.assistant.merchant.application.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.result.ResultCode;
import com.mobile.assistant.merchant.application.dto.MerchantApplyRequest;
import com.mobile.assistant.merchant.application.entity.MerchantApplication;
import com.mobile.assistant.merchant.application.mapper.MerchantApplicationMapper;
import com.mobile.assistant.merchant.application.service.MerchantApplicationService;
import com.mobile.assistant.merchant.application.vo.ApplicationStatusVO;
import com.mobile.assistant.merchant.entity.User;
import com.mobile.assistant.merchant.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 商家入驻服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantApplicationServiceImpl implements MerchantApplicationService {

    private final MerchantApplicationMapper applicationMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyMerchant(Long userId, MerchantApplyRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        if ("merchant".equals(user.getRole())) {
            throw new BusinessException(ResultCode.MERCHANT_APPLICATION_EXISTS, "您已经是商家，无需重复申请");
        }

        LambdaQueryWrapper<MerchantApplication> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MerchantApplication::getUserId, userId)
                .eq(MerchantApplication::getStatus, 1);
        if (applicationMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCode.MERCHANT_APPLICATION_EXISTS);
        }

        MerchantApplication application = new MerchantApplication();
        application.setUserId(userId);
        application.setShopName(request.getShopName());
        application.setContactPhone(request.getContactPhone());
        application.setLicenseImage(request.getLicenseImage());
        application.setDescription(request.getDescription());
        application.setStatus(1);
        application.setCreatedAt(LocalDateTime.now());
        applicationMapper.insert(application);

        log.info("商家入驻申请已提交: userId={}, shopName={}", userId, request.getShopName());
    }

    @Override
    public ApplicationStatusVO getApplyStatus(Long userId) {
        LambdaQueryWrapper<MerchantApplication> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MerchantApplication::getUserId, userId)
                .orderByDesc(MerchantApplication::getCreatedAt)
                .last("LIMIT 1");
        MerchantApplication application = applicationMapper.selectOne(wrapper);

        if (application == null) {
            return null;
        }

        return ApplicationStatusVO.builder()
                .id(application.getId())
                .shopName(application.getShopName())
                .contactPhone(application.getContactPhone())
                .description(application.getDescription())
                .status(application.getStatus())
                .statusText(ApplicationStatusVO.getStatusText(application.getStatus()))
                .rejectReason(application.getRejectReason())
                .createdAt(application.getCreatedAt())
                .build();
    }
}
