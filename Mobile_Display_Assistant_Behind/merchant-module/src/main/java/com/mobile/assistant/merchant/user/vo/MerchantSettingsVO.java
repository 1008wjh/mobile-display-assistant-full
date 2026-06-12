package com.mobile.assistant.merchant.user.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商家设置信息VO（回显到设置页面）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantSettingsVO {

    /** 用户ID */
    private Long id;

    /** 昵称 */
    private String nickname;

    /** 手机号 */
    private String phone;

    /** 头像 */
    private String avatar;

    /** 默认联系电话 */
    private String defaultContactPhone;

    /** 实拍图自动加水印 */
    private Boolean isWatermarkOn;

    /** 新消息通知 */
    private Boolean isNotificationOn;

    /** 是否已绑定微信（用于「解绑微信」入口显隐） */
    private Boolean isWechatBound;
}
