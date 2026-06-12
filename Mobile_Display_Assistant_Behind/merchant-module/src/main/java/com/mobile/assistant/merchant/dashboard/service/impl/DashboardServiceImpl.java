package com.mobile.assistant.merchant.dashboard.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mobile.assistant.merchant.dashboard.service.DashboardService;
import com.mobile.assistant.merchant.dashboard.vo.DashboardStatsVO;
import com.mobile.assistant.merchant.dashboard.vo.HotRankingVO;
import com.mobile.assistant.merchant.dashboard.vo.MerchantHomeVO;
import com.mobile.assistant.merchant.dashboard.vo.SalesTrendVO;
import com.mobile.assistant.merchant.conversation.vo.ConversationVO;
import com.mobile.assistant.merchant.entity.User;
import com.mobile.assistant.merchant.mapper.UserMapper;
import com.mobile.assistant.merchant.order.entity.Order;
import com.mobile.assistant.merchant.order.mapper.OrderMapper;
import com.mobile.assistant.merchant.phone.entity.MerchantPhoneItem;
import com.mobile.assistant.merchant.phone.entity.PhoneSpu;
import com.mobile.assistant.merchant.phone.mapper.MerchantPhoneItemMapper;
import com.mobile.assistant.merchant.phone.mapper.PhoneSpuMapper;
import com.mobile.assistant.merchant.conversation.entity.Conversation;
import com.mobile.assistant.merchant.conversation.mapper.ConversationMapper;
import com.mobile.assistant.merchant.shop.entity.Shop;
import com.mobile.assistant.merchant.shop.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final MerchantPhoneItemMapper phoneItemMapper;
    private final OrderMapper orderMapper;
    private final ConversationMapper conversationMapper;
    private final PhoneSpuMapper phoneSpuMapper;
    private final UserMapper userMapper;
    private final ShopMapper shopMapper;

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    @Override
    public DashboardStatsVO getDashboardStats(Long merchantId) {
        Long listedCount = phoneItemMapper.selectCount(
                new LambdaQueryWrapper<MerchantPhoneItem>()
                        .eq(MerchantPhoneItem::getSellerId, merchantId)
                        .eq(MerchantPhoneItem::getStatus, 1));

        Long pendingCount = phoneItemMapper.selectCount(
                new LambdaQueryWrapper<MerchantPhoneItem>()
                        .eq(MerchantPhoneItem::getSellerId, merchantId)
                        .eq(MerchantPhoneItem::getStatus, 4));

        Long rejectedCount = phoneItemMapper.selectCount(
                new LambdaQueryWrapper<MerchantPhoneItem>()
                        .eq(MerchantPhoneItem::getSellerId, merchantId)
                        .eq(MerchantPhoneItem::getStatus, 5));

        List<Conversation> conversations = conversationMapper.selectList(
                new LambdaQueryWrapper<Conversation>()
                        .eq(Conversation::getMerchantId, merchantId)
                        .select(Conversation::getLastMsgTime, Conversation::getMerchantUnread));

        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        int todayMsgCount = (int) conversations.stream()
                .filter(conversation -> conversation.getLastMsgTime() != null
                        && !conversation.getLastMsgTime().isBefore(todayStart))
                .count();

        int unreadMessages = conversations.stream()
                .mapToInt(conversation -> conversation.getMerchantUnread() != null
                        ? conversation.getMerchantUnread() : 0)
                .sum();

        List<MerchantPhoneItem> allItems = phoneItemMapper.selectList(
                new LambdaQueryWrapper<MerchantPhoneItem>()
                        .eq(MerchantPhoneItem::getSellerId, merchantId)
                        .select(MerchantPhoneItem::getViews, MerchantPhoneItem::getCollections));

        int totalViews = allItems.stream()
                .mapToInt(item -> item.getViews() != null ? item.getViews() : 0)
                .sum();
        int totalCollections = allItems.stream()
                .mapToInt(item -> item.getCollections() != null ? item.getCollections() : 0)
                .sum();

        return DashboardStatsVO.builder()
                .listedPhones(listedCount.intValue())
                .pendingPhones(pendingCount.intValue())
                .rejectedPhones(rejectedCount.intValue())
                .todayMessages(todayMsgCount)
                .unreadMessages(unreadMessages)
                .totalViews(totalViews)
                .totalCollections(totalCollections)
                .build();
    }

    @Override
    public MerchantHomeVO getHomeSummary(Long merchantId) {
        DashboardStatsVO stats = getDashboardStats(merchantId);

        return MerchantHomeVO.builder()
                .shopName(resolveShopName(merchantId))
                .listedPhones(stats.getListedPhones())
                .pendingPhones(stats.getPendingPhones())
                .rejectedPhones(stats.getRejectedPhones())
                .todayMessages(stats.getTodayMessages())
                .unreadMessages(stats.getUnreadMessages())
                .totalViews(stats.getTotalViews())
                .totalCollections(stats.getTotalCollections())
                .recentConversations(getRecentConversations(merchantId))
                .build();
    }

    @Override
    public List<SalesTrendVO> getSalesTrend(Long merchantId, String period) {
        List<SalesTrendVO> trendList = new ArrayList<>();
        int steps;
        switch (period) {
            case "day" -> { steps = 7; }
            case "month" -> { steps = 6; }
            case "year" -> { steps = 12; }
            default -> { steps = 6; }
        }

        for (int i = steps - 1; i >= 0; i--) {
            LocalDateTime start, end;
            String label;

            if ("day".equals(period)) {
                LocalDate date = LocalDate.now().minusDays(i);
                start = date.atStartOfDay();
                end = date.atTime(LocalTime.MAX);
                label = date.getMonthValue() + "/" + date.getDayOfMonth();
            } else if ("year".equals(period)) {
                LocalDate date = LocalDate.now().minusMonths(i);
                start = date.withDayOfYear(1).atStartOfDay();
                end = date.withDayOfYear(date.lengthOfYear()).atTime(LocalTime.MAX);
                label = date.getMonthValue() + "月";
            } else {
                LocalDate date = LocalDate.now().minusMonths(i);
                start = date.withDayOfMonth(1).atStartOfDay();
                end = date.withDayOfMonth(date.lengthOfMonth()).atTime(LocalTime.MAX);
                label = date.getMonthValue() + "月";
            }

            Long count = orderMapper.selectCount(
                    new LambdaQueryWrapper<Order>()
                            .eq(Order::getSellerId, merchantId)
                            .eq(Order::getStatus, 4)
                            .between(Order::getCompletedAt, start, end));

            trendList.add(SalesTrendVO.builder().label(label).value(count.intValue()).build());
        }

        return trendList;
    }

    @Override
    public List<HotRankingVO> getHotRanking(Long merchantId, Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 10;
        }

        List<Order> completedOrders = orderMapper.selectList(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getSellerId, merchantId)
                        .eq(Order::getStatus, 4));

        Map<Long, Long> salesMap = completedOrders.stream()
                .collect(Collectors.groupingBy(Order::getMerchantPhoneId, Collectors.counting()));

        List<HotRankingVO> rankingList = new ArrayList<>();
        salesMap.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .limit(limit)
                .forEach(entry -> {
                    MerchantPhoneItem item = phoneItemMapper.selectById(entry.getKey());
                    if (item != null) {
                        HotRankingVO.HotRankingVOBuilder builder = HotRankingVO.builder()
                                .id(item.getId())
                                .price(item.getPrice())
                                .conditionLevel(item.getConditionLevel())
                                .skuSpecs(item.getSkuSpecs())
                                .sales(entry.getValue().intValue());

                        // 从 product_spu 获取品牌和型号
                        if (item.getSpuId() != null) {
                            PhoneSpu spu = phoneSpuMapper.selectById(item.getSpuId());
                            if (spu != null) {
                                builder.brand(spu.getBrand())
                                        .modelName(spu.getBrand() + " " + spu.getModel());
                            }
                        }

                        if (builder.build().getModelName() == null) {
                            String desc = item.getDescription();
                            builder.modelName(desc != null && !desc.isEmpty()
                                    ? desc.substring(0, Math.min(desc.length(), 20))
                                    : "未知机型");
                        }

                        rankingList.add(builder.build());
                    }
                });

        return rankingList;
    }

    private String resolveShopName(Long merchantId) {
        Shop shop = shopMapper.selectOne(
                new LambdaQueryWrapper<Shop>()
                        .eq(Shop::getUserId, merchantId)
                        .select(Shop::getShopName)
                        .last("LIMIT 1"));
        if (shop != null && shop.getShopName() != null && !shop.getShopName().isBlank()) {
            return shop.getShopName();
        }

        User user = userMapper.selectById(merchantId);
        if (user != null && user.getNickname() != null && !user.getNickname().isBlank()) {
            return user.getNickname();
        }

        return "太和手机专营店";
    }

    private List<ConversationVO> getRecentConversations(Long merchantId) {
        List<Conversation> conversations = conversationMapper.selectList(
                new LambdaQueryWrapper<Conversation>()
                        .eq(Conversation::getMerchantId, merchantId)
                        .orderByDesc(Conversation::getLastMsgTime)
                        .last("LIMIT 3"));

        if (conversations.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> userIds = conversations.stream()
                .map(Conversation::getUserId)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, User> userMap = userIds.isEmpty()
                ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(User::getId, user -> user));

        List<ConversationVO> result = new ArrayList<>();
        for (Conversation conversation : conversations) {
            User user = userMap.get(conversation.getUserId());
            result.add(ConversationVO.builder()
                    .id(conversation.getId())
                    .userId(conversation.getUserId())
                    .userName(user != null && user.getNickname() != null ? user.getNickname() : "客户")
                    .userAvatar(user != null && user.getAvatar() != null ? user.getAvatar() : "")
                    .lastMsgContent(conversation.getLastMsgContent())
                    .lastMsgTime(conversation.getLastMsgTime())
                    .timeFormatted(formatTime(conversation.getLastMsgTime()))
                    .unreadCount(conversation.getMerchantUnread() != null ? conversation.getMerchantUnread() : 0)
                    .build());
        }

        return result;
    }

    private String formatTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "";
        }
        return dateTime.format(TIME_FORMATTER);
    }
}
