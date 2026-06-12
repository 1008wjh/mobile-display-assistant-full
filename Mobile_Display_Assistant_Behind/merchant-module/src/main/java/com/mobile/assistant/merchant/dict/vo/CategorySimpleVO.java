package com.mobile.assistant.merchant.dict.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 类目列表项VO（简化版，用于类目选择器）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategorySimpleVO {

    /** 类目ID */
    private Long id;

    /** 类目名称 */
    private String name;

    /** 类目图标URL */
    private String icon;
}
