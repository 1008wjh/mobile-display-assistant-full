package com.mobile.assistant.merchant.dashboard.controller;

import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.common.util.UserContext;
import com.mobile.assistant.merchant.dashboard.service.DashboardService;
import com.mobile.assistant.merchant.dashboard.vo.DashboardStatsVO;
import com.mobile.assistant.merchant.dashboard.vo.HotRankingVO;
import com.mobile.assistant.merchant.dashboard.vo.MerchantHomeVO;
import com.mobile.assistant.merchant.dashboard.vo.SalesTrendVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 仪表盘控制器
 */
@RestController
@RequestMapping("/v1/merchant/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * 获取仪表盘统计数据
     */
    @GetMapping
    public Result<DashboardStatsVO> getDashboardStats() {
        Long merchantId = UserContext.getUserId();
        DashboardStatsVO stats = dashboardService.getDashboardStats(merchantId);
        return Result.success(stats, "查询成功");
    }

    /**
     * 获取商家端首页摘要
     */
    @GetMapping("/home")
    public Result<MerchantHomeVO> getHomeSummary() {
        Long merchantId = UserContext.getUserId();
        MerchantHomeVO home = dashboardService.getHomeSummary(merchantId);
        return Result.success(home, "查询成功");
    }

    /**
     * 获取销量趋势数据
     */
    @GetMapping("/sales-trend")
    public Result<List<SalesTrendVO>> getSalesTrend(@RequestParam String period) {
        Long merchantId = UserContext.getUserId();
        List<SalesTrendVO> trendList = dashboardService.getSalesTrend(merchantId, period);
        return Result.success(trendList, "查询成功");
    }

    /**
     * 获取热销机型排行
     */
    @GetMapping("/hot-ranking")
    public Result<List<HotRankingVO>> getHotRanking(@RequestParam(defaultValue = "10") Integer limit) {
        Long merchantId = UserContext.getUserId();
        List<HotRankingVO> rankingList = dashboardService.getHotRanking(merchantId, limit);
        return Result.success(rankingList, "查询成功");
    }
}
