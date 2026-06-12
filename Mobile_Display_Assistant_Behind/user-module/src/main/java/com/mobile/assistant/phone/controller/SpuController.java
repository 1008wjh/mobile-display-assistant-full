package com.mobile.assistant.phone.controller;

import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.phone.service.HomeService;
import com.mobile.assistant.phone.vo.SpuDetailVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * SPU 详情控制器
 */
@RestController
@RequestMapping("/v1/spu")
@RequiredArgsConstructor
public class SpuController {

    private final HomeService homeService;

    /**
     * 获取 SPU 详情（含商家报价列表）
     */
    @GetMapping("/{spuId}/details")
    public Result<SpuDetailVO> getSpuDetail(@PathVariable Long spuId) {
        SpuDetailVO detail = homeService.getSpuDetail(spuId);
        if (detail == null) {
            return Result.success(null);
        }
        return Result.success(detail);
    }
}
