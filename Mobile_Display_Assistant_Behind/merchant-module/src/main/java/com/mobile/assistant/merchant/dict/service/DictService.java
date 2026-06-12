package com.mobile.assistant.merchant.dict.service;

import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.merchant.dict.dto.CreateSpuRequest;
import com.mobile.assistant.merchant.dict.dto.ResubmitSpuRequest;
import com.mobile.assistant.merchant.dict.vo.BrandTreeItemVO;
import com.mobile.assistant.merchant.dict.vo.CategoryAttributeVO;
import com.mobile.assistant.merchant.dict.vo.CategorySimpleVO;
import com.mobile.assistant.merchant.dict.vo.MerchantSpuAuditItemVO;
import com.mobile.assistant.merchant.dict.vo.SpuSearchResultVO;

import java.util.List;

/**
 * 数据字典服务接口
 */
public interface DictService {

    /**
     * 获取品牌型号树（可按类目ID过滤）
     *
     * @param categoryId 类目ID，null则返回全部
     * @return 品牌型号树列表
     */
    List<BrandTreeItemVO> getBrandTree(Long categoryId);

    // --- 新增/修改开始 ---
    /**
     * 获取所有启用的商品类目列表
     */
    List<CategorySimpleVO> getCategoryList();

    /**
     * 获取指定类目下的属性配置列表（用于前端动态渲染表单）
     */
    List<CategoryAttributeVO> getCategoryAttributes(Long categoryId);
    // --- 新增/修改结束 ---

    /**
     * 按关键词搜索 SPU（品牌或型号）
     */
    List<SpuSearchResultVO> searchSpu(String keyword);

    /**
     * 商家提交/创建标准机型。若同类目品牌型号已存在，直接返回已有SPU。
     */
    SpuSearchResultVO createSpu(CreateSpuRequest request);

    /**
     * 商家端：分页查询自己提交的 SPU 审核记录
     *
     * @param status 0=待审核 1=已通过 2=已驳回，null=全部
     */
    PageResponse<MerchantSpuAuditItemVO> listMySpuSubmissions(Integer status, String keyword, int page, int limit);

    /**
     * 商家端：查询自己提交的某条 SPU 详情
     */
    MerchantSpuAuditItemVO getMySpuSubmission(Long id);

    /**
     * 商家端：重新提交被驳回的 SPU（带可选更新）
     */
    void resubmitSpu(Long id, ResubmitSpuRequest request);
}
