package com.mobile.assistant.merchant.dict.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 标准品型号VO（通用，不再绑定手机特有字段）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhoneModelVO {

    /** SPU ID */
    private Long spuId;

    /** 型号名称 */
    private String name;

    /** 关联类目ID */
    private Long categoryId;

    /** 官方指导价 */
    private java.math.BigDecimal officialPrice;

    /** 官方/标准展示图(JSON数组) */
    private String officialImages;

    /** 认证状态：0=待认证 1=已认证 2=驳回 */
    private Integer verificationStatus;
}
