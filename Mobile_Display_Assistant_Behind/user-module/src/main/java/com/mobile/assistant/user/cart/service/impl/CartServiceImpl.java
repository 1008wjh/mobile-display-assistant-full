package com.mobile.assistant.user.cart.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mobile.assistant.common.cart.dto.CartItemVO;
import com.mobile.assistant.common.cart.dto.ListingVO;
import com.mobile.assistant.common.cart.dto.PhoneVO;
import com.mobile.assistant.user.cart.dto.CartCountVO;
import com.mobile.assistant.common.cart.entity.ShoppingCart;
import com.mobile.assistant.user.cart.dto.AddCartRequest;
import com.mobile.assistant.user.cart.mapper.ShoppingCartMapper;
import com.mobile.assistant.user.cart.service.CartService;
import com.mobile.assistant.phone.entity.MerchantPhoneItem;
import com.mobile.assistant.phone.mapper.MerchantPhoneItemMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final ShoppingCartMapper cartMapper;
    private final MerchantPhoneItemMapper merchantPhoneItemMapper;

    @Override
    @Transactional
    public ShoppingCart addToCart(Long userId, AddCartRequest request) {
        MerchantPhoneItem item = merchantPhoneItemMapper.selectById(request.getListingId());
        if (item == null || item.getStatus() != 1 || item.getIsDeleted() == 1) {
            throw new RuntimeException("商品不存在或已下架");
        }

        LambdaQueryWrapper<ShoppingCart> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShoppingCart::getUserId, userId)
               .eq(ShoppingCart::getListingId, request.getListingId());
        ShoppingCart existCart = cartMapper.selectOne(wrapper);

        if (existCart != null) {
            return existCart;
        }

        ShoppingCart cart = new ShoppingCart();
        cart.setUserId(userId);
        cart.setListingId(request.getListingId());
        cart.setQuantity(request.getQuantity());
        cart.setSelected(true);
        cart.setCreatedAt(java.time.LocalDateTime.now());
        cart.setUpdatedAt(java.time.LocalDateTime.now());
        try {
            cartMapper.insert(cart);
        } catch (DuplicateKeyException e) {
            return cartMapper.selectOne(wrapper);
        }
        return cart;
    }

    @Override
    public List<CartItemVO> getCartList(Long userId) {
        LambdaQueryWrapper<ShoppingCart> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShoppingCart::getUserId, userId)
               .orderByDesc(ShoppingCart::getCreatedAt);
        List<ShoppingCart> carts = cartMapper.selectList(wrapper);

        List<CartItemVO> result = new ArrayList<>();
        for (ShoppingCart cart : carts) {
            CartItemVO vo = convertToVO(cart);
            if (vo != null) {
                result.add(vo);
            }
        }
        return result;
    }

    @Override
    @Transactional
    public void updateQuantity(Long userId, Long cartId, Integer quantity) {
        ShoppingCart cart = cartMapper.selectById(cartId);
        if (cart == null || !cart.getUserId().equals(userId)) {
            throw new RuntimeException("购物车项不存在");
        }
        cart.setQuantity(quantity);
        cart.setUpdatedAt(java.time.LocalDateTime.now());
        cartMapper.updateById(cart);
    }

    @Override
    @Transactional
    public void removeFromCart(Long userId, Long cartId) {
        ShoppingCart cart = cartMapper.selectById(cartId);
        if (cart == null || !cart.getUserId().equals(userId)) {
            throw new RuntimeException("购物车项不存在");
        }
        cartMapper.deleteById(cartId);
    }

    @Override
    @Transactional
    public void clearCart(Long userId) {
        LambdaQueryWrapper<ShoppingCart> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShoppingCart::getUserId, userId);
        cartMapper.delete(wrapper);
    }

    @Override
    public CartCountVO getCartCount(Long userId) {
        LambdaQueryWrapper<ShoppingCart> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShoppingCart::getUserId, userId);
        List<ShoppingCart> carts = cartMapper.selectList(wrapper);

        CartCountVO vo = new CartCountVO();
        int total = carts.size();
        int selected = 0;
        BigDecimal price = BigDecimal.ZERO;

        for (ShoppingCart cart : carts) {
            if (Boolean.TRUE.equals(cart.getSelected())) {
                selected += 1;
                MerchantPhoneItem item = merchantPhoneItemMapper.selectById(cart.getListingId());
                if (item != null && item.getStatus() == 1) {
                    price = price.add(item.getPrice().multiply(new BigDecimal(cart.getQuantity())));
                }
            }
        }

        vo.setTotalCount(total);
        vo.setSelectedCount(selected);
        vo.setTotalPrice(price);
        return vo;
    }

    @Override
    @Transactional
    public void updateSelected(Long userId, Long cartId, Boolean selected) {
        ShoppingCart cart = cartMapper.selectById(cartId);
        if (cart != null && cart.getUserId().equals(userId)) {
            cart.setSelected(selected);
            cart.setUpdatedAt(java.time.LocalDateTime.now());
            cartMapper.updateById(cart);
        }
    }

    @Override
    @Transactional
    public void batchUpdateSelected(Long userId, List<Long> cartIds, Boolean selected) {
        for (Long cartId : cartIds) {
            updateSelected(userId, cartId, selected);
        }
    }

    private CartItemVO convertToVO(ShoppingCart cart) {
        MerchantPhoneItemMapper.PhoneItemDetailWithUserVO detail =
                merchantPhoneItemMapper.selectItemDetailWithUser(cart.getListingId());
        if (detail == null) {
            return null;
        }

        CartItemVO vo = new CartItemVO();
        vo.setId(cart.getId());
        vo.setListingId(cart.getListingId());
        vo.setQuantity(cart.getQuantity());
        vo.setSelected(cart.getSelected());

        ListingVO listingVO = new ListingVO();
        listingVO.setId(detail.getId());
        listingVO.setPrice(detail.getPrice());
        listingVO.setImages(detail.getImages());
        listingVO.setContactPhone(detail.getContactPhone());
        listingVO.setConditionDesc(detail.getConditionDesc());

        PhoneVO phoneVO = new PhoneVO();
        phoneVO.setId(detail.getSpuId());
        phoneVO.setName(detail.getBrand() + " " + detail.getModel());
        phoneVO.setBrand(detail.getBrand());
        listingVO.setPhone(phoneVO);

        vo.setListing(listingVO);
        vo.setSubtotal(detail.getPrice().multiply(new BigDecimal(cart.getQuantity())));

        return vo;
    }
}
