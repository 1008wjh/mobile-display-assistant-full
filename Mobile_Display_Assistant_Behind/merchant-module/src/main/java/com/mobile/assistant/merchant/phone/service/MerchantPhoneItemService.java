package com.mobile.assistant.merchant.phone.service;

import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.merchant.phone.dto.PhoneQueryRequest;
import com.mobile.assistant.merchant.phone.dto.PublishItemRequest;
import com.mobile.assistant.merchant.phone.vo.PhoneItemDetailVO;

import java.util.List;

/**
 * 商家单机货源服务接口
 */
public interface MerchantPhoneItemService {

    /**
     * 获取商家单机货源列表（分页 + 状态筛选）
     */
    PageResponse<PhoneItemDetailVO> getItemList(Long sellerId, PhoneQueryRequest request);

    /**
     * 发布新单机货源
     *
     * @return 新货源ID
     */
    Long publishItem(Long sellerId, PublishItemRequest request);

    /**
     * 批量发布多个规格货源
     */
    List<Long> publishItems(Long sellerId, List<PublishItemRequest> requests);

    /**
     * 编辑单机货源
     */
    void updateItem(Long sellerId, Long itemId, PublishItemRequest request);

    /**
     * 删除单机货源（软删除）
     */
    void deleteItem(Long sellerId, Long itemId);

    /**
     * 查询单机货源聚合详情（Item + SKU + SPU 三层数据）
     */
    PhoneItemDetailVO getDetail(Long id);

    /**
     * 下架商品
     */
    void offlineItem(Long sellerId, Long itemId);

    /**
     * 重新提交审核
     */
    void resubmitItem(Long sellerId, Long itemId);

    /**
     * 重新上架（需重新审核）
     */
    void republishItem(Long sellerId, Long itemId);
}
