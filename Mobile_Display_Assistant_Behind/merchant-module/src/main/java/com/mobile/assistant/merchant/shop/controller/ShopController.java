package com.mobile.assistant.merchant.shop.controller;

import com.mobile.assistant.common.cos.CosService;
import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.common.util.UserContext;
import com.mobile.assistant.merchant.shop.dto.UpdateShopRequest;
import com.mobile.assistant.merchant.shop.service.ShopService;
import com.mobile.assistant.merchant.shop.vo.ShopInfoVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 店铺管理控制器
 */
@RestController
@RequestMapping("/v1/merchant/shop-info")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;
    private final CosService cosService;

    /**
     * 获取店铺资料
     */
    @GetMapping
    public Result<ShopInfoVO> getShopInfo() {
        Long merchantId = UserContext.getUserId();
        ShopInfoVO shopInfo = shopService.getShopInfo(merchantId);
        return Result.success(shopInfo, "查询成功");
    }

    /**
     * 提交店铺资料修改审核
     */
    @PutMapping
    public Result<Void> submitShopInfoUpdate(@Valid @RequestBody UpdateShopRequest request) {
        Long merchantId = UserContext.getUserId();
        shopService.submitShopInfoUpdate(merchantId, request);
        return Result.success(null, "提交审核成功，等待管理员审核");
    }

    /**
     * 上传店铺 Logo（multipart/form-data，字段名 file）
     */
    @PostMapping("/logo")
    public Result<Map<String, String>> uploadLogo(@RequestParam("file") MultipartFile file) {
        Long merchantId = UserContext.getUserId();
        // 上传到 COS shop 目录
        String logoUrl = cosService.upload(file, "shop");
        // 同步更新店铺 logo 字段
        shopService.uploadLogo(merchantId, logoUrl);
        return Result.success(Map.of("url", logoUrl), "上传成功");
    }
}
