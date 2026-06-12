package com.mobile.assistant.phone.service;

import com.mobile.assistant.phone.vo.HomeZoneVO;
import com.mobile.assistant.phone.vo.PhoneSimpleVO;
import com.mobile.assistant.phone.vo.SpuDetailVO;

import java.util.List;

/**
 * 首页 + SPU 详情服务
 */
public interface HomeService {

    /**
     * 获取首页按类目分组的 SPU 列表（每个 SPU 带最低报价）
     */
    List<HomeZoneVO> getHomeZones();

    /**
     * 获取某个类目的 SPU 列表（分页）
     */
    List<PhoneSimpleVO> getSpuListByCategory(Long categoryId, int page, int pageSize);

    /**
     * 获取 SPU 详情（含按价格排序的商家报价列表）
     */
    SpuDetailVO getSpuDetail(Long spuId);
}
