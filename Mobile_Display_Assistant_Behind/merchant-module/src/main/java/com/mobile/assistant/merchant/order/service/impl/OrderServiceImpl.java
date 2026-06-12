package com.mobile.assistant.merchant.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.ResultCode;
import com.mobile.assistant.merchant.order.dto.ShipOrderRequest;
import com.mobile.assistant.merchant.order.dto.UpdateOrderPriceRequest;
import com.mobile.assistant.merchant.order.entity.Order;
import com.mobile.assistant.merchant.order.mapper.OrderMapper;
import com.mobile.assistant.merchant.order.service.OrderService;
import com.mobile.assistant.merchant.order.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderMapper orderMapper;

    @Override
    public PageResponse<OrderVO> getOrderList(Long sellerId, String status, Integer page, Integer limit) {
        if (page == null || page < 1) {
            page = 1;
        }
        if (limit == null || limit < 1) {
            limit = 20;
        }

        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getSellerId, sellerId);

        // 状态筛选
        if (status != null && !status.isEmpty()) {
            Integer statusCode = convertStatusToCode(status);
            if (statusCode != null) {
                wrapper.eq(Order::getStatus, statusCode);
            }
        }

        wrapper.orderByDesc(Order::getCreatedAt);

        Page<Order> orderPage = new Page<>(page, limit);
        Page<Order> result = orderMapper.selectPage(orderPage, wrapper);

        List<OrderVO> voList = new ArrayList<>();
        for (Order order : result.getRecords()) {
            voList.add(convertToVO(order));
        }

        return PageResponse.of(result.getTotal(), voList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateOrderPrice(Long sellerId, Long orderId, UpdateOrderPriceRequest request) {
        Order order = getOrderByIdAndSeller(orderId, sellerId);

        // 只有待付款的订单才能改价
        if (order.getStatus() != 1) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ERROR, "只有待付款的订单才能修改价格");
        }

        order.setTotalAmount(request.getPrice());
        order.setPrice(request.getPrice());
        order.setUpdatedAt(LocalDateTime.now());

        orderMapper.updateById(order);
        log.info("订单改价成功: orderId={}, newPrice={}", orderId, request.getPrice());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void shipOrder(Long sellerId, Long orderId, ShipOrderRequest request) {
        Order order = getOrderByIdAndSeller(orderId, sellerId);

        // 只有已付款的订单才能发货
        if (order.getStatus() != 2) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ERROR, "只有已付款的订单才能发货");
        }

        order.setStatus(3); // 已发货
        order.setExpressCompany(request.getExpressCompany());
        order.setExpressNo(request.getExpressNo());
        order.setShippedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        orderMapper.updateById(order);
        log.info("订单发货成功: orderId={}, expressCompany={}, expressNo={}",
                orderId, request.getExpressCompany(), request.getExpressNo());
    }

    /**
     * 根据ID和商家ID获取订单
     */
    private Order getOrderByIdAndSeller(Long orderId, Long sellerId) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getId, orderId)
                .eq(Order::getSellerId, sellerId);
        Order order = orderMapper.selectOne(wrapper);
        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    /**
     * 将订单实体转换为VO
     */
    private OrderVO convertToVO(Order order) {
        return OrderVO.builder()
                .id(order.getId())
                .orderNo(order.getOrderNo())
                .status(order.getStatus().toString())
                .statusText(OrderVO.getStatusText(order.getStatus()))
                .goodsName(order.getGoodsName())
                .config(order.getGoodsConfig())
                .price(order.getPrice().toString())
                .total(order.getTotalAmount().toString())
                .createdAt(order.getCreatedAt())
                .build();
    }

    /**
     * 将状态字符串转换为状态码
     */
    private Integer convertStatusToCode(String status) {
        if (status == null || status.isEmpty()) {
            return null;
        }
        return switch (status.toUpperCase()) {
            case "UNPAID" -> 1;
            case "UNSHIPPED" -> 2;
            case "COMPLETED" -> 4;
            default -> null;
        };
    }
}
