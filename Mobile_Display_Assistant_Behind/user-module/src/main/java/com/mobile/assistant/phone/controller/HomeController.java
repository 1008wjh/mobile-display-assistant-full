package com.mobile.assistant.phone.controller;

import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.phone.service.HomeService;
import com.mobile.assistant.phone.vo.HomeZoneVO;
import com.mobile.assistant.phone.vo.PhoneSimpleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 首页控制器
 */
@RestController
@RequestMapping("/v1/home")
@RequiredArgsConstructor
public class HomeController {

    private final HomeService homeService;

    /**
     * 获取首页按类目分组的 SPU 列表
     */
    @GetMapping("/zones")
    public Result<List<HomeZoneVO>> getHomeZones() {
        return Result.success(homeService.getHomeZones());
    }

    /**
     * 获取某个类目的 SPU 列表（分页加载）
     */
    @GetMapping("/category/{categoryId}/list")
    public Result<List<PhoneSimpleVO>> getCategorySpuList(
            @PathVariable Long categoryId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(homeService.getSpuListByCategory(categoryId, page, pageSize));
    }
}
