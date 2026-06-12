package com.mobile.assistant.user.merchant.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.phone.mapper.MerchantPhoneItemMapper;
import com.mobile.assistant.user.mapper.UserMapper;
import com.mobile.assistant.user.merchant.vo.MerchantSearchVO;
import com.mobile.assistant.user.merchant.vo.MerchantShopVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/v1/merchants")
@RequiredArgsConstructor
public class MerchantController {

    private final UserMapper userMapper;
    private final MerchantPhoneItemMapper merchantPhoneItemMapper;
    private final ObjectMapper objectMapper;

    @GetMapping("/search")
    public Result<List<MerchantSearchVO>> searchMerchants(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "6") int limit) {

        if (limit > 10) limit = 10;
        if (limit < 1) limit = 6;

        List<UserMapper.MerchantSearchResult> results =
                userMapper.searchMerchants(keyword, limit);

        List<MerchantSearchVO> voList = results.stream()
                .map(r -> MerchantSearchVO.builder()
                        .merchantId(r.getId())
                        .merchantName(r.getNickname())
                        .merchantAvatar(r.getAvatar() != null ? r.getAvatar() : "")
                        .bio(r.getBio() != null ? r.getBio() : "")
                        .build())
                .collect(Collectors.toList());

        return Result.success(voList, "查询成功");
    }

    @GetMapping("/{merchantId}/shop")
    public Result<MerchantShopVO> getMerchantShop(
            @PathVariable Long merchantId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(defaultValue = "20") int limit) {
        int currentPage = page != null ? page : 1;
        int currentPageSize = pageSize != null ? pageSize : limit;
        if (currentPage < 1) currentPage = 1;
        if (currentPageSize > 50) currentPageSize = 50;
        if (currentPageSize < 1) currentPageSize = 20;

        UserMapper.MerchantShopProfile profile = userMapper.selectMerchantShopProfile(merchantId);
        if (profile == null) {
            return Result.error(404, "商家不存在");
        }

        int offset = (currentPage - 1) * currentPageSize;
        long total = merchantPhoneItemMapper.countShopSpuGoodsBySeller(merchantId, categoryId);
        List<MerchantShopVO.GoodsItem> goods = merchantPhoneItemMapper
                .selectShopSpuGoodsBySeller(merchantId, categoryId, offset, currentPageSize)
                .stream()
                .map(item -> MerchantShopVO.GoodsItem.builder()
                        .id(item.getSpuId())
                        .spuId(item.getSpuId())
                        .name(item.getName())
                        .price(item.getPrice())
                        .image(extractFirstImage(item.getImages()))
                        .stock(item.getStock())
                        .views(item.getViews())
                        .collections(item.getCollections())
                        .conditionLevel(item.getConditionLevel())
                        .offerCount(item.getOfferCount())
                        .categoryId(item.getCategoryId())
                        .categoryName(item.getCategoryName())
                        .build())
                .collect(Collectors.toList());

        MerchantShopVO vo = MerchantShopVO.builder()
                .merchantId(profile.getMerchantId())
                .shopName(profile.getShopName())
                .merchantName(profile.getMerchantName())
                .merchantAvatar(profile.getMerchantAvatar())
                .logo(profile.getLogo())
                .contactName(profile.getContactName())
                .phone(profile.getPhone())
                .businessHours(formatBusinessHours(profile.getOpenTime(), profile.getCloseTime()))
                .address(profile.getAddress())
                .bio(profile.getBio())
                .goodsCount(profile.getGoodsCount())
                .page(currentPage)
                .pageSize(currentPageSize)
                .total(total)
                .hasMore(total > (long) currentPage * currentPageSize)
                .goods(goods)
                .build();

        return Result.success(vo, "查询成功");
    }

    private String formatBusinessHours(String openTime, String closeTime) {
        if (openTime == null || openTime.isBlank() || closeTime == null || closeTime.isBlank()) {
            return "";
        }
        return openTime + " - " + closeTime;
    }

    private String extractFirstImage(String imagesJson) {
        if (imagesJson == null || imagesJson.isBlank()) {
            return "";
        }
        try {
            List<String> images = objectMapper.readValue(imagesJson, new TypeReference<>() {});
            if (images == null) {
                return "";
            }
            return images.stream()
                    .filter(url -> url != null && !url.isBlank())
                    .findFirst()
                    .orElse("");
        } catch (Exception e) {
            return "";
        }
    }
}
