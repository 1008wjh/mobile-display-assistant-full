package com.mobile.assistant.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mobile.assistant.user.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    @Select("SELECT * FROM users WHERE phone = #{phone} LIMIT 1")
    User selectByPhone(String phone);

    @Select("SELECT * FROM users WHERE openid = #{openid} LIMIT 1")
    User selectByOpenid(String openid);

    @Select("<script>" +
            "SELECT u.id, " +
            "COALESCE(NULLIF(s.shop_name, ''), u.nickname) AS nickname, " +
            "COALESCE(NULLIF(s.logo, ''), u.avatar) AS avatar, " +
            "u.bio " +
            "FROM users u " +
            "LEFT JOIN shops s ON s.user_id = u.id " +
            "WHERE u.role = 'merchant' AND u.status = 1 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            "AND (u.nickname LIKE CONCAT('%', #{keyword}, '%') OR s.shop_name LIKE CONCAT('%', #{keyword}, '%')) " +
            "</if>" +
            "ORDER BY u.nickname ASC " +
            "LIMIT #{limit}" +
            "</script>")
    List<MerchantSearchResult> searchMerchants(@Param("keyword") String keyword, @Param("limit") int limit);

    @Select("SELECT u.id AS merchantId, " +
            "COALESCE(NULLIF(s.shop_name, ''), NULLIF(ma.shop_name, ''), u.nickname) AS shopName, " +
            "COALESCE(NULLIF(s.shop_name, ''), u.nickname) AS merchantName, " +
            "COALESCE(NULLIF(s.logo, ''), u.avatar) AS merchantAvatar, " +
            "COALESCE(NULLIF(s.logo, ''), u.avatar) AS logo, " +
            "COALESCE(NULLIF(s.contact_name, ''), u.nickname) AS contactName, " +
            "COALESCE(NULLIF(s.phone, ''), NULLIF(ma.contact_phone, ''), u.phone) AS phone, " +
            "s.open_time AS openTime, s.close_time AS closeTime, s.address, u.bio, " +
            "(SELECT COUNT(*) FROM merchant_offer o WHERE o.seller_id = u.id AND o.status = 1 AND o.is_deleted = 0) AS goodsCount " +
            "FROM users u " +
            "LEFT JOIN shops s ON s.user_id = u.id " +
            "LEFT JOIN (SELECT user_id, MAX(id) AS id FROM merchant_applications WHERE status = 2 GROUP BY user_id) latest_ma ON latest_ma.user_id = u.id " +
            "LEFT JOIN merchant_applications ma ON ma.id = latest_ma.id " +
            "WHERE u.id = #{merchantId} AND u.role = 'merchant' AND u.status = 1 " +
            "LIMIT 1")
    MerchantShopProfile selectMerchantShopProfile(@Param("merchantId") Long merchantId);

    @lombok.Data
    class MerchantSearchResult {
        private Long id;
        private String nickname;
        private String avatar;
        private String bio;
    }

    @lombok.Data
    class MerchantShopProfile {
        private Long merchantId;
        private String shopName;
        private String merchantName;
        private String merchantAvatar;
        private String logo;
        private String contactName;
        private String phone;
        private String openTime;
        private String closeTime;
        private String address;
        private String bio;
        private Long goodsCount;
    }
}
