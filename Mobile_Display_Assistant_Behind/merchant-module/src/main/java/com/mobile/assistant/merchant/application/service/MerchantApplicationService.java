package com.mobile.assistant.merchant.application.service;

import com.mobile.assistant.merchant.application.dto.MerchantApplyRequest;
import com.mobile.assistant.merchant.application.vo.ApplicationStatusVO;

/**
 * 商家入驻服务接口
 */
public interface MerchantApplicationService {

    /**
     * 提交商家入驻申请
     *
     * @param userId  用户ID
     * @param request 申请请求
     */
    void applyMerchant(Long userId, MerchantApplyRequest request);

    /**
     * 查询商家入驻申请状态
     *
     * @param userId 用户ID
     * @return 申请状态
     */
    ApplicationStatusVO getApplyStatus(Long userId);
}
