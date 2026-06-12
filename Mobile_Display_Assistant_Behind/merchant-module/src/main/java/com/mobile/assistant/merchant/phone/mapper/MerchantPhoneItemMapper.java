package com.mobile.assistant.merchant.phone.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mobile.assistant.merchant.phone.entity.MerchantPhoneItem;
import com.mobile.assistant.merchant.phone.vo.PhoneItemDetailVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商家单机货源Mapper接口
 */
@Mapper
public interface MerchantPhoneItemMapper extends BaseMapper<MerchantPhoneItem> {

    /**
     * 根据itemId联表查询聚合详情（Item + SKU + SPU 三层JOIN）
     */
    PhoneItemDetailVO selectDetailById(@Param("itemId") Long itemId);

    /**
     * 按商家+状态联表查询聚合列表（原生 LIMIT/OFFSET 分页）
     */
    List<PhoneItemDetailVO> selectListBySeller(@Param("sellerId") Long sellerId,
                                               @Param("status") Integer status,
                                               @Param("offset") int offset,
                                               @Param("limit") int limit);

    /**
     * 按商家+状态统计总数
     */
    int countBySeller(@Param("sellerId") Long sellerId,
                      @Param("status") Integer status);

    /**
     * 按商家+关键字+状态联表搜索（LEFT JOIN，支持品牌/型号/颜色模糊匹配）
     */
    List<PhoneItemDetailVO> searchBySeller(@Param("sellerId") Long sellerId,
                                           @Param("keyword") String keyword,
                                           @Param("status") Integer status,
                                           @Param("offset") int offset,
                                           @Param("limit") int limit);

    /**
     * 按商家+关键字+状态统计匹配总数
     */
    int countBySearch(@Param("sellerId") Long sellerId,
                      @Param("keyword") String keyword,
                      @Param("status") Integer status);
}
