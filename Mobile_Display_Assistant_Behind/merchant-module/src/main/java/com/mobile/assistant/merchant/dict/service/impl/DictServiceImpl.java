package com.mobile.assistant.merchant.dict.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.ResultCode;
import com.mobile.assistant.common.util.UserContext;
import com.mobile.assistant.merchant.dict.dto.CreateSpuRequest;
import com.mobile.assistant.merchant.dict.dto.ResubmitSpuRequest;
import com.mobile.assistant.merchant.dict.service.DictService;
import com.mobile.assistant.merchant.dict.vo.BrandTreeItemVO;
import com.mobile.assistant.merchant.dict.vo.CategoryAttributeVO;
import com.mobile.assistant.merchant.dict.vo.CategorySimpleVO;
import com.mobile.assistant.merchant.dict.vo.MerchantSpuAuditItemVO;
import com.mobile.assistant.merchant.dict.vo.PhoneModelVO;
import com.mobile.assistant.merchant.dict.vo.SpuSearchResultVO;
import com.mobile.assistant.merchant.phone.entity.Category;
import com.mobile.assistant.merchant.phone.entity.CategoryAttribute;
import com.mobile.assistant.merchant.phone.entity.PhoneSpu;
import com.mobile.assistant.merchant.phone.mapper.CategoryAttributeMapper;
import com.mobile.assistant.merchant.phone.mapper.CategoryMapper;
import com.mobile.assistant.merchant.phone.mapper.PhoneSpuMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据字典服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DictServiceImpl implements DictService {

    private final PhoneSpuMapper phoneSpuMapper;
    private final CategoryMapper categoryMapper;
    private final CategoryAttributeMapper categoryAttributeMapper;
    private final ObjectMapper objectMapper;

    @Override
    public List<BrandTreeItemVO> getBrandTree(Long categoryId) {
        // 查询启用的 SPU（可按类目过滤）
        LambdaQueryWrapper<PhoneSpu> spuWrapper = new LambdaQueryWrapper<>();
        spuWrapper.eq(PhoneSpu::getStatus, 1)
                .eq(PhoneSpu::getVerificationStatus, 1);
        if (categoryId != null) {
            spuWrapper.eq(PhoneSpu::getCategoryId, categoryId);
        }
        spuWrapper.orderByAsc(PhoneSpu::getBrand, PhoneSpu::getModel);
        List<PhoneSpu> spuList = phoneSpuMapper.selectList(spuWrapper);

        // 按品牌分组
        Map<String, List<PhoneSpu>> brandMap = spuList.stream()
                .collect(Collectors.groupingBy(PhoneSpu::getBrand));

        // 构建品牌型号树
        List<BrandTreeItemVO> brandTree = new ArrayList<>();
        for (Map.Entry<String, List<PhoneSpu>> entry : brandMap.entrySet()) {
            List<PhoneModelVO> models = entry.getValue().stream()
                    .map(spu -> PhoneModelVO.builder()
                            .spuId(spu.getId())
                            .name(spu.getModel())
                            .categoryId(spu.getCategoryId())
                            .officialPrice(spu.getOfficialPrice())
                            .officialImages(spu.getOfficialImages())
                            .verificationStatus(spu.getVerificationStatus())
                            .build())
                    .collect(Collectors.toList());

            brandTree.add(BrandTreeItemVO.builder()
                    .brand(entry.getKey())
                    .models(models)
                    .build());
        }

        brandTree.sort(Comparator.comparing(BrandTreeItemVO::getBrand));
        return brandTree;
    }

    @Override
    public List<CategorySimpleVO> getCategoryList() {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Category::getStatus, 1)
               .orderByAsc(Category::getSortOrder);
        List<Category> categories = categoryMapper.selectList(wrapper);

        return categories.stream()
                .map(c -> CategorySimpleVO.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .icon(c.getIcon())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public List<CategoryAttributeVO> getCategoryAttributes(Long categoryId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "类目不存在");
        }

        LambdaQueryWrapper<CategoryAttribute> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CategoryAttribute::getCategoryId, categoryId)
               .orderByAsc(CategoryAttribute::getSortOrder);
        List<CategoryAttribute> attributes = categoryAttributeMapper.selectList(wrapper);

        return attributes.stream()
                .filter(attr -> !"original_price".equals(attr.getAttrKey()))
                .map(attr -> {
                    List<String> optionsList = null;
                    if (attr.getOptions() != null && !attr.getOptions().isEmpty()) {
                        try {
                            optionsList = objectMapper.readValue(
                                    attr.getOptions(), new TypeReference<List<String>>() {});
                        } catch (Exception e) {
                            log.warn("解析类目属性options失败: attrKey={}", attr.getAttrKey(), e);
                        }
                    }

                    return CategoryAttributeVO.builder()
                            .attrKey(attr.getAttrKey())
                            .attrName(attr.getAttrName())
                            .inputType(attr.getInputType())
                            .options(optionsList)
                            .isSkuAttr(attr.getIsSkuAttr())
                            .isRequired(attr.getIsRequired() == 1)
                            .sortOrder(attr.getSortOrder())
                            .unit(attr.getUnit())
                            .placeholder(attr.getPlaceholder())
                            .build();
                })
                .collect(Collectors.toList());
    }

    @Override
    public List<SpuSearchResultVO> searchSpu(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return phoneSpuMapper.searchByKeyword(keyword.trim());
    }

    @Override
    public SpuSearchResultVO createSpu(CreateSpuRequest request) {
        Category category = categoryMapper.selectById(request.getCategoryId());
        if (category == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "类目不存在");
        }

        String brand = normalize(request.getBrand());
        String model = normalize(request.getModel());
        LambdaQueryWrapper<PhoneSpu> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PhoneSpu::getCategoryId, request.getCategoryId())
                .eq(PhoneSpu::getBrand, brand)
                .eq(PhoneSpu::getModel, model);
        PhoneSpu existing = phoneSpuMapper.selectOne(wrapper);
        if (existing != null) {
            return toSpuResult(existing, category.getName());
        }

        PhoneSpu spu = new PhoneSpu();
        spu.setCategoryId(request.getCategoryId());
        spu.setBrand(brand);
        spu.setModel(model);
        spu.setOfficialPrice(request.getOfficialPrice());
        spu.setOfficialImages(toJsonFromObject(request.getOfficialImages()));
        spu.setDynamicAttributes(toJsonFromObject(request.getDynamicAttributes()));
        spu.setStatus(1);
        spu.setSource("merchant");
        spu.setVerificationStatus(0);
        Long submitterId = UserContext.getUserId();
        if (submitterId == null) {
            // 走 /v1/merchant/spu 必须带 Token，由 AuthInterceptor 兜底；
            // 这里再防御一下，避免 createdBy 为 null 导致后面"我的新机型审核"查不到
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }
        spu.setCreatedBy(submitterId);
        phoneSpuMapper.insert(spu);
        return toSpuResult(spu, category.getName());
    }

    @Override
    public PageResponse<MerchantSpuAuditItemVO> listMySpuSubmissions(Integer status, String keyword, int page, int limit) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }
        String normalizedKeyword = normalize(keyword);
        int offset = (page - 1) * limit;
        int total = phoneSpuMapper.countMySubmissions(userId, status, normalizedKeyword);
        List<MerchantSpuAuditItemVO> list = total == 0
                ? Collections.emptyList()
                : phoneSpuMapper.listMySubmissions(userId, status, normalizedKeyword, offset, limit);
        return PageResponse.of((long) total, list);
    }

    @Override
    public MerchantSpuAuditItemVO getMySpuSubmission(Long id) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }
        MerchantSpuAuditItemVO vo = phoneSpuMapper.getMySubmission(userId, id, null, null);
        if (vo == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "记录不存在或非本人提交");
        }
        return vo;
    }

    @Override
    public void resubmitSpu(Long id, ResubmitSpuRequest request) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录");
        }
        PhoneSpu spu = phoneSpuMapper.selectById(id);
        if (spu == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "记录不存在");
        }
        // 仅允许本人提交且已驳回的记录重新提交
        if (spu.getCreatedBy() == null || !spu.getCreatedBy().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅本人提交的记录可重新提交");
        }
        if (spu.getVerificationStatus() == null || spu.getVerificationStatus() != 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅已驳回的机型可重新提交");
        }

        if (request != null) {
            if (request.getOfficialPrice() != null) {
                spu.setOfficialPrice(request.getOfficialPrice());
            }
            if (request.getOfficialImages() != null) {
                spu.setOfficialImages(toJsonFromObject(request.getOfficialImages()));
            }
            if (request.getDynamicAttributes() != null) {
                spu.setDynamicAttributes(toJsonFromObject(request.getDynamicAttributes()));
            }
        }
        spu.setVerificationStatus(0);
        spu.setStatus(1);
        phoneSpuMapper.updateById(spu);
        log.info("[SPU重新提交] spuId={}, operatorId={}", id, userId);
    }

    private SpuSearchResultVO toSpuResult(PhoneSpu spu, String categoryName) {
        SpuSearchResultVO vo = new SpuSearchResultVO();
        vo.setId(spu.getId());
        vo.setBrand(spu.getBrand());
        vo.setModel(spu.getModel());
        vo.setName(((spu.getBrand() != null ? spu.getBrand() : "") + " " +
                (spu.getModel() != null ? spu.getModel() : "")).trim());
        vo.setCategoryId(spu.getCategoryId());
        vo.setCategoryName(categoryName);
        vo.setOfficialPrice(spu.getOfficialPrice());
        vo.setOfficialImages(spu.getOfficialImages());
        vo.setSource(spu.getSource());
        vo.setVerificationStatus(spu.getVerificationStatus());
        return vo;
    }

    private String normalize(String value) {
        return value == null ? null : value.trim().replaceAll("\\s+", " ");
    }

    private String toJsonFromObject(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.warn("序列化SPU扩展信息失败", e);
            return null;
        }
    }
}
