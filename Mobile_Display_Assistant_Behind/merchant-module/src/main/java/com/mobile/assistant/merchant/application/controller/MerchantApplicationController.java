package com.mobile.assistant.merchant.application.controller;

import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.common.util.UserContext;
import com.mobile.assistant.merchant.application.dto.MerchantApplyRequest;
import com.mobile.assistant.merchant.application.service.MerchantApplicationService;
import com.mobile.assistant.merchant.application.vo.ApplicationStatusVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 商家入驻控制器
 */
@RestController
@RequestMapping("/v1/user")
@RequiredArgsConstructor
public class MerchantApplicationController {

    private final MerchantApplicationService merchantApplicationService;

    /**
     * 提交商家入驻申请
     */
    @PostMapping("/apply-merchant")
    public Result<Void> applyMerchant(@Valid @RequestBody MerchantApplyRequest request) {
        Long userId = UserContext.getUserId();
        merchantApplicationService.applyMerchant(userId, request);
        return Result.success(null, "申请已提交，请等待审核");
    }

    /**
     * 查询商家入驻申请状态
     */
    @GetMapping("/apply-status")
    public Result<ApplicationStatusVO> getApplyStatus() {
        Long userId = UserContext.getUserId();
        ApplicationStatusVO status = merchantApplicationService.getApplyStatus(userId);
        return Result.success(status, "查询成功");
    }
}
