package com.mobile.assistant.merchant.shop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.result.ResultCode;
import com.mobile.assistant.merchant.application.entity.MerchantApplication;
import com.mobile.assistant.merchant.application.mapper.MerchantApplicationMapper;
import com.mobile.assistant.merchant.shop.dto.UpdateShopRequest;
import com.mobile.assistant.merchant.shop.entity.Shop;
import com.mobile.assistant.merchant.shop.mapper.ShopMapper;
import com.mobile.assistant.merchant.shop.service.ShopService;
import com.mobile.assistant.merchant.shop.vo.ShopInfoVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 店铺服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShopServiceImpl implements ShopService {

    private final ShopMapper shopMapper;
    private final MerchantApplicationMapper applicationMapper;

    @Override
    public ShopInfoVO getShopInfo(Long merchantId) {
        Shop shop = getShopByMerchantId(merchantId);

        // 查询是否有待审核的信息修改
        MerchantApplication pendingApplication = getPendingApplication(merchantId);
        MerchantApplication latestApplication = getLatestApplication(merchantId);

        return ShopInfoVO.builder()
                .logo(shop.getLogo() != null ? shop.getLogo() : "")
                .shopName(shop.getShopName() != null ? shop.getShopName() : "")
                .contactName(shop.getContactName() != null ? shop.getContactName() : "")
                .phone(shop.getPhone() != null ? shop.getPhone() : "")
                .licenseImage(shop.getLicenseImage() != null ? shop.getLicenseImage() : "")
                .description(shop.getDescription() != null ? shop.getDescription() : "")
                .openTime(shop.getOpenTime() != null ? shop.getOpenTime() : "")
                .closeTime(shop.getCloseTime() != null ? shop.getCloseTime() : "")
                .address(shop.getAddress() != null ? shop.getAddress() : "")
                .hasPendingUpdate(pendingApplication != null)
                .latestAuditStatus(latestApplication != null ? latestApplication.getStatus() : null)
                .latestRejectReason(latestApplication != null ? latestApplication.getRejectReason() : null)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitShopInfoUpdate(Long merchantId, UpdateShopRequest request) {
        // 检查是否有待审核的修改
        MerchantApplication pendingApplication = getPendingApplication(merchantId);
        if (pendingApplication != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "您有一条店铺信息修改正在审核中，请等待审核完成后再提交");
        }

        Shop shop = getShopByMerchantId(merchantId);

        // 创建新的申请记录
        MerchantApplication application = new MerchantApplication();
        application.setUserId(merchantId);
        application.setType("info_update");
        application.setShopName(request.getShopName() != null ? request.getShopName() : shop.getShopName());
        application.setContactName(request.getContactName() != null ? request.getContactName() : shop.getContactName());
        application.setContactPhone(request.getPhone() != null ? request.getPhone() : shop.getPhone());
        application.setLogo(request.getLogo() != null ? request.getLogo() : shop.getLogo());
        application.setLicenseImage(request.getLicenseImage() != null ? request.getLicenseImage() : shop.getLicenseImage());
        application.setDescription(request.getDescription() != null ? request.getDescription() : shop.getDescription());
        application.setOpenTime(request.getOpenTime() != null ? request.getOpenTime() : shop.getOpenTime());
        application.setCloseTime(request.getCloseTime() != null ? request.getCloseTime() : shop.getCloseTime());
        application.setAddress(request.getAddress() != null ? request.getAddress() : shop.getAddress());
        application.setStatus(1); // 待审核

        applicationMapper.insert(application);

        log.info("店铺信息修改已提交审核: merchantId={}, applicationId={}", merchantId, application.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String uploadLogo(Long merchantId, String fileUrl) {
        Shop shop = getShopByMerchantId(merchantId);

        // 直接更新店铺Logo（Logo不需要审核）
        shop.setLogo(fileUrl);
        shop.setUpdatedAt(LocalDateTime.now());
        shopMapper.updateById(shop);

        log.info("店铺Logo上传成功: merchantId={}, logo={}", merchantId, fileUrl);
        return fileUrl;
    }

    /**
     * 根据商家ID获取店铺
     */
    private Shop getShopByMerchantId(Long merchantId) {
        LambdaQueryWrapper<Shop> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Shop::getUserId, merchantId);
        Shop shop = shopMapper.selectOne(wrapper);

        if (shop == null) {
            MerchantApplication application = getLatestApprovedApplication(merchantId);

            // 如果店铺不存在，使用已通过的入驻申请初始化店铺资料，避免首次进入资料页为空。
            shop = new Shop();
            shop.setUserId(merchantId);
            shop.setShopName(firstNonBlank(application != null ? application.getShopName() : null, "太和手机专营店"));
            if (application != null) {
                shop.setContactName(application.getContactName());
                shop.setPhone(application.getContactPhone());
                shop.setLogo(application.getLogo());
                shop.setLicenseImage(application.getLicenseImage());
                shop.setDescription(application.getDescription());
                shop.setOpenTime(application.getOpenTime());
                shop.setCloseTime(application.getCloseTime());
                shop.setAddress(application.getAddress());
            }
            shop.setCreatedAt(LocalDateTime.now());
            shop.setUpdatedAt(LocalDateTime.now());
            shopMapper.insert(shop);
        }

        return shop;
    }

    /**
     * 获取最新的已通过入驻申请
     */
    private MerchantApplication getLatestApprovedApplication(Long merchantId) {
        return applicationMapper.selectOne(
                new LambdaQueryWrapper<MerchantApplication>()
                        .eq(MerchantApplication::getUserId, merchantId)
                        .eq(MerchantApplication::getType, "initial")
                        .eq(MerchantApplication::getStatus, 2)
                        .orderByDesc(MerchantApplication::getCreatedAt)
                        .last("LIMIT 1"));
    }

    /**
     * 获取待审核的信息修改申请
     */
    private MerchantApplication getPendingApplication(Long merchantId) {
        return applicationMapper.selectOne(
                new LambdaQueryWrapper<MerchantApplication>()
                        .eq(MerchantApplication::getUserId, merchantId)
                        .eq(MerchantApplication::getType, "info_update")
                        .eq(MerchantApplication::getStatus, 1)
                        .orderByDesc(MerchantApplication::getCreatedAt)
                        .last("LIMIT 1"));
    }

    /**
     * 获取最近一次申请（任意状态）
     */
    private MerchantApplication getLatestApplication(Long merchantId) {
        return applicationMapper.selectOne(
                new LambdaQueryWrapper<MerchantApplication>()
                        .eq(MerchantApplication::getUserId, merchantId)
                        .eq(MerchantApplication::getType, "info_update")
                        .orderByDesc(MerchantApplication::getCreatedAt)
                        .last("LIMIT 1"));
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second != null ? second : "";
    }
}
