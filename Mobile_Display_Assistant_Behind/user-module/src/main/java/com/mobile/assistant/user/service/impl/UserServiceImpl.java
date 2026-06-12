package com.mobile.assistant.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mobile.assistant.phone.mapper.MerchantPhoneItemMapper;
import com.mobile.assistant.phone.vo.PhoneSimpleVO;
import com.mobile.assistant.user.dto.UpdateProfileRequest;
import com.mobile.assistant.user.entity.User;
import com.mobile.assistant.user.entity.UserFavorite;
import com.mobile.assistant.user.entity.UserHistory;
import com.mobile.assistant.user.mapper.UserFavoriteMapper;
import com.mobile.assistant.user.mapper.UserHistoryMapper;
import com.mobile.assistant.user.mapper.UserMapper;
import com.mobile.assistant.user.service.UserService;
import com.mobile.assistant.user.vo.UserProfileVO;
import com.mobile.assistant.user.vo.UserStatsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final UserFavoriteMapper favoriteMapper;
    private final UserHistoryMapper historyMapper;
    private final MerchantPhoneItemMapper merchantPhoneItemMapper;
    private final ObjectMapper objectMapper;

    private static final Map<Integer, String> CONDITION_MAP = Map.of(
            1, "全新未拆封",
            2, "几乎全新",
            3, "轻微使用",
            4, "明显使用",
            5, "功能正常有瑕疵"
    );

    @Override
    public UserProfileVO getProfile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return null;
        }

        Long favoritesCount = favoriteMapper.selectCount(
                new LambdaQueryWrapper<UserFavorite>().eq(UserFavorite::getUserId, userId)
        );
        Long historyCount = historyMapper.selectCount(
                new LambdaQueryWrapper<UserHistory>().eq(UserHistory::getUserId, userId)
        );

        UserStatsVO stats = UserStatsVO.builder()
                .favoritesCount(favoritesCount.intValue())
                .historyCount(historyCount.intValue())
                .build();

        return UserProfileVO.builder()
                .id(user.getId())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .phone(user.getPhone())
                .bio(user.getBio())
                .stats(stats)
                .build();
    }

    @Override
    public void updateProfile(Long userId, UpdateProfileRequest request) {
        User user = new User();
        user.setId(userId);
        user.setNickname(request.getNickname());
        user.setAvatar(request.getAvatar());
        user.setPhone(request.getPhone());
        user.setBio(request.getBio());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    public List<PhoneSimpleVO> getFavorites(Long userId) {
        List<UserFavorite> favorites = favoriteMapper.selectList(
                new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .orderByDesc(UserFavorite::getCreatedAt)
        );
        if (favorites.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> phoneIds = favorites.stream().map(UserFavorite::getPhoneId).toList();
        List<MerchantPhoneItemMapper.PhoneItemListVO> items =
                merchantPhoneItemMapper.selectItemsByIds(phoneIds);

        Map<Long, MerchantPhoneItemMapper.PhoneItemListVO> itemMap = new HashMap<>();
        items.forEach(item -> itemMap.put(item.getId(), item));

        List<PhoneSimpleVO> result = new ArrayList<>();
        for (UserFavorite fav : favorites) {
            MerchantPhoneItemMapper.PhoneItemListVO item = itemMap.get(fav.getPhoneId());
            if (item != null) {
                result.add(convertItemToVO(item));
            }
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Boolean> toggleFavorite(Long userId, Long phoneId) {
        // phoneId 是 merchant_offer.id（商家商品ID）
        LambdaQueryWrapper<UserFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFavorite::getUserId, userId)
                .eq(UserFavorite::getPhoneId, phoneId);

        UserFavorite existing = favoriteMapper.selectOne(wrapper);
        boolean favorited;

        if (existing != null) {
            favoriteMapper.deleteById(existing.getId());
            favorited = false;

            // 更新商品收藏数 - 减1
            merchantPhoneItemMapper.decrementCollections(phoneId);

            log.info("用户取消收藏: userId={}, phoneId={}", userId, phoneId);
        } else {
            UserFavorite fav = new UserFavorite();
            fav.setUserId(userId);
            fav.setPhoneId(phoneId);
            fav.setCreatedAt(LocalDateTime.now());
            favoriteMapper.insert(fav);
            favorited = true;

            // 更新商品收藏数 - 加1
            merchantPhoneItemMapper.incrementCollections(phoneId);

            log.info("用户添加收藏: userId={}, phoneId={}", userId, phoneId);
        }

        return Map.of("favorited", favorited);
    }

    @Override
    public List<PhoneSimpleVO> getHistory(Long userId) {
        List<UserHistory> histories = historyMapper.selectList(
                new LambdaQueryWrapper<UserHistory>()
                        .eq(UserHistory::getUserId, userId)
                        .orderByDesc(UserHistory::getViewedAt)
        );
        if (histories.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> phoneIds = histories.stream().map(UserHistory::getPhoneId).toList();
        List<MerchantPhoneItemMapper.PhoneItemListVO> items =
                merchantPhoneItemMapper.selectItemsByIds(phoneIds);

        Map<Long, MerchantPhoneItemMapper.PhoneItemListVO> itemMap = new HashMap<>();
        items.forEach(item -> itemMap.put(item.getId(), item));

        List<PhoneSimpleVO> result = new ArrayList<>();
        for (UserHistory hist : histories) {
            MerchantPhoneItemMapper.PhoneItemListVO item = itemMap.get(hist.getPhoneId());
            if (item != null) {
                result.add(convertItemToVO(item));
            }
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> reportHistory(Long userId, Long phoneId) {
        int affectedRows = historyMapper.upsertViewedAt(userId, phoneId);
        int viewCount = historyMapper.countDistinctUsersByPhoneId(phoneId);
        merchantPhoneItemMapper.updateViewsIfLower(phoneId, viewCount);
        var item = merchantPhoneItemMapper.selectById(phoneId);
        int displayViewCount = item != null && item.getViews() != null ? item.getViews() : viewCount;
        if (affectedRows == 1) {
            return Map.of("viewCounted", true, "viewCount", displayViewCount);
        }
        return Map.of("viewCounted", false, "viewCount", displayViewCount);
    }

    /**
     * 将 PhoneItemListVO（已联表获取 name/brand/skuSpecs）转换为 PhoneSimpleVO
     */
    private PhoneSimpleVO convertItemToVO(MerchantPhoneItemMapper.PhoneItemListVO item) {
        List<String> tags = buildTagsFromSpecs(item.getSkuSpecs(), item.getConditionLevel());

        return PhoneSimpleVO.builder()
                .id(item.getId())
                .name(item.getName())
                .brand(item.getBrand())
                .price(item.getPrice())
                .image(extractFirstImage(item.getImages()))
                .tags(tags)
                .views(item.getViews())
                .collections(item.getCollections())
                .stock(item.getStock())
                .build();
    }

    private List<String> buildTagsFromSpecs(String skuSpecsJson, Integer conditionLevel) {
        List<String> tags = new ArrayList<>();
        if (skuSpecsJson != null && !skuSpecsJson.isBlank()) {
            try {
                Map<String, String> specs = objectMapper.readValue(skuSpecsJson,
                        new TypeReference<Map<String, String>>() {});
                specs.values().stream()
                        .filter(StringUtils::hasText)
                        .forEach(tags::add);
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

    private List<String> parseJsonArray(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            String cleaned = json.trim().replaceAll("`", "").replaceAll("\\s+", "");
            List<String> result = objectMapper.readValue(cleaned, new TypeReference<>() {});
            return result != null ? result : Collections.emptyList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
