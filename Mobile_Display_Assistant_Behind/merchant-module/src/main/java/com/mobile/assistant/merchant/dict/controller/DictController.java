package com.mobile.assistant.merchant.dict.controller;

import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.merchant.dict.service.DictService;
import com.mobile.assistant.merchant.dict.vo.BrandTreeItemVO;
import com.mobile.assistant.merchant.dict.vo.CategoryAttributeVO;
import com.mobile.assistant.merchant.dict.vo.CategorySimpleVO;
import com.mobile.assistant.merchant.dict.vo.SpuSearchResultVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数据字典控制器
 */
@RestController
@RequestMapping("/v1/dict")
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    /**
     * 获取品牌型号树（可按类目ID过滤）
     */
    @GetMapping("/brands")
    public Result<List<BrandTreeItemVO>> getBrandTree(
            @RequestParam(required = false) Long categoryId) {
        List<BrandTreeItemVO> brandTree = dictService.getBrandTree(categoryId);
        return Result.success(brandTree, "查询成功");
    }

    // --- 新增/修改开始 ---
    /**
     * 获取所有启用的商品类目列表
     */
    @GetMapping("/categories")
    public Result<List<CategorySimpleVO>> getCategoryList() {
        List<CategorySimpleVO> categories = dictService.getCategoryList();
        return Result.success(categories, "查询成功");
    }

    /**
     * 获取指定类目下的属性配置（用于前端动态渲染表单）
     */
    @GetMapping("/categories/{categoryId}/attributes")
    public Result<List<CategoryAttributeVO>> getCategoryAttributes(@PathVariable Long categoryId) {
        List<CategoryAttributeVO> attributes = dictService.getCategoryAttributes(categoryId);
        return Result.success(attributes, "查询成功");
    }
    // --- 新增/修改结束 ---

    /**
     * 按关键词搜索 SPU（品牌或型号）
     */
    @GetMapping("/spu/search")
    public Result<List<SpuSearchResultVO>> searchSpu(@RequestParam String keyword) {
        return Result.success(dictService.searchSpu(keyword));
    }
}
