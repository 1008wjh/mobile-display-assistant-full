package com.mobile.assistant.phone.controller;

import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.common.util.JwtUtil;
import com.mobile.assistant.phone.service.PhoneService;
import com.mobile.assistant.phone.vo.MerchantPhoneDetailVO;
import com.mobile.assistant.phone.vo.PhoneDetailVO;
import com.mobile.assistant.phone.vo.PhoneSimpleVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 手机控制器（用户端）
 */
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class PhoneController {

    private final PhoneService phoneService;
    private final JwtUtil jwtUtil;

    /**
     * 手机列表
     */
    @GetMapping("/phones")
    public Result<PageResponse<PhoneSimpleVO>> listPhones(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortOrder) {
        PageResponse<PhoneSimpleVO> result = phoneService.getPhoneList(page, limit, brand, keyword, sortBy, sortOrder);
        return Result.success(result, "查询成功");
    }

    /**
     * 搜索手机型号（免鉴权）
     */
    @GetMapping("/phones/search")
    public Result<List<PhoneSimpleVO>> searchPhones(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "10") int limit) {
        List<PhoneSimpleVO> result = phoneService.searchPhones(keyword, limit);
        return Result.success(result, "查询成功");
    }

    /**
     * 搜索 SPU（分页，用于首页瀑布流搜索）
     */
    @GetMapping("/phone/search")
    public Result<PageResponse<PhoneSimpleVO>> searchSpu(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageResponse<PhoneSimpleVO> result = phoneService.searchSpu(keyword, page, pageSize);
        return Result.success(result, "查询成功");
    }

    /**
     * 货源详情（单个商家的商品）
     * 必须在 /phones/{id} 之前声明，否则 Spring 会把 "merchant" 匹配为 {id}
     */
    @GetMapping("/phones/merchant/{id}")
    public Result<MerchantPhoneDetailVO> merchantPhoneDetail(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            HttpServletRequest request) {
        
        Long userId = null;
        
        if (StringUtils.hasText(authHeader) && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                userId = jwtUtil.getUserIdFromToken(token);
            } catch (Exception e) {
                // token无效，userId保持null
            }
        }
        
        MerchantPhoneDetailVO detail = phoneService.getMerchantPhoneDetail(id, userId);
        return Result.success(detail, "查询成功");
    }

    /**
     * 手机详情
     */
    @GetMapping("/phones/{id}")
    public Result<PhoneDetailVO> phoneDetail(@PathVariable Long id) {
        PhoneDetailVO detail = phoneService.getPhoneDetail(id);
        return Result.success(detail, "查询成功");
    }
}
