package com.mobile.assistant.phone.service;

import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.phone.vo.MerchantPhoneDetailVO;
import com.mobile.assistant.phone.vo.PhoneDetailVO;
import com.mobile.assistant.phone.vo.PhoneSimpleVO;

import java.util.List;

/**
 * 手机服务接口
 */
public interface PhoneService {

    /**
     * 手机列表（分页、筛选）
     */
    PageResponse<PhoneSimpleVO> getPhoneList(int page, int limit, String brand, String keyword, String sortBy, String sortOrder);

    /**
     * 手机详情
     */
    PhoneDetailVO getPhoneDetail(Long id);

    /**
     * 搜索手机型号（免鉴权）
     */
    List<PhoneSimpleVO> searchPhones(String keyword, int limit);

    /**
     * 搜索 SPU（分页，返回首页瀑布流卡片格式）
     */
    PageResponse<PhoneSimpleVO> searchSpu(String keyword, int page, int pageSize);

    /**
     * 货源详情（单个商家的商品）
     */
    MerchantPhoneDetailVO getMerchantPhoneDetail(Long id, Long userId);
}
