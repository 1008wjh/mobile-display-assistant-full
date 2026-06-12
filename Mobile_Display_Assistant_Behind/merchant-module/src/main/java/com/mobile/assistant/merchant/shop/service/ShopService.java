package com.mobile.assistant.merchant.shop.service;

import com.mobile.assistant.merchant.shop.dto.UpdateShopRequest;
import com.mobile.assistant.merchant.shop.vo.ShopInfoVO;

/**
 * 店铺服务接口
 */
public interface ShopService {

    /**
     * 获取店铺信息
     *
     * @param merchantId 商家用户ID
     * @return 店铺信息
     */
    ShopInfoVO getShopInfo(Long merchantId);

    /**
     * 提交店铺信息修改审核
     *
     * @param merchantId 商家用户ID
     * @param request 更新请求
     */
    void submitShopInfoUpdate(Long merchantId, UpdateShopRequest request);

    /**
     * 上传店铺Logo
     *
     * @param merchantId 商家用户ID
     * @param fileUrl Logo文件URL
     * @return Logo访问URL
     */
    String uploadLogo(Long merchantId, String fileUrl);
}
