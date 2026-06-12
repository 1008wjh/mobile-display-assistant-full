package com.mobile.assistant.admin.merchant.service;

import com.mobile.assistant.common.pagination.PageResponse;

import java.util.List;
import java.util.Map;

public interface MerchantApplicationService {
    /**
     * 获取申请列表
     * @param type 申请类型：initial=入驻申请 info_update=信息修改，null=全部
     * @param status 审核状态：1=待审核 2=已通过 3=已拒绝，null=全部
     */
    PageResponse<Map<String, Object>> list(String type, Integer status, int page, int limit);
    Map<String, Object> detail(Long id);
    void approve(Long id);
    void reject(Long id, String reason);
    void batchApprove(List<Long> ids);
}
