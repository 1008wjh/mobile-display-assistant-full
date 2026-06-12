package com.mobile.assistant.merchant.phone.controller;

import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.common.util.UserContext;
import com.mobile.assistant.merchant.phone.dto.BatchPublishItemRequest;
import com.mobile.assistant.merchant.phone.dto.PhoneQueryRequest;
import com.mobile.assistant.merchant.phone.dto.PublishItemRequest;
import com.mobile.assistant.merchant.phone.service.MerchantPhoneItemService;
import com.mobile.assistant.merchant.phone.vo.PhoneItemDetailVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 商家单机货源控制器
 */
@RestController
@RequestMapping("/v1/phone-items")
@RequiredArgsConstructor
public class MerchantPhoneItemController {

    private final MerchantPhoneItemService merchantPhoneItemService;

    /**
     * 获取商家单机货源列表（分页 + 状态筛选）
     */
    @GetMapping
    public Result<PageResponse<PhoneItemDetailVO>> getItemList(PhoneQueryRequest request) {
        Long sellerId = UserContext.getUserId();
        PageResponse<PhoneItemDetailVO> response = merchantPhoneItemService.getItemList(sellerId, request);
        return Result.success(response, "查询成功");
    }

    /**
     * 发布新单机货源
     */
    @PostMapping
    public Result<Map<String, Long>> publishItem(@Valid @RequestBody PublishItemRequest request) {
        Long sellerId = UserContext.getUserId();
        Long itemId = merchantPhoneItemService.publishItem(sellerId, request);

        Map<String, Long> data = new HashMap<>();
        data.put("id", itemId);
        return Result.success(data, "发布成功，等待审核");
    }

    /**
     * 批量发布多个规格货源
     */
    @PostMapping("/batch")
    public Result<Map<String, Object>> publishItems(@Valid @RequestBody BatchPublishItemRequest request) {
        Long sellerId = UserContext.getUserId();
        List<Long> itemIds = merchantPhoneItemService.publishItems(sellerId, request.getItems());

        Map<String, Object> data = new HashMap<>();
        data.put("ids", itemIds);
        data.put("count", itemIds.size());
        return Result.success(data, "批量发布成功，等待审核");
    }

    /**
     * 编辑单机货源
     */
    @PutMapping("/{id}")
    public Result<Void> updateItem(@PathVariable Long id,
                                   @Valid @RequestBody PublishItemRequest request) {
        Long sellerId = UserContext.getUserId();
        merchantPhoneItemService.updateItem(sellerId, id, request);
        return Result.success(null, "修改成功");
    }

    /**
     * 删除单机货源（软删除）
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteItem(@PathVariable Long id) {
        Long sellerId = UserContext.getUserId();
        merchantPhoneItemService.deleteItem(sellerId, id);
        return Result.success(null, "删除成功");
    }

    /**
     * 查询单机货源聚合详情（Item + SKU + SPU 三层数据）
     */
    @GetMapping("/{id}/detail")
    public Result<PhoneItemDetailVO> getItemDetail(@PathVariable Long id) {
        PhoneItemDetailVO detail = merchantPhoneItemService.getDetail(id);
        return Result.success(detail, "查询成功");
    }

    /**
     * 下架商品
     */
    @PutMapping("/{id}/offline")
    public Result<Void> offlineItem(@PathVariable Long id) {
        Long sellerId = UserContext.getUserId();
        merchantPhoneItemService.offlineItem(sellerId, id);
        return Result.success(null, "下架成功");
    }

    /**
     * 重新提交审核
     */
    @PutMapping("/{id}/resubmit")
    public Result<Void> resubmitItem(@PathVariable Long id) {
        Long sellerId = UserContext.getUserId();
        merchantPhoneItemService.resubmitItem(sellerId, id);
        return Result.success(null, "已重新提交审核");
    }

    /**
     * 重新上架（需重新审核）
     */
    @PutMapping("/{id}/republish")
    public Result<Void> republishItem(@PathVariable Long id) {
        Long sellerId = UserContext.getUserId();
        merchantPhoneItemService.republishItem(sellerId, id);
        return Result.success(null, "重新提交成功");
    }
}
