package com.mobile.assistant.merchant.order.controller;

import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.common.util.UserContext;
import com.mobile.assistant.merchant.order.dto.ShipOrderRequest;
import com.mobile.assistant.merchant.order.dto.UpdateOrderPriceRequest;
import com.mobile.assistant.merchant.order.service.OrderService;
import com.mobile.assistant.merchant.order.vo.OrderVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 商家订单控制器
 */
@RestController
@RequestMapping("/v1/merchant/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /**
     * 获取订单列表
     */
    @GetMapping
    public Result<PageResponse<OrderVO>> getOrderList(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer limit) {
        Long sellerId = UserContext.getUserId();
        PageResponse<OrderVO> response = orderService.getOrderList(sellerId, status, page, limit);
        return Result.success(response, "查询成功");
    }

    /**
     * 修改订单价格
     */
    @PutMapping("/{id}/price")
    public Result<Void> updateOrderPrice(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderPriceRequest request) {
        Long sellerId = UserContext.getUserId();
        orderService.updateOrderPrice(sellerId, id, request);
        return Result.success(null, "改价成功");
    }

    /**
     * 订单发货
     */
    @PutMapping("/{id}/ship")
    public Result<Void> shipOrder(
            @PathVariable Long id,
            @Valid @RequestBody ShipOrderRequest request) {
        Long sellerId = UserContext.getUserId();
        orderService.shipOrder(sellerId, id, request);
        return Result.success(null, "发货成功");
    }
}
