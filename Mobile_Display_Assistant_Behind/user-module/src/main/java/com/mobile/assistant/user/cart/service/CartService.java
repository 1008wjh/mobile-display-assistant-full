package com.mobile.assistant.user.cart.service;

import com.mobile.assistant.user.cart.dto.CartCountVO;
import com.mobile.assistant.common.cart.dto.CartItemVO;
import com.mobile.assistant.user.cart.dto.AddCartRequest;
import com.mobile.assistant.common.cart.entity.ShoppingCart;

import java.util.List;

public interface CartService {
    
    /**
     * 添加商品到购物车
     */
    ShoppingCart addToCart(Long userId, AddCartRequest request);
    
    /**
     * 获取购物车列表
     */
    List<CartItemVO> getCartList(Long userId);
    
    /**
     * 修改商品数量
     */
    void updateQuantity(Long userId, Long cartId, Integer quantity);
    
    /**
     * 删除购物车商品
     */
    void removeFromCart(Long userId, Long cartId);
    
    /**
     * 清空购物车
     */
    void clearCart(Long userId);
    
    /**
     * 获取购物车统计
     */
    CartCountVO getCartCount(Long userId);
    
    /**
     * 修改选中状态
     */
    void updateSelected(Long userId, Long cartId, Boolean selected);
    
    /**
     * 批量修改选中状态
     */
    void batchUpdateSelected(Long userId, List<Long> cartIds, Boolean selected);
}
