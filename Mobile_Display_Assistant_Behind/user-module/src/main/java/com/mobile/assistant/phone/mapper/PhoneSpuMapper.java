package com.mobile.assistant.phone.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mobile.assistant.phone.entity.PhoneSpu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PhoneSpuMapper extends BaseMapper<PhoneSpu> {

    @Select("<script>" +
            "SELECT DISTINCT s.* " +
            "FROM product_spu s " +
            "INNER JOIN merchant_offer o ON o.spu_id = s.id AND o.status = 1 AND o.is_deleted = 0 " +
            "WHERE s.status = 1 AND s.verification_status = 1 " +
            "<if test='categoryId != null'>" +
            "AND s.category_id = #{categoryId} " +
            "</if>" +
            "ORDER BY s.id DESC " +
            "LIMIT #{offset}, #{limit}" +
            "</script>")
    List<PhoneSpu> selectVisibleSpus(@Param("categoryId") Long categoryId,
                                     @Param("offset") int offset,
                                     @Param("limit") int limit);

    @Select("<script>" +
            "SELECT COUNT(DISTINCT s.id) " +
            "FROM product_spu s " +
            "INNER JOIN merchant_offer o ON o.spu_id = s.id AND o.status = 1 AND o.is_deleted = 0 " +
            "WHERE s.status = 1 AND s.verification_status = 1 " +
            "<if test='categoryId != null'>" +
            "AND s.category_id = #{categoryId} " +
            "</if>" +
            "</script>")
    long countVisibleSpus(@Param("categoryId") Long categoryId);
}
