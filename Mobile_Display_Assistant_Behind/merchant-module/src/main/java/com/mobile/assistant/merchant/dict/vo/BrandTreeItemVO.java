package com.mobile.assistant.merchant.dict.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 品牌型号树节点VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BrandTreeItemVO {

    /**
     * 品牌名称
     */
    private String brand;

    /**
     * 型号列表
     */
    private List<PhoneModelVO> models;
}
