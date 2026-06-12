package com.mobile.assistant.common.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 统一响应状态码枚举
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    // 成功
    SUCCESS(200, "操作成功"),

    // 客户端错误 4xx
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或Token已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不允许"),

    // 服务端错误 5xx
    INTERNAL_ERROR(500, "服务器内部错误"),
    SERVICE_UNAVAILABLE(503, "服务暂不可用"),

    // 业务错误码 1xxx - 认证相关
    SMS_SEND_FAILED(1001, "短信发送失败"),
    SMS_CODE_EXPIRED(1002, "验证码已过期"),
    SMS_CODE_ERROR(1003, "验证码错误"),
    PHONE_FORMAT_ERROR(1004, "手机号格式错误"),
    LOGIN_FAILED(1005, "登录失败"),
    TOKEN_INVALID(1006, "Token无效"),
    TOKEN_EXPIRED(1007, "Token已过期"),
    USER_DISABLED(1008, "账号已被禁用"),
    ADMIN_LOCKED(1009, "账号已被锁定，请30分钟后再试"),
    CANNOT_OPERATE_SELF(1010, "不能对自己进行此操作"),

    // 业务错误码 2xxx - 用户相关
    USER_NOT_FOUND(2001, "用户不存在"),
    USER_ALREADY_EXISTS(2002, "用户已存在"),
    NICKNAME_TOO_LONG(2003, "昵称长度不能超过50个字符"),

    // 业务错误码 3xxx - 商家相关
    MERCHANT_NOT_APPROVED(3001, "商家未审核通过"),
    MERCHANT_APPLICATION_EXISTS(3002, "已有待审核的入驻申请"),
    MERCHANT_APPLICATION_NOT_FOUND(3003, "入驻申请不存在"),
    SHOP_NAME_TOO_SHORT(3004, "店铺名称至少2个字符"),
    SHOP_NAME_TOO_LONG(3005, "店铺名称不能超过50个字符"),

    // 业务错误码 4xxx - 商品相关
    PHONE_NOT_FOUND(4001, "商品不存在"),
    PHONE_NOT_EDITABLE(4002, "当前状态不可编辑"),
    PHONE_NOT_DELETABLE(4003, "只有已下架的商品才能删除"),
    PHONE_NOT_RESUBMITTABLE(4004, "只有已拒绝的商品才能重新提交"),
    PHONE_NOT_OFFLINABLE(4005, "只有已上架的商品才能下架"),
    PHONE_NOT_REPUBLISHABLE(4006, "只有已下架的商品才能重新上架"),
    PHONE_IMAGES_REQUIRED(4007, "至少需要上传一张商品图片"),
    PHONE_IMAGES_TOO_MANY(4008, "商品图片最多6张"),

    // 业务错误码 5xxx - 订单相关
    ORDER_NOT_FOUND(5001, "订单不存在"),
    ORDER_STATUS_ERROR(5002, "订单状态不允许此操作"),
    ORDER_PRICE_ERROR(5003, "订单价格必须大于0"),

    // 业务错误码 6xxx - 会话相关
    CONVERSATION_NOT_FOUND(6001, "会话不存在"),
    MESSAGE_CONTENT_EMPTY(6002, "消息内容不能为空");

    /**
     * 状态码
     */
    private final Integer code;

    /**
     * 提示信息
     */
    private final String message;
}
