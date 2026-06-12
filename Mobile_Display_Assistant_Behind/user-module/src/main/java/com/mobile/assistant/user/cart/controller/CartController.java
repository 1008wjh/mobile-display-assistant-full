package com.mobile.assistant.user.cart.controller;

import com.mobile.assistant.user.cart.dto.CartCountVO;
import com.mobile.assistant.common.cart.dto.CartItemVO;
import com.mobile.assistant.common.cart.entity.ShoppingCart;
import com.mobile.assistant.common.util.JwtUtil;
import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.user.cart.dto.AddCartRequest;
import com.mobile.assistant.user.cart.dto.UpdateCartRequest;
import com.mobile.assistant.user.cart.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/user/cart")
@RequiredArgsConstructor
public class CartController {
    
    private final CartService cartService;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    private Long extractUserId(String auth) {
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new RuntimeException("未登录");
        }
        String token = auth.substring(7);
        Long userId = jwtUtil.getUserIdFromToken(token);
        if (userId == null) {
            throw new RuntimeException("无效的token");
        }
        return userId;
    }
    
    @PostMapping
    public Result<ShoppingCart> addToCart(
            @RequestBody @Valid AddCartRequest request,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        try {
            Long userId = extractUserId(auth);
            ShoppingCart cart = cartService.addToCart(userId, request);
            return Result.success(cart);
        } catch (Exception e) {
            log.error("添加购物车失败", e);
            return Result.error(400, e.getMessage());
        }
    }
    
    @GetMapping
    public Result<List<CartItemVO>> getCartList(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        try {
            Long userId = extractUserId(auth);
            List<CartItemVO> list = cartService.getCartList(userId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("获取购物车列表失败", e);
            return Result.error(500, "获取失败");
        }
    }
    
    @PutMapping("/{id}")
    public Result<Void> updateQuantity(
            @PathVariable Long id,
            @RequestBody @Valid UpdateCartRequest request,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        try {
            Long userId = extractUserId(auth);
            cartService.updateQuantity(userId, id, request.getQuantity());
            return Result.success(null);
        } catch (Exception e) {
            log.error("修改购物车数量失败", e);
            return Result.error(400, e.getMessage());
        }
    }
    
    @DeleteMapping("/{id}")
    public Result<Void> removeFromCart(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        try {
            Long userId = extractUserId(auth);
            cartService.removeFromCart(userId, id);
            return Result.success(null);
        } catch (Exception e) {
            log.error("删除购物车商品失败", e);
            return Result.error(400, e.getMessage());
        }
    }
    
    @DeleteMapping
    public Result<Void> clearCart(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        try {
            Long userId = extractUserId(auth);
            cartService.clearCart(userId);
            return Result.success(null);
        } catch (Exception e) {
            log.error("清空购物车失败", e);
            return Result.error(500, "清空失败");
        }
    }
    
    @GetMapping("/count")
    public Result<CartCountVO> getCartCount(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        try {
            Long userId = extractUserId(auth);
            CartCountVO count = cartService.getCartCount(userId);
            return Result.success(count);
        } catch (Exception e) {
            log.error("获取购物车数量失败", e);
            return Result.error(500, "获取失败");
        }
    }
    
    @PutMapping("/{id}/selected")
    public Result<Void> updateSelected(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        try {
            Long userId = extractUserId(auth);
            Boolean selected = body.get("selected");
            cartService.updateSelected(userId, id, selected);
            return Result.success(null);
        } catch (Exception e) {
            log.error("修改选中状态失败", e);
            return Result.error(400, e.getMessage());
        }
    }
    
    @PutMapping("/selected")
    public Result<Void> batchUpdateSelected(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        try {
            Long userId = extractUserId(auth);
            @SuppressWarnings("unchecked")
            List<Long> cartIds = (List<Long>) body.get("cartIds");
            Boolean selected = (Boolean) body.get("selected");
            cartService.batchUpdateSelected(userId, cartIds, selected);
            return Result.success(null);
        } catch (Exception e) {
            log.error("批量修改选中状态失败", e);
            return Result.error(400, e.getMessage());
        }
    }
}
