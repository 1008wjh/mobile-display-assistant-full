package com.mobile.assistant.merchant.dict.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 类目属性配置VO — 返回给前端用于动态渲染表单
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryAttributeVO {

    /** 属性标识(英文key) */
    private String attrKey;

    /** 属性显示名称 */
    private String attrName;

    /** 输入类型: text / number / picker */
    private String inputType;

    /** picker类型的可选值列表 */
    private List<String> options;

    /** 1=SKU维度属性 0=Item补充属性 */
    private Integer isSkuAttr;

    /** 是否必填 */
    private Boolean isRequired;

    /** 表单渲染排序 */
    private Integer sortOrder;

    /** 单位后缀 */
    private String unit;

    /** 输入提示文本 */
    private String placeholder;
}
