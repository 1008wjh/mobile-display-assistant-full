package com.mobile.assistant.common.im.util;

public class AccountUtils {

    /**
     * 从IM账号中提取真实用户ID
     * 格式: user_12345 或 merchant_67890
     */
    public static Long extractUserId(String account) {
        if (account == null || account.isEmpty()) {
            return null;
        }

        if (account.startsWith("user_")) {
            return Long.parseLong(account.substring(5));
        } else if (account.startsWith("merchant_")) {
            return Long.parseLong(account.substring(9));
        }

        // 纯数字账号直接返回
        try {
            return Long.parseLong(account);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 判断是否为商家账号
     */
    public static boolean isMerchantAccount(String account) {
        return account != null && account.startsWith("merchant_");
    }

    /**
     * 判断是否为用户账号
     */
    public static boolean isUserAccount(String account) {
        return account != null && account.startsWith("user_");
    }

    /**
     * 构建IM账号
     */
    public static String buildAccount(Long userId, boolean isMerchant) {
        return isMerchant ? "merchant_" + userId : "user_" + userId;
    }
}
