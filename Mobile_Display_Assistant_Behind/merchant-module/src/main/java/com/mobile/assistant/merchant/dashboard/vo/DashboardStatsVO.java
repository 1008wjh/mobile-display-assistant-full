package com.mobile.assistant.merchant.dashboard.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 仪表盘统计数据VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsVO {

    /**
     * 在售手机数量
     */
    private Integer listedPhones;

    /**
     * 待审核手机数量
     */
    private Integer pendingPhones;

    /**
     * 已拒绝手机数量
     */
    private Integer rejectedPhones;

    /**
     * 今日咨询数量
     */
    private Integer todayMessages;

    /**
     * 商家待回复咨询数量
     */
    private Integer unreadMessages;

    /**
     * 总浏览量（所有商品的views之和）
     */
    private Integer totalViews;

    /**
     * 总收藏数（所有商品的collections之和）
     */
    private Integer totalCollections;
}
