package com.mobile.assistant.phone.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mobile.assistant.phone.entity.Category;
import com.mobile.assistant.phone.entity.PhoneSpu;
import com.mobile.assistant.phone.mapper.CategoryMapper;
import com.mobile.assistant.phone.mapper.MerchantPhoneItemMapper;
import com.mobile.assistant.phone.mapper.MerchantPhoneItemMapper.OfferWithMerchantVO;
import com.mobile.assistant.phone.mapper.MerchantPhoneItemMapper.StartingPriceVO;
import com.mobile.assistant.phone.mapper.PhoneSpuMapper;
import com.mobile.assistant.phone.service.HomeService;
import com.mobile.assistant.phone.vo.HomeZoneVO;
import com.mobile.assistant.phone.vo.HomeZoneVO.SpuCardVO;
import com.mobile.assistant.phone.vo.PhoneSimpleVO;
import com.mobile.assistant.phone.vo.SpuDetailVO;
import com.mobile.assistant.phone.vo.SpuDetailVO.MerchantOfferGroupVO;
import com.mobile.assistant.phone.vo.SpuDetailVO.OfferVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HomeServiceImpl implements HomeService {

    private final CategoryMapper categoryMapper;
    private final PhoneSpuMapper phoneSpuMapper;
    private final MerchantPhoneItemMapper merchantPhoneItemMapper;

    private static final Map<Integer, String> CONDITION_MAP = Map.of(
            1, "全新", 2, "充新", 3, "靓机", 4, "小花", 5, "大花"
    );

    @Override
    public List<HomeZoneVO> getHomeZones() {
        // 1. 查询所有启用类目
        LambdaQueryWrapper<Category> catWrapper = new LambdaQueryWrapper<>();
        catWrapper.eq(Category::getStatus, 1).orderByAsc(Category::getSortOrder);
        List<Category> categories = categoryMapper.selectList(catWrapper);

        if (categories.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. 按类目查 SPU，收集所有 SPU ID
        Map<Long, List<PhoneSpu>> catSpuMap = new LinkedHashMap<>();
        List<Long> allSpuIds = new ArrayList<>();

        for (Category cat : categories) {
            List<PhoneSpu> spus = phoneSpuMapper.selectVisibleSpus(cat.getId(), 0, 20);
            if (!spus.isEmpty()) {
                catSpuMap.put(cat.getId(), spus);
                spus.forEach(s -> allSpuIds.add(s.getId()));
            }
        }

        // 3. 批量查最低价
        Map<Long, BigDecimal> priceMap = new HashMap<>();
        if (!allSpuIds.isEmpty()) {
            List<StartingPriceVO> prices = merchantPhoneItemMapper.selectStartingPricesBySpuIds(allSpuIds);
            for (StartingPriceVO p : prices) {
                priceMap.put(p.getSpuId(), p.getStartingPrice());
            }
        }

        // 4. 批量查每个 SPU 的首张图片（从第一个上架 offer 取）
        Map<Long, String> imageMap = new HashMap<>();
        for (Long spuId : allSpuIds) {
            LambdaQueryWrapper<com.mobile.assistant.phone.entity.MerchantPhoneItem> imgWrapper = new LambdaQueryWrapper<>();
            imgWrapper.eq(com.mobile.assistant.phone.entity.MerchantPhoneItem::getSpuId, spuId)
                      .eq(com.mobile.assistant.phone.entity.MerchantPhoneItem::getStatus, 1)
                      .orderByAsc(com.mobile.assistant.phone.entity.MerchantPhoneItem::getId)
                      .last("LIMIT 1");
            com.mobile.assistant.phone.entity.MerchantPhoneItem firstOffer =
                    merchantPhoneItemMapper.selectOne(imgWrapper);
            if (firstOffer != null && firstOffer.getImages() != null) {
                imageMap.put(spuId, extractFirstImage(firstOffer.getImages()));
            }
        }

        // 5. 组装结果
        List<HomeZoneVO> zones = new ArrayList<>();
        for (Category cat : categories) {
            List<PhoneSpu> spus = catSpuMap.get(cat.getId());
            if (spus == null || spus.isEmpty()) {
                // 即使没有数据，也返回空的 zone
                HomeZoneVO emptyZone = new HomeZoneVO();
                emptyZone.setCategoryId(cat.getId());
                emptyZone.setCategoryName(cat.getName());
                emptyZone.setCategoryIcon(cat.getIcon());
                emptyZone.setItems(Collections.emptyList());
                zones.add(emptyZone);
                continue;
            }

            List<SpuCardVO> items = spus.stream().map(spu -> {
                SpuCardVO card = new SpuCardVO();
                card.setId(spu.getId());
                card.setBrand(spu.getBrand());
                card.setModel(spu.getModel());
                card.setName((spu.getBrand() != null ? spu.getBrand() : "") + " " +
                             (spu.getModel() != null ? spu.getModel() : ""));
                card.setImageUrl(firstNonBlank(extractFirstImage(spu.getOfficialImages()),
                        imageMap.getOrDefault(spu.getId(), "")));
                card.setStartingPrice(priceMap.get(spu.getId()));
                return card;
            }).collect(Collectors.toList());

            HomeZoneVO zone = new HomeZoneVO();
            zone.setCategoryId(cat.getId());
            zone.setCategoryName(cat.getName());
            zone.setCategoryIcon(cat.getIcon());
            zone.setItems(items);
            zones.add(zone);
        }

        return zones;
    }

    @Override
    public List<PhoneSimpleVO> getSpuListByCategory(Long categoryId, int page, int pageSize) {
        int offset = (page - 1) * pageSize;

        List<PhoneSpu> spus = phoneSpuMapper.selectVisibleSpus(categoryId, offset, pageSize);
        if (spus.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> spuIds = spus.stream().map(PhoneSpu::getId).toList();

        Map<Long, BigDecimal> priceMap = new HashMap<>();
        List<StartingPriceVO> prices = merchantPhoneItemMapper.selectStartingPricesBySpuIds(spuIds);
        for (StartingPriceVO p : prices) {
            priceMap.put(p.getSpuId(), p.getStartingPrice());
        }

        Map<Long, String> imageMap = new HashMap<>();
        for (Long spuId : spuIds) {
            LambdaQueryWrapper<com.mobile.assistant.phone.entity.MerchantPhoneItem> imgWrapper = new LambdaQueryWrapper<>();
            imgWrapper.eq(com.mobile.assistant.phone.entity.MerchantPhoneItem::getSpuId, spuId)
                      .eq(com.mobile.assistant.phone.entity.MerchantPhoneItem::getStatus, 1)
                      .orderByAsc(com.mobile.assistant.phone.entity.MerchantPhoneItem::getId)
                      .last("LIMIT 1");
            com.mobile.assistant.phone.entity.MerchantPhoneItem firstOffer =
                    merchantPhoneItemMapper.selectOne(imgWrapper);
            if (firstOffer != null && firstOffer.getImages() != null) {
                imageMap.put(spuId, extractFirstImage(firstOffer.getImages()));
            }
        }

        return spus.stream().map(spu -> {
            String name = ((spu.getBrand() != null ? spu.getBrand() : "") + " " +
                         (spu.getModel() != null ? spu.getModel() : "")).trim();
            return com.mobile.assistant.phone.vo.PhoneSimpleVO.builder()
                    .id(spu.getId())
                    .name(name)
                    .brand(spu.getBrand())
                    .price(priceMap.get(spu.getId()))
                    .image(firstNonBlank(extractFirstImage(spu.getOfficialImages()), imageMap.get(spu.getId())))
                    .tags(Collections.emptyList())
                    .build();
        }).collect(Collectors.toList());
    }

    @Override
    public SpuDetailVO getSpuDetail(Long spuId) {
        PhoneSpu spu = phoneSpuMapper.selectById(spuId);
        if (spu == null) return null;
        if (!Objects.equals(spu.getStatus(), 1) || !Objects.equals(spu.getVerificationStatus(), 1)) {
            return null;
        }

        Category category = categoryMapper.selectById(spu.getCategoryId());

        List<OfferWithMerchantVO> rawOffers = merchantPhoneItemMapper.selectOffersBySpuIdForUser(spuId);
        if (rawOffers.isEmpty()) {
            return null;
        }

        String spuImageUrl = extractFirstImage(spu.getOfficialImages());
        List<OfferVO> offers = new ArrayList<>();
        Map<Long, MerchantOfferGroupVO> groupMap = new LinkedHashMap<>();
        for (int i = 0; i < rawOffers.size(); i++) {
            OfferWithMerchantVO raw = rawOffers.get(i);
            OfferVO offer = new OfferVO();
            offer.setId(raw.getId());
            offer.setSellerId(raw.getSellerId());
            offer.setPrice(raw.getPrice());
            offer.setSkuSpecs(raw.getSkuSpecs());
            offer.setDynamicAttributes(raw.getDynamicAttributes());
            offer.setImages(raw.getImages());
            offer.setPublishTime(formatRelativeTime(raw.getPublishTime()));
            offer.setViews(raw.getViews());
            offer.setConditionLevel(raw.getConditionLevel());
            offer.setConditionText(CONDITION_MAP.getOrDefault(raw.getConditionLevel(), ""));
            offer.setMerchantName(raw.getMerchantName());
            offer.setMerchantAvatar(raw.getMerchantAvatar());
            offers.add(offer);

            // 取首张图片作为 SPU 展示图
            if (i == 0 && spuImageUrl.isEmpty()) {
                spuImageUrl = extractFirstImage(raw.getImages());
            }

            Long sellerId = raw.getSellerId() != null ? raw.getSellerId() : 0L;
            MerchantOfferGroupVO group = groupMap.get(sellerId);
            if (group == null) {
                group = new MerchantOfferGroupVO();
                group.setSellerId(raw.getSellerId());
                group.setMerchantName(raw.getMerchantName());
                group.setMerchantAvatar(raw.getMerchantAvatar());
                group.setStartingPrice(raw.getPrice());
                group.setCoverImage(extractFirstImage(raw.getImages()));
                group.setOffers(new ArrayList<>());
                groupMap.put(sellerId, group);
            }
            if (raw.getPrice() != null && (group.getStartingPrice() == null
                    || raw.getPrice().compareTo(group.getStartingPrice()) < 0)) {
                group.setStartingPrice(raw.getPrice());
            }
            if ((group.getCoverImage() == null || group.getCoverImage().isBlank())
                    && raw.getImages() != null) {
                group.setCoverImage(extractFirstImage(raw.getImages()));
            }
            group.getOffers().add(offer);
        }
        List<MerchantOfferGroupVO> merchantGroups = new ArrayList<>(groupMap.values());
        merchantGroups.forEach(group -> group.setOfferCount(group.getOffers().size()));
        merchantGroups.sort(Comparator.comparing(MerchantOfferGroupVO::getStartingPrice,
                Comparator.nullsLast(BigDecimal::compareTo)));

        SpuDetailVO vo = new SpuDetailVO();
        vo.setId(spu.getId());
        vo.setBrand(spu.getBrand());
        vo.setModel(spu.getModel());
        vo.setName((spu.getBrand() != null ? spu.getBrand() : "") + " " +
                    (spu.getModel() != null ? spu.getModel() : ""));
        vo.setImageUrl(spuImageUrl);
        vo.setCategoryId(spu.getCategoryId());
        vo.setCategoryName(category != null ? category.getName() : "");
        vo.setOffers(offers);
        vo.setMerchantGroups(merchantGroups);
        return vo;
    }

    private String extractFirstImage(String imagesJson) {
        if (imagesJson == null || imagesJson.isEmpty()) return "";
        try {
            String trimmed = imagesJson.trim();
            if (trimmed.startsWith("[")) {
                // JSON array: extract first element
                int start = trimmed.indexOf('"');
                if (start >= 0) {
                    int end = trimmed.indexOf('"', start + 1);
                    if (end > start) return trimmed.substring(start + 1, end);
                }
            }
            return trimmed;
        } catch (Exception e) {
            return "";
        }
    }

    private String firstNonBlank(String first, String second) {
        return first != null && !first.isBlank() ? first : (second != null ? second : "");
    }

    private String formatRelativeTime(LocalDateTime time) {
        if (time == null) return "";
        long minutes = ChronoUnit.MINUTES.between(time, LocalDateTime.now());
        if (minutes < 1) return "刚刚";
        if (minutes < 60) return minutes + " 分钟前";
        long hours = ChronoUnit.HOURS.between(time, LocalDateTime.now());
        if (hours < 24) return hours + " 小时前";
        long days = ChronoUnit.DAYS.between(time, LocalDateTime.now());
        if (days < 30) return days + " 天前";
        return String.format("%d-%02d-%02d", time.getYear(), time.getMonthValue(), time.getDayOfMonth());
    }
}
