package com.mobile.assistant.user.mapper;

import lombok.Data;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 店铺Logo查询Mapper（仅用于会话列表查询商家logo）
 */
@Mapper
public interface ShopLogoMapper {

    @Select("<script>" +
            "SELECT user_id AS userId, logo, shop_name AS shopName FROM shops WHERE user_id IN " +
            "<foreach collection='userIds' item='userId' open='(' separator=',' close=')'>" +
            "#{userId}" +
            "</foreach>" +
            "</script>")
    List<ShopLogo> selectLogosByUserIds(@Param("userIds") List<Long> userIds);

    @Data
    class ShopLogo {
        private Long userId;
        private String logo;
        private String shopName;
    }
}
