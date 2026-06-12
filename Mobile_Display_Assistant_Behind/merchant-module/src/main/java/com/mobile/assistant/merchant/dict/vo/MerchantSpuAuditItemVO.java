package com.mobile.assistant.merchant.dict.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商家新机型提交记录（商家端机型审核列表 / 详情）
 */
@Data
public class MerchantSpuAuditItemVO {

    private Long id;
    private String brand;
    private String model;
    private String name;
    private Long categoryId;
    private String categoryName;
    private BigDecimal officialPrice;
    /** 首张图，方便列表展示 */
    private String coverImage;
    /** 完整图片JSON字符串 */
    private String officialImages;

    /** 0=待审核 1=已通过 2=已驳回 */
    private Integer verificationStatus;

    /** 驳回原因（仅驳回状态有值，从 audit_logs 取最新一条 SPU_REJECT 记录） */
    private String rejectReason;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime submittedAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime updatedAt;
}
