package com.mobile.assistant.merchant.phone.dto;

import com.mobile.assistant.common.pagination.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品查询请求DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PhoneQueryRequest extends PageRequest {

    /**
     * 商品状态筛选: 1=已上架, 2=已下架, 4=待审核, 5=已拒绝
     */
    private Integer status;

    /**
     * 搜索关键字（模糊匹配品牌、型号、颜色）
     */
    private String keyword;
}
