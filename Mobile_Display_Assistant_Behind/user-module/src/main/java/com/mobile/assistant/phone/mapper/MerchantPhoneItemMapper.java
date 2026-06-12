package com.mobile.assistant.phone.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mobile.assistant.phone.entity.MerchantPhoneItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface MerchantPhoneItemMapper extends BaseMapper<MerchantPhoneItem> {

    @Select("<script>" +
            "SELECT mpi.id, " +
            "CONCAT(s.brand, ' ', s.model) AS name, " +
            "s.brand AS brand, " +
            "mpi.price, mpi.images, mpi.sku_specs AS skuSpecs, " +
            "mpi.condition_level AS conditionLevel, " +
            "mpi.stock, mpi.views, mpi.collections, u.nickname AS merchantName " +
            "FROM merchant_offer mpi " +
            "INNER JOIN product_spu s ON mpi.spu_id = s.id " +
            "LEFT JOIN users u ON mpi.seller_id = u.id " +
            "WHERE mpi.status = 1 AND mpi.is_deleted = 0 " +
            "AND s.status = 1 AND s.verification_status = 1 " +
            "<if test='brand != null and brand != \"\"'>" +
            "AND s.brand = #{brand} " +
            "</if>" +
            "<if test='keyword != null and keyword != \"\"'>" +
            "AND (s.brand LIKE CONCAT('%', #{keyword}, '%') " +
            "OR s.model LIKE CONCAT('%', #{keyword}, '%') " +
            "OR CONCAT(s.brand, ' ', s.model) LIKE CONCAT('%', #{keyword}, '%') " +
            "OR mpi.description LIKE CONCAT('%', #{keyword}, '%') " +
            "OR mpi.condition_desc LIKE CONCAT('%', #{keyword}, '%') " +
            "OR mpi.sku_specs LIKE CONCAT('%', #{keyword}, '%') " +
            "OR mpi.dynamic_attributes LIKE CONCAT('%', #{keyword}, '%')) " +
            "</if>" +
            "ORDER BY ${orderByClause} " +
            "LIMIT #{offset}, #{limit}" +
            "</script>")
    List<PhoneItemListVO> selectItemList(@Param("brand") String brand,
                                         @Param("keyword") String keyword,
                                         @Param("orderByClause") String orderByClause,
                                         @Param("offset") int offset,
                                         @Param("limit") int limit);

    @Select("<script>" +
            "SELECT COUNT(*) " +
            "FROM merchant_offer mpi " +
            "INNER JOIN product_spu s ON mpi.spu_id = s.id " +
            "WHERE mpi.status = 1 AND mpi.is_deleted = 0 " +
            "AND s.status = 1 AND s.verification_status = 1 " +
            "<if test='brand != null and brand != \"\"'>" +
            "AND s.brand = #{brand} " +
            "</if>" +
            "<if test='keyword != null and keyword != \"\"'>" +
            "AND (s.brand LIKE CONCAT('%', #{keyword}, '%') " +
            "OR s.model LIKE CONCAT('%', #{keyword}, '%') " +
            "OR CONCAT(s.brand, ' ', s.model) LIKE CONCAT('%', #{keyword}, '%') " +
            "OR mpi.description LIKE CONCAT('%', #{keyword}, '%') " +
            "OR mpi.condition_desc LIKE CONCAT('%', #{keyword}, '%') " +
            "OR mpi.sku_specs LIKE CONCAT('%', #{keyword}, '%') " +
            "OR mpi.dynamic_attributes LIKE CONCAT('%', #{keyword}, '%')) " +
            "</if>" +
            "</script>")
    long countItemList(@Param("brand") String brand,
                       @Param("keyword") String keyword);

    @Select("<script>" +
            "SELECT s.id AS spuId, " +
            "CONCAT(s.brand, ' ', s.model) AS name, " +
            "s.brand AS brand, " +
            "s.category_id AS categoryId, c.name AS categoryName, " +
            "MIN(o.price) AS price, " +
            "COUNT(o.id) AS offerCount, " +
            "COUNT(DISTINCT o.seller_id) AS sellerCount, " +
            "SUM(o.stock) AS stock, " +
            "SUM(o.views) AS views, " +
            "SUM(o.collections) AS collections, " +
            "COALESCE(s.official_images, first_offer.images) AS images " +
            "FROM product_spu s " +
            "INNER JOIN merchant_offer o ON o.spu_id = s.id AND o.status = 1 AND o.is_deleted = 0 " +
            "LEFT JOIN category c ON s.category_id = c.id " +
            "LEFT JOIN merchant_offer first_offer ON first_offer.id = (" +
            "  SELECT fo.id FROM merchant_offer fo " +
            "  WHERE fo.spu_id = s.id AND fo.status = 1 AND fo.is_deleted = 0 " +
            "  ORDER BY fo.price ASC, fo.id ASC LIMIT 1" +
            ") " +
            "WHERE s.status = 1 AND s.verification_status = 1 " +
            "<if test='brand != null and brand != \"\"'>" +
            "AND s.brand = #{brand} " +
            "</if>" +
            "<if test='keyword != null and keyword != \"\"'>" +
            "AND (s.brand LIKE CONCAT('%', #{keyword}, '%') " +
            "OR s.model LIKE CONCAT('%', #{keyword}, '%') " +
            "OR CONCAT(s.brand, ' ', s.model) LIKE CONCAT('%', #{keyword}, '%') " +
            "OR o.description LIKE CONCAT('%', #{keyword}, '%') " +
            "OR o.condition_desc LIKE CONCAT('%', #{keyword}, '%') " +
            "OR o.sku_specs LIKE CONCAT('%', #{keyword}, '%') " +
            "OR o.dynamic_attributes LIKE CONCAT('%', #{keyword}, '%')) " +
            "</if>" +
            "GROUP BY s.id, s.brand, s.model, s.category_id, c.name, s.official_images, first_offer.images " +
            "ORDER BY ${orderByClause} " +
            "LIMIT #{offset}, #{limit}" +
            "</script>")
    List<SpuAggregateListVO> selectSpuAggregateList(@Param("brand") String brand,
                                                    @Param("keyword") String keyword,
                                                    @Param("orderByClause") String orderByClause,
                                                    @Param("offset") int offset,
                                                    @Param("limit") int limit);

    @Select("<script>" +
            "SELECT COUNT(*) FROM (" +
            "SELECT s.id " +
            "FROM product_spu s " +
            "INNER JOIN merchant_offer o ON o.spu_id = s.id AND o.status = 1 AND o.is_deleted = 0 " +
            "WHERE s.status = 1 AND s.verification_status = 1 " +
            "<if test='brand != null and brand != \"\"'>" +
            "AND s.brand = #{brand} " +
            "</if>" +
            "<if test='keyword != null and keyword != \"\"'>" +
            "AND (s.brand LIKE CONCAT('%', #{keyword}, '%') " +
            "OR s.model LIKE CONCAT('%', #{keyword}, '%') " +
            "OR CONCAT(s.brand, ' ', s.model) LIKE CONCAT('%', #{keyword}, '%') " +
            "OR o.description LIKE CONCAT('%', #{keyword}, '%') " +
            "OR o.condition_desc LIKE CONCAT('%', #{keyword}, '%') " +
            "OR o.sku_specs LIKE CONCAT('%', #{keyword}, '%') " +
            "OR o.dynamic_attributes LIKE CONCAT('%', #{keyword}, '%')) " +
            "</if>" +
            "GROUP BY s.id" +
            ") grouped_spu" +
            "</script>")
    long countSpuAggregateList(@Param("brand") String brand,
                               @Param("keyword") String keyword);

    @Select("SELECT mpi.id, s.id AS spuId, mpi.seller_id AS sellerId, " +
            "COALESCE(NULLIF(sh.shop_name, ''), u.nickname) AS merchantName, " +
            "COALESCE(NULLIF(sh.logo, ''), u.avatar) AS merchantAvatar, " +
            "mpi.price, mpi.original_price AS originalPrice, " +
            "mpi.condition_level AS conditionLevel, mpi.condition_desc AS conditionDesc, " +
            "mpi.images, mpi.sku_specs AS skuSpecs, " +
            "mpi.dynamic_attributes AS dynamicAttributes, " +
            "mpi.stock, mpi.contact_phone AS contactPhone, " +
            "mpi.contact_wechat AS contactWechat, mpi.description, " +
            "GREATEST(COALESCE(mpi.views, 0), " +
            "(SELECT COUNT(DISTINCT uh.user_id) FROM user_history uh WHERE uh.phone_id = mpi.id)) AS views, " +
            "mpi.collections, s.brand, s.model, " +
            "s.category_id AS categoryId, c.name AS categoryName " +
            "FROM merchant_offer mpi " +
            "INNER JOIN product_spu s ON mpi.spu_id = s.id " +
            "LEFT JOIN category c ON s.category_id = c.id " +
            "LEFT JOIN users u ON mpi.seller_id = u.id " +
            "LEFT JOIN shops sh ON sh.user_id = mpi.seller_id " +
            "WHERE mpi.id = #{id} AND mpi.is_deleted = 0 " +
            "AND mpi.status = 1 AND s.status = 1 AND s.verification_status = 1")
    PhoneItemDetailWithUserVO selectItemDetailWithUser(@Param("id") Long id);

    @Update("UPDATE merchant_offer SET views = COALESCE(views, 0) + 1 " +
            "WHERE id = #{id} AND status = 1 AND is_deleted = 0")
    int incrementViews(@Param("id") Long id);

    @Update("UPDATE merchant_offer SET views = GREATEST(COALESCE(views, 0), #{views}) " +
            "WHERE id = #{id} AND is_deleted = 0")
    int updateViewsIfLower(@Param("id") Long id, @Param("views") int views);

    @Update("UPDATE merchant_offer SET collections = COALESCE(collections, 0) + 1 " +
            "WHERE id = #{id} AND is_deleted = 0")
    int incrementCollections(@Param("id") Long id);

    @Update("UPDATE merchant_offer SET collections = GREATEST(COALESCE(collections, 0) - 1, 0) " +
            "WHERE id = #{id} AND is_deleted = 0")
    int decrementCollections(@Param("id") Long id);

    @Select("<script>" +
            "SELECT mpi.id, " +
            "CONCAT(s.brand, ' ', s.model) AS name, " +
            "s.brand AS brand, " +
            "mpi.price, mpi.images, mpi.sku_specs AS skuSpecs, " +
            "mpi.condition_level AS conditionLevel, " +
            "mpi.stock, mpi.views, mpi.collections " +
            "FROM merchant_offer mpi " +
            "INNER JOIN product_spu s ON mpi.spu_id = s.id " +
            "WHERE mpi.is_deleted = 0 AND mpi.status = 1 " +
            "AND s.status = 1 AND s.verification_status = 1 " +
            "AND mpi.id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</script>")
    List<PhoneItemListVO> selectItemsByIds(@Param("ids") List<Long> ids);

    @Select("SELECT mpi.id, mpi.seller_id AS sellerId, " +
            "COALESCE(NULLIF(sh.shop_name, ''), u.nickname) AS merchantName, " +
            "COALESCE(NULLIF(sh.logo, ''), u.avatar) AS avatar, " +
            "mpi.price, mpi.condition_level AS conditionLevel, " +
            "mpi.sku_specs AS skuSpecs, " +
            "mpi.dynamic_attributes AS dynamicAttributes, " +
            "mpi.stock, mpi.images, mpi.description " +
            "FROM merchant_offer mpi " +
            "INNER JOIN product_spu s ON mpi.spu_id = s.id " +
            "LEFT JOIN users u ON mpi.seller_id = u.id " +
            "LEFT JOIN shops sh ON sh.user_id = mpi.seller_id " +
            "WHERE s.id = #{spuId} AND mpi.status = 1 AND mpi.is_deleted = 0 " +
            "AND s.status = 1 AND s.verification_status = 1 " +
            "AND mpi.id != #{excludeItemId} " +
            "ORDER BY mpi.created_at DESC LIMIT 10")
    List<PhoneItemSimpleVO> selectItemsBySpuId(@Param("spuId") Long spuId,
                                               @Param("excludeItemId") Long excludeItemId);

    @Select("<script>" +
            "SELECT spu_id AS spuId, MIN(price) AS startingPrice " +
            "FROM merchant_offer WHERE status = 1 AND is_deleted = 0 " +
            "AND spu_id IN " +
            "<foreach item='id' collection='spuIds' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "GROUP BY spu_id" +
            "</script>")
    List<StartingPriceVO> selectStartingPricesBySpuIds(@Param("spuIds") List<Long> spuIds);

    @Select("SELECT o.id, o.seller_id AS sellerId, o.price, o.sku_specs AS skuSpecs, o.dynamic_attributes AS dynamicAttributes, " +
            "o.images, o.publish_time AS publishTime, o.views, o.condition_level AS conditionLevel, " +
            "COALESCE(NULLIF(s.shop_name, ''), u.nickname) AS merchantName, " +
            "COALESCE(NULLIF(s.logo, ''), u.avatar) AS merchantAvatar " +
            "FROM merchant_offer o " +
            "LEFT JOIN users u ON o.seller_id = u.id " +
            "LEFT JOIN shops s ON s.user_id = o.seller_id " +
            "WHERE o.spu_id = #{spuId} AND o.status = 1 AND o.is_deleted = 0 " +
            "ORDER BY o.price ASC")
    List<OfferWithMerchantVO> selectOffersBySpuIdForUser(@Param("spuId") Long spuId);

    @Select("<script>" +
            "SELECT o.id, CONCAT(s.brand, ' ', s.model) AS name, o.price, o.images, " +
            "o.stock, o.views, o.collections, o.condition_level AS conditionLevel, " +
            "s.category_id AS categoryId, c.name AS categoryName " +
            "FROM merchant_offer o " +
            "INNER JOIN product_spu s ON o.spu_id = s.id " +
            "LEFT JOIN category c ON s.category_id = c.id " +
            "WHERE o.seller_id = #{sellerId} AND o.status = 1 AND o.is_deleted = 0 " +
            "AND s.status = 1 AND s.verification_status = 1 " +
            "<if test='categoryId != null'>" +
            "AND s.category_id = #{categoryId} " +
            "</if>" +
            "ORDER BY o.created_at DESC " +
            "LIMIT #{offset}, #{limit}" +
            "</script>")
    List<ShopGoodsItemVO> selectShopGoodsBySeller(@Param("sellerId") Long sellerId,
                                                  @Param("categoryId") Long categoryId,
                                                  @Param("offset") int offset,
                                                  @Param("limit") int limit);

    @Select("<script>" +
            "SELECT s.id AS spuId, CONCAT(s.brand, ' ', s.model) AS name, " +
            "MIN(o.price) AS price, COALESCE(s.official_images, first_offer.images) AS images, " +
            "SUM(o.stock) AS stock, SUM(o.views) AS views, SUM(o.collections) AS collections, " +
            "COUNT(o.id) AS offerCount, s.category_id AS categoryId, c.name AS categoryName " +
            "FROM product_spu s " +
            "INNER JOIN merchant_offer o ON o.spu_id = s.id AND o.seller_id = #{sellerId} " +
            "AND o.status = 1 AND o.is_deleted = 0 " +
            "LEFT JOIN category c ON s.category_id = c.id " +
            "LEFT JOIN merchant_offer first_offer ON first_offer.id = (" +
            "  SELECT fo.id FROM merchant_offer fo " +
            "  WHERE fo.spu_id = s.id AND fo.seller_id = #{sellerId} AND fo.status = 1 AND fo.is_deleted = 0 " +
            "  ORDER BY fo.price ASC, fo.id ASC LIMIT 1" +
            ") " +
            "WHERE s.status = 1 AND s.verification_status = 1 " +
            "<if test='categoryId != null'>" +
            "AND s.category_id = #{categoryId} " +
            "</if>" +
            "GROUP BY s.id, s.brand, s.model, s.category_id, c.name, s.official_images, first_offer.images " +
            "ORDER BY MAX(o.created_at) DESC " +
            "LIMIT #{offset}, #{limit}" +
            "</script>")
    List<ShopGoodsItemVO> selectShopSpuGoodsBySeller(@Param("sellerId") Long sellerId,
                                                     @Param("categoryId") Long categoryId,
                                                     @Param("offset") int offset,
                                                     @Param("limit") int limit);

    @Select("<script>" +
            "SELECT COUNT(*) " +
            "FROM merchant_offer o " +
            "INNER JOIN product_spu s ON o.spu_id = s.id " +
            "WHERE o.seller_id = #{sellerId} AND o.status = 1 AND o.is_deleted = 0 " +
            "AND s.status = 1 AND s.verification_status = 1 " +
            "<if test='categoryId != null'>" +
            "AND s.category_id = #{categoryId} " +
            "</if>" +
            "</script>")
    long countShopGoodsBySeller(@Param("sellerId") Long sellerId,
                                @Param("categoryId") Long categoryId);

    @Select("<script>" +
            "SELECT COUNT(*) FROM (" +
            "SELECT s.id " +
            "FROM product_spu s " +
            "INNER JOIN merchant_offer o ON o.spu_id = s.id AND o.seller_id = #{sellerId} " +
            "AND o.status = 1 AND o.is_deleted = 0 " +
            "WHERE s.status = 1 AND s.verification_status = 1 " +
            "<if test='categoryId != null'>" +
            "AND s.category_id = #{categoryId} " +
            "</if>" +
            "GROUP BY s.id" +
            ") grouped_shop_spu" +
            "</script>")
    long countShopSpuGoodsBySeller(@Param("sellerId") Long sellerId,
                                   @Param("categoryId") Long categoryId);

    @lombok.Data
    class StartingPriceVO {
        private Long spuId;
        private BigDecimal startingPrice;
    }

    @lombok.Data
    class OfferWithMerchantVO {
        private Long id;
        private Long sellerId;
        private BigDecimal price;
        private String skuSpecs;
        private String dynamicAttributes;
        private String images;
        private LocalDateTime publishTime;
        private Integer views;
        private Integer conditionLevel;
        private String merchantName;
        private String merchantAvatar;
    }

    @lombok.Data
    class PhoneItemListVO {
        private Long id;
        private String name;
        private String brand;
        private BigDecimal price;
        private String images;
        private String skuSpecs;
        private Integer conditionLevel;
        private Integer stock;
        private Integer views;
        private Integer collections;
        private String merchantName;
    }

    @lombok.Data
    class SpuAggregateListVO {
        private Long spuId;
        private String name;
        private String brand;
        private BigDecimal price;
        private String images;
        private Integer stock;
        private Integer views;
        private Integer collections;
        private Integer offerCount;
        private Integer sellerCount;
        private Long categoryId;
        private String categoryName;
    }

    @lombok.Data
    class PhoneItemDetailWithUserVO {
        private Long id;
        private Long spuId;
        private Long sellerId;
        private String merchantName;
        private String merchantAvatar;
        private BigDecimal price;
        private BigDecimal originalPrice;
        private Integer conditionLevel;
        private String conditionDesc;
        private String images;
        private String skuSpecs;
        private String dynamicAttributes;
        private Integer stock;
        private String contactPhone;
        private String contactWechat;
        private String description;
        private Integer views;
        private Integer collections;
        private String brand;
        private String model;
        private Long categoryId;
        private String categoryName;
    }

    @lombok.Data
    class PhoneItemSimpleVO {
        private Long id;
        private Long sellerId;
        private String merchantName;
        private String avatar;
        private BigDecimal price;
        private Integer conditionLevel;
        private String skuSpecs;
        private String dynamicAttributes;
        private Integer stock;
        private String images;
        private String description;
    }

    @lombok.Data
    class ShopGoodsItemVO {
        private Long id;
        private Long spuId;
        private String name;
        private BigDecimal price;
        private String images;
        private Integer stock;
        private Integer views;
        private Integer collections;
        private Integer conditionLevel;
        private Integer offerCount;
        private Long categoryId;
        private String categoryName;
    }
}
