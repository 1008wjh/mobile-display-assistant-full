package com.mobile.assistant.phone.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.phone.entity.MerchantPhoneItem;
import com.mobile.assistant.phone.entity.Phone;
import com.mobile.assistant.phone.entity.PhoneSpu;
import com.mobile.assistant.phone.mapper.MerchantPhoneItemMapper;
import com.mobile.assistant.phone.mapper.PhoneMapper;
import com.mobile.assistant.phone.mapper.PhoneSpuMapper;
import com.mobile.assistant.phone.service.PhoneService;
import com.mobile.assistant.phone.vo.MerchantPhoneDetailVO;
import com.mobile.assistant.phone.vo.PhoneDetailVO;
import com.mobile.assistant.phone.vo.PhoneSimpleVO;
import com.mobile.assistant.user.mapper.UserFavoriteMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PhoneServiceImpl implements PhoneService {

    private final PhoneMapper phoneMapper;
    private final PhoneSpuMapper phoneSpuMapper;
    private final ObjectMapper objectMapper;
    private final MerchantPhoneItemMapper merchantPhoneItemMapper;
    private final UserFavoriteMapper userFavoriteMapper;

    private static final Map<Integer, String> CONDITION_MAP = Map.of(
            1, "全新未拆封",
            2, "几乎全新",
            3, "轻微使用",
            4, "明显使用",
            5, "功能正常有瑕疵"
    );

    @Override
    public PageResponse<PhoneSimpleVO> getPhoneList(int page, int limit, String brand, String keyword,
                                                    String sortBy, String sortOrder) {
        page = Math.max(page, 1);
        limit = Math.max(limit, 1);
        String trimmedKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        String trimmedBrand = StringUtils.hasText(brand) ? brand.trim() : null;
        String normalizedSortBy = normalizeSortBy(sortBy);
        String normalizedSortOrder = normalizeSortOrder(sortOrder);
        String orderByClause = buildSpuOrderByClause(normalizedSortBy, normalizedSortOrder);
        int offset = (page - 1) * limit;

        List<MerchantPhoneItemMapper.SpuAggregateListVO> items =
                merchantPhoneItemMapper.selectSpuAggregateList(trimmedBrand, trimmedKeyword,
                        orderByClause, offset, limit);

        long total = merchantPhoneItemMapper.countSpuAggregateList(trimmedBrand, trimmedKeyword);

        List<PhoneSimpleVO> voList = items.stream()
                .map(this::convertToSpuListItemVO)
                .toList();

        return PageResponse.of(total, voList);
    }

    private String normalizeSortBy(String sortBy) {
        if (!StringUtils.hasText(sortBy)) {
            return "default";
        }
        return switch (sortBy.trim()) {
            case "price", "views", "collections" -> sortBy.trim();
            default -> "default";
        };
    }

    private String normalizeSortOrder(String sortOrder) {
        if (!StringUtils.hasText(sortOrder)) {
            return "desc";
        }
        return "asc".equalsIgnoreCase(sortOrder.trim()) ? "asc" : "desc";
    }

    private String buildOrderByClause(String sortBy, String sortOrder) {
        if ("price".equals(sortBy)) {
            return "mpi.price " + ("asc".equals(sortOrder) ? "ASC" : "DESC") + ", mpi.created_at DESC";
        }
        if ("views".equals(sortBy)) {
            return "mpi.views DESC, mpi.created_at DESC";
        }
        if ("collections".equals(sortBy)) {
            return "mpi.collections DESC, mpi.created_at DESC";
        }
        return "mpi.created_at DESC";
    }

    private String buildSpuOrderByClause(String sortBy, String sortOrder) {
        if ("price".equals(sortBy)) {
            return "price " + ("asc".equals(sortOrder) ? "ASC" : "DESC") + ", spuId DESC";
        }
        if ("views".equals(sortBy)) {
            return "views DESC, spuId DESC";
        }
        if ("collections".equals(sortBy)) {
            return "collections DESC, spuId DESC";
        }
        return "spuId DESC";
    }

    @Override
    public PhoneDetailVO getPhoneDetail(Long id) {
        MerchantPhoneItemMapper.PhoneItemDetailWithUserVO detail =
                merchantPhoneItemMapper.selectItemDetailWithUser(id);
        if (detail == null) {
            return null;
        }

        String name = detail.getBrand() + " " + detail.getModel();

        Map<String, String> specs = parseSkuSpecs(detail.getSkuSpecs());

        List<String> tags = buildTagsFromSpecs(detail.getSkuSpecs(), detail.getConditionLevel());

        return PhoneDetailVO.builder()
                .id(detail.getId())
                .name(name)
                .brand(detail.getBrand())
                .price(detail.getPrice())
                .images(parseJsonArray(detail.getImages()))
                .specs(specs)
                .tags(tags)
                .summary(detail.getDescription())
                .pros(Collections.emptyList())
                .cons(Collections.emptyList())
                .merchants(getMerchantInfoList(detail.getSpuId(), id))
                .build();
    }

    @Override
    public List<PhoneSimpleVO> searchPhones(String keyword, int limit) {
        if (limit > 20) {
            limit = 20;
        }

        LambdaQueryWrapper<Phone> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .likeRight(Phone::getName, keyword)
                    .or()
                    .likeRight(Phone::getBrand, keyword)
                    .or()
                    .like(Phone::getName, keyword)
                    .or()
                    .like(Phone::getBrand, keyword)
            );
            wrapper.orderByAsc(Phone::getName);
        }

        wrapper.last("LIMIT " + limit);

        List<Phone> phones = phoneMapper.selectList(wrapper);
        return phones.stream()
                .map(this::convertToSimpleVO)
                .toList();
    }

    @Override
    public PageResponse<PhoneSimpleVO> searchSpu(String keyword, int page, int pageSize) {
        return getPhoneList(page, pageSize, null, keyword, "default", "desc");
    }

    @Override
    public MerchantPhoneDetailVO getMerchantPhoneDetail(Long id, Long userId) {
        MerchantPhoneItemMapper.PhoneItemDetailWithUserVO detail =
                merchantPhoneItemMapper.selectItemDetailWithUser(id);
        if (detail == null) {
            return null;
        }

        boolean favorited = false;
        if (userId != null) {
            LambdaQueryWrapper<com.mobile.assistant.user.entity.UserFavorite> favoriteWrapper = new LambdaQueryWrapper<>();
            favoriteWrapper.eq(com.mobile.assistant.user.entity.UserFavorite::getUserId, userId)
                          .eq(com.mobile.assistant.user.entity.UserFavorite::getPhoneId, id);
            favorited = userFavoriteMapper.selectCount(favoriteWrapper) > 0;
        }

        String phoneName = detail.getBrand() + " " + detail.getModel();

        return MerchantPhoneDetailVO.builder()
                .id(detail.getId())
                .spuId(detail.getSpuId())
                .phoneName(phoneName)
                .merchantId(detail.getSellerId())
                .merchantName(detail.getMerchantName())
                .merchantAvatar(detail.getMerchantAvatar())
                .price(detail.getPrice() != null ? detail.getPrice().doubleValue() : 0.0)
                .originalPrice(detail.getOriginalPrice() != null ? detail.getOriginalPrice().doubleValue() : null)
                .condition(detail.getConditionLevel() != null && CONDITION_MAP.containsKey(detail.getConditionLevel())
                        ? CONDITION_MAP.get(detail.getConditionLevel()) : null)
                .conditionLevel(detail.getConditionLevel())
                .conditionDesc(detail.getConditionDesc())
                .images(parseJsonArray(detail.getImages()))
                .skuSpecs(detail.getSkuSpecs())
                .dynamicAttributes(detail.getDynamicAttributes())
                .stock(detail.getStock())
                .description(detail.getDescription())
                .favorited(favorited)
                .views(detail.getViews() != null ? detail.getViews() : 0)
                .collections(detail.getCollections() != null ? detail.getCollections() : 0)
                .favoriteCount(detail.getCollections() != null ? detail.getCollections() : 0)
                .categoryId(detail.getCategoryId())
                .categoryName(detail.getCategoryName())
                .build();
    }

    private PhoneSimpleVO convertToListItemVO(MerchantPhoneItemMapper.PhoneItemListVO item) {
        String image = extractFirstImage(item.getImages());
        List<String> tags = buildTagsFromSpecs(item.getSkuSpecs(), item.getConditionLevel());

        return PhoneSimpleVO.builder()
                .id(item.getId())
                .name(item.getName())
                .brand(item.getBrand())
                .price(item.getPrice())
                .image(image)
                .tags(tags)
                .views(item.getViews())
                .collections(item.getCollections())
                .stock(item.getStock())
                .merchantName(item.getMerchantName())
                .build();
    }

    private PhoneSimpleVO convertToSpuListItemVO(MerchantPhoneItemMapper.SpuAggregateListVO item) {
        String image = extractFirstImage(item.getImages());
        List<String> tags = new ArrayList<>();
        if (item.getCategoryName() != null && !item.getCategoryName().isBlank()) {
            tags.add(item.getCategoryName());
        }
        if (item.getOfferCount() != null && item.getOfferCount() > 0) {
            tags.add(item.getOfferCount() + "个报价");
        }
        if (item.getSellerCount() != null && item.getSellerCount() > 0) {
            tags.add(item.getSellerCount() + "家商家");
        }

        return PhoneSimpleVO.builder()
                .id(item.getSpuId())
                .spuId(item.getSpuId())
                .name(item.getName())
                .brand(item.getBrand())
                .price(item.getPrice())
                .image(image)
                .tags(tags)
                .views(item.getViews())
                .collections(item.getCollections())
                .stock(item.getStock())
                .offerCount(item.getOfferCount())
                .sellerCount(item.getSellerCount())
                .categoryId(item.getCategoryId())
                .categoryName(item.getCategoryName())
                .build();
    }

    private PhoneSimpleVO convertToSimpleVO(Phone phone) {
        String image = extractFirstImage(phone.getImages());
        List<String> tags = parseJsonArray(phone.getTags());

        return PhoneSimpleVO.builder()
                .id(phone.getId())
                .name(phone.getName())
                .brand(phone.getBrand())
                .price(phone.getMsrp())
                .image(image)
                .tags(tags)
                .build();
    }

    private List<PhoneDetailVO.MerchantInfo> getMerchantInfoList(Long spuId, Long excludeItemId) {
        if (spuId == null) {
            return Collections.emptyList();
        }
        List<MerchantPhoneItemMapper.PhoneItemSimpleVO> simples =
                merchantPhoneItemMapper.selectItemsBySpuId(spuId, excludeItemId);
        return simples.stream()
                .map(s -> PhoneDetailVO.MerchantInfo.builder()
                        .merchantId(s.getSellerId())
                        .merchantName(s.getMerchantName())
                        .avatar(s.getAvatar())
                        .price(s.getPrice())
                        .condition(s.getConditionLevel() != null && CONDITION_MAP.containsKey(s.getConditionLevel())
                                ? CONDITION_MAP.get(s.getConditionLevel()) : null)
                        .images(s.getImages())
                        .skuSpecs(s.getSkuSpecs())
                        .dynamicAttributes(s.getDynamicAttributes())
                        .stock(s.getStock())
                        .description(s.getDescription())
                        .build())
                .toList();
    }

    private Map<String, String> parseSkuSpecs(String skuSpecsJson) {
        if (skuSpecsJson == null || skuSpecsJson.isBlank()) {
            return new HashMap<>();
        }
        try {
            Map<String, String> specs = objectMapper.readValue(skuSpecsJson,
                    new TypeReference<Map<String, String>>() {});
            return specs != null ? specs : new HashMap<>();
        } catch (Exception e) {
            return new HashMap<>();
        }
    }

    private List<String> buildTagsFromSpecs(String skuSpecsJson, Integer conditionLevel) {
        List<String> tags = new ArrayList<>();
        if (skuSpecsJson != null && !skuSpecsJson.isBlank()) {
            try {
                Map<String, String> specs = objectMapper.readValue(skuSpecsJson,
                        new TypeReference<Map<String, String>>() {});
                if (specs != null) {
                    specs.values().stream()
                            .filter(StringUtils::hasText)
                            .forEach(tags::add);
                }
            } catch (Exception ignored) {
            }
        }
        if (conditionLevel != null && CONDITION_MAP.containsKey(conditionLevel)) {
            tags.add(CONDITION_MAP.get(conditionLevel));
        }
        return tags;
    }

    private String extractFirstImage(String imagesJson) {
        List<String> images = parseJsonArray(imagesJson);
        return images.isEmpty() ? null : images.get(0);
    }

    private String firstNonBlank(String first, String second) {
        return StringUtils.hasText(first) ? first : second;
    }

    private List<String> parseJsonArray(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            String cleaned = json.trim()
                    .replaceAll("`", "")
                    .replaceAll("\\s+", "");

            List<String> result = objectMapper.readValue(cleaned, new TypeReference<>() {});
            if (result != null) {
                for (int i = 0; i < result.size(); i++) {
                    if (result.get(i) != null) {
                        result.set(i, result.get(i).trim());
                    }
                }
            }
            return result != null ? result : Collections.emptyList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
