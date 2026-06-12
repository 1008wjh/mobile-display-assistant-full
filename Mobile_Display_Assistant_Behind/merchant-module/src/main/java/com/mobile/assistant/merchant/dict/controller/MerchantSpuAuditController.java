package com.mobile.assistant.merchant.dict.controller;

import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.merchant.dict.dto.CreateSpuRequest;
import com.mobile.assistant.merchant.dict.dto.ResubmitSpuRequest;
import com.mobile.assistant.merchant.dict.service.DictService;
import com.mobile.assistant.merchant.dict.vo.MerchantSpuAuditItemVO;
import com.mobile.assistant.merchant.dict.vo.SpuSearchResultVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 商家端 - 新机型提交与审核记录
 *
 * <p>放在 /v1/merchant/ 命名空间下，区别于公开的 /v1/dict/。
 * 这里需要走认证拦截器读取当前用户ID，作为 createdBy 记录提交人。</p>
 */
@RestController
@RequestMapping("/v1/merchant/spu")
@RequiredArgsConstructor
public class MerchantSpuAuditController {

    private final DictService dictService;

    /**
     * 商家提交新标准机型。若同类目品牌型号已存在，返回已有SPU。
     */
    @PostMapping
    public Result<SpuSearchResultVO> createSpu(@Valid @RequestBody CreateSpuRequest request) {
        return Result.success(dictService.createSpu(request), "机型已保存，可用于发布");
    }

    /**
     * 商家端：分页查询自己提交的新机型审核记录
     *
     * @param status 0=待审核 1=已通过 2=已驳回，不传则查全部
     */
    @GetMapping("/audit")
    public Result<PageResponse<MerchantSpuAuditItemVO>> listMySpuSubmissions(
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        return Result.success(dictService.listMySpuSubmissions(status, keyword, page, limit));
    }

    /**
     * 商家端：查询自己提交的某条新机型详情
     */
    @GetMapping("/audit/{id}")
    public Result<MerchantSpuAuditItemVO> getMySpuSubmission(@PathVariable Long id) {
        return Result.success(dictService.getMySpuSubmission(id));
    }

    /**
     * 商家端：重新提交被驳回的新机型
     */
    @PostMapping("/audit/{id}/resubmit")
    public Result<Void> resubmitSpu(@PathVariable Long id,
                                    @RequestBody(required = false) ResubmitSpuRequest request) {
        dictService.resubmitSpu(id, request);
        return Result.success(null, "已重新提交审核");
    }
}
