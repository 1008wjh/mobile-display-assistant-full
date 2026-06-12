package com.mobile.assistant.merchant.dashboard.service;

import com.mobile.assistant.merchant.dashboard.vo.DashboardStatsVO;
import com.mobile.assistant.merchant.dashboard.vo.HotRankingVO;
import com.mobile.assistant.merchant.dashboard.vo.MerchantHomeVO;
import com.mobile.assistant.merchant.dashboard.vo.SalesTrendVO;

import java.util.List;

/**
 * 仪表盘服务接口
 */
public interface DashboardService {

    /**
     * 获取仪表盘统计数据
     *
     * @param merchantId 商家用户ID
     * @return 统计数据
     */
    DashboardStatsVO getDashboardStats(Long merchantId);

    /**
     * 获取商家端首页摘要
     *
     * @param merchantId 商家用户ID
     * @return 首页摘要
     */
    MerchantHomeVO getHomeSummary(Long merchantId);

    /**
     * 获取销量趋势数据
     *
     * @param merchantId 商家用户ID
     * @param period 时间维度：day=日, month=月, year=年
     * @return 销量趋势列表
     */
    List<SalesTrendVO> getSalesTrend(Long merchantId, String period);

    /**
     * 获取热销机型排行
     *
     * @param merchantId 商家用户ID
     * @param limit 返回数量
     * @return 热销排行列表
     */
    List<HotRankingVO> getHotRanking(Long merchantId, Integer limit);
}
