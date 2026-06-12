package com.mobile.assistant.merchant.phone.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.ResultCode;
import com.mobile.assistant.merchant.phone.dto.PhoneQueryRequest;
import com.mobile.assistant.merchant.phone.dto.PublishItemRequest;
import com.mobile.assistant.merchant.phone.entity.MerchantPhoneItem;
import com.mobile.assistant.merchant.phone.entity.PhoneSpu;
import com.mobile.assistant.merchant.phone.mapper.MerchantPhoneItemMapper;
import com.mobile.assistant.merchant.phone.mapper.PhoneSpuMapper;
import com.mobile.assistant.merchant.phone.service.MerchantPhoneItemService;
import com.mobile.assistant.merchant.phone.vo.PhoneItemDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 商家货源服务实现类（通用架构）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantPhoneItemServiceImpl implements MerchantPhoneItemService {

    private static final String ORIGINAL_PRICE_ATTR_KEY = "original_price";
    private static final String ORIGINAL_PRICE_CAMEL_ATTR_KEY = "originalPrice";

    private final MerchantPhoneItemMapper offerMapper;
    private final PhoneSpuMapper phoneSpuMapper;
    private final ObjectMapper objectMapper;

    @Override
    public PageResponse<PhoneItemDetailVO> getItemList(Long sellerId, PhoneQueryRequest request) {
        int offset = (request.getPage() - 1) * request.getLimit();
        String keyword = request.getKeyword();

        boolean hasKeyword = keyword != null && !keyword.trim().isEmpty();
        long total;
        List<PhoneItemDetailVO> list;

        if (hasKeyword) {
            total = offerMapper.countBySearch(sellerId, keyword.trim(), request.getStatus());
            list = offerMapper.searchBySeller(sellerId, keyword.trim(),
                    request.getStatus(), offset, request.getLimit());
        } else {
            total = offerMapper.countBySeller(sellerId, request.getStatus());
            list = offerMapper.selectListBySeller(sellerId, request.getStatus(),
                    offset, request.getLimit());
        }

        for (PhoneItemDetailVO vo : list) {
            vo.setStatusText(PhoneItemDetailVO.getStatusText(vo.getStatus()));
            vo.setConditionText(PhoneItemDetailVO.getConditionText(vo.getConditionLevel()));
        }

        return PageResponse.of(total, list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long publishItem(Long sellerId, PublishItemRequest request) {
        Long spuId = resolveSpuId(request);
        request.setSpuId(spuId);

        MerchantPhoneItem offer = buildOffer(sellerId, request);
        offerMapper.insert(offer);
        log.info("货源发布成功: sellerId={}, offerId={}", sellerId, offer.getId());
        return offer.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> publishItems(Long sellerId, List<PublishItemRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "至少需要一个规格报价");
        }

        return requests.stream()
                .map(request -> publishItem(sellerId, request))
                .toList();
    }

    private MerchantPhoneItem buildOffer(Long sellerId, PublishItemRequest request) {
        MerchantPhoneItem offer = new MerchantPhoneItem();
        offer.setSpuId(request.getSpuId());
        offer.setSellerId(sellerId);
        offer.setSkuSpecs(toJson(request.getSkuSpecs()));
        offer.setPrice(request.getPrice());
        offer.setOriginalPrice(request.getOriginalPrice());
        offer.setStock(request.getStock() != null ? request.getStock() : 1);
        offer.setConditionLevel(request.getConditionLevel());
        offer.setConditionDesc(request.getConditionDesc());
        offer.setDynamicAttributes(toJsonFromMap(sanitizeDynamicAttributes(request.getDynamicAttributes())));
        offer.setDescription(request.getDescription());
        offer.setImages(toJson(request.getImages()));
        offer.setContactPhone(request.getContactPhone() != null ? request.getContactPhone() : "");
        offer.setContactWechat(request.getContactWechat());
        offer.setTags("[]");
        offer.setViews(0);
        offer.setCollections(0);
        offer.setStatus(4);
        offer.setSubmitCount(1);
        offer.setIsDeleted(0);
        return offer;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateItem(Long sellerId, Long itemId, PublishItemRequest request) {
        MerchantPhoneItem offer = getItemByIdAndSeller(itemId, sellerId);

        if (offer.getStatus() == 1 || offer.getStatus() == 3) {
            throw new BusinessException(ResultCode.PHONE_NOT_EDITABLE);
        }

        Long spuId = resolveSpuId(request);
        request.setSpuId(spuId);

        offer.setSpuId(spuId);
        offer.setSkuSpecs(toJson(request.getSkuSpecs()));
        offer.setPrice(request.getPrice());
        offer.setOriginalPrice(request.getOriginalPrice());
        offer.setStock(request.getStock() != null ? request.getStock() : offer.getStock());
        offer.setConditionLevel(request.getConditionLevel());
        offer.setConditionDesc(request.getConditionDesc());
        offer.setDynamicAttributes(toJsonFromMap(sanitizeDynamicAttributes(request.getDynamicAttributes())));
        offer.setDescription(request.getDescription());
        offer.setImages(toJson(request.getImages()));
        offer.setContactPhone(request.getContactPhone() != null ? request.getContactPhone() : "");
        offer.setContactWechat(request.getContactWechat());

        if (offer.getStatus() == 5) {
            offer.setStatus(4);
            offer.setSubmitCount(offer.getSubmitCount() + 1);
            offer.setRejectReason(null);
        }

        offerMapper.updateById(offer);
        log.info("货源更新成功: offerId={}", itemId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteItem(Long sellerId, Long itemId) {
        MerchantPhoneItem offer = getItemByIdAndSeller(itemId, sellerId);
        if (offer.getStatus() != 2) {
            throw new BusinessException(ResultCode.PHONE_NOT_DELETABLE);
        }
        offerMapper.deleteById(itemId);
        log.info("货源删除成功: offerId={}", itemId);
    }

    @Override
    public PhoneItemDetailVO getDetail(Long id) {
        PhoneItemDetailVO detail = offerMapper.selectDetailById(id);
        if (detail == null) {
            throw new BusinessException(ResultCode.PHONE_NOT_FOUND);
        }
        detail.setStatusText(PhoneItemDetailVO.getStatusText(detail.getStatus()));
        detail.setConditionText(PhoneItemDetailVO.getConditionText(detail.getConditionLevel()));
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offlineItem(Long sellerId, Long itemId) {
        MerchantPhoneItem offer = getItemByIdAndSeller(itemId, sellerId);
        if (offer.getStatus() != 1) {
            throw new BusinessException(ResultCode.PHONE_NOT_OFFLINABLE);
        }
        offer.setStatus(2);
        offerMapper.updateById(offer);
        log.info("货源下架成功: offerId={}", itemId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resubmitItem(Long sellerId, Long itemId) {
        MerchantPhoneItem offer = getItemByIdAndSeller(itemId, sellerId);
        if (offer.getStatus() != 5) {
            throw new BusinessException(ResultCode.PHONE_NOT_RESUBMITTABLE);
        }
        offer.setStatus(4);
        offer.setSubmitCount(offer.getSubmitCount() + 1);
        offer.setRejectReason(null);
        offerMapper.updateById(offer);
        log.info("货源重新提交审核: offerId={}", itemId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void republishItem(Long sellerId, Long itemId) {
        MerchantPhoneItem offer = getItemByIdAndSeller(itemId, sellerId);
        if (offer.getStatus() != 2) {
            throw new BusinessException(ResultCode.PHONE_NOT_REPUBLISHABLE);
        }
        offer.setStatus(4);
        offer.setSubmitCount(offer.getSubmitCount() + 1);
        offerMapper.updateById(offer);
        log.info("货源重新上架: offerId={}", itemId);
    }

    // ==================== 私有方法 ====================

    private Long resolveSpuId(PublishItemRequest request) {
        if (request.getSpuId() != null) {
            PhoneSpu selectedSpu = phoneSpuMapper.selectById(request.getSpuId());
            if (selectedSpu == null || !Objects.equals(selectedSpu.getStatus(), 1)
                    || !Objects.equals(selectedSpu.getVerificationStatus(), 1)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "机型未审核通过，暂不能发布货源");
            }
            return selectedSpu.getId();
        }

        Long categoryId = request.getCategoryId() != null ? request.getCategoryId() : 1L;
        String brand = normalize(request.getBrand());
        String model = normalize(request.getModel());
        if (brand == null || brand.isBlank() || model == null || model.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "机型信息缺失，请重新选择");
        }

        LambdaQueryWrapper<PhoneSpu> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PhoneSpu::getCategoryId, categoryId)
                .eq(PhoneSpu::getBrand, brand)
                .eq(PhoneSpu::getModel, model)
                .eq(PhoneSpu::getStatus, 1)
                .eq(PhoneSpu::getVerificationStatus, 1);
        PhoneSpu spu = phoneSpuMapper.selectOne(wrapper);
        if (spu != null) {
            return spu.getId();
        }

        throw new BusinessException(ResultCode.BAD_REQUEST, "该机型未入库或未审核通过，请先提交新机型审核");
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        return value.trim().replaceAll("\\s+", " ");
    }

    private Map<String, Object> sanitizeDynamicAttributes(Map<String, Object> dynamicAttributes) {
        if (dynamicAttributes == null || dynamicAttributes.isEmpty()) {
            return null;
        }

        Map<String, Object> sanitized = new HashMap<>(dynamicAttributes);
        sanitized.remove(ORIGINAL_PRICE_ATTR_KEY);
        sanitized.remove(ORIGINAL_PRICE_CAMEL_ATTR_KEY);
        return sanitized.isEmpty() ? null : sanitized;
    }

    private MerchantPhoneItem getItemByIdAndSeller(Long itemId, Long sellerId) {
        LambdaQueryWrapper<MerchantPhoneItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MerchantPhoneItem::getId, itemId)
                .eq(MerchantPhoneItem::getSellerId, sellerId);
        MerchantPhoneItem offer = offerMapper.selectOne(wrapper);
        if (offer == null) {
            throw new BusinessException(ResultCode.PHONE_NOT_FOUND);
        }
        return offer;
    }

    private String toJson(List<String> list) {
        if (list == null || list.isEmpty()) return "[]";
        try {
            return objectMapper.writeValueAsString(list);
        } catch (JsonProcessingException e) {
            log.warn("序列化列表失败", e);
            return "[]";
        }
    }

    private String toJson(Map<String, String> map) {
        if (map == null || map.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            log.warn("序列化Map失败", e);
            return null;
        }
    }

    private String toJsonFromMap(Map<String, Object> map) {
        if (map == null || map.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            log.warn("序列化动态属性失败", e);
            return null;
        }
    }
}
