package com.mobile.assistant.merchant.order.service;

import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.merchant.order.dto.ShipOrderRequest;
import com.mobile.assistant.merchant.order.dto.UpdateOrderPriceRequest;
import com.mobile.assistant.merchant.order.vo.OrderVO;

import java.math.BigDecimal;

/**
 * 订单服务接口
 */
public interface OrderService {

    /**
     * 获取商家订单列表
     *
     * @param sellerId 商家ID
     * @param status 订单状态筛选
     * @param page 页码
     * @param limit 每页数量
     * @return 订单列表
     */
    PageResponse<OrderVO> getOrderList(Long sellerId, String status, Integer page, Integer limit);

    /**
     * 修改订单价格
     *
     * @param sellerId 商家ID
     * @param orderId 订单ID
     * @param request 修改价格请求
     */
    void updateOrderPrice(Long sellerId, Long orderId, UpdateOrderPriceRequest request);

    /**
     * 订单发货
     *
     * @param sellerId 商家ID
     * @param orderId 订单ID
     * @param request 发货请求
     */
    void shipOrder(Long sellerId, Long orderId, ShipOrderRequest request);
}
