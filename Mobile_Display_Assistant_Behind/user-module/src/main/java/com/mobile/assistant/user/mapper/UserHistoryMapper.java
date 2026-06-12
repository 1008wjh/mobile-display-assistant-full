package com.mobile.assistant.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mobile.assistant.user.entity.UserHistory;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserHistoryMapper extends BaseMapper<UserHistory> {

    @Insert("INSERT INTO user_history(user_id, phone_id, viewed_at) " +
            "VALUES(#{userId}, #{phoneId}, NOW()) " +
            "ON DUPLICATE KEY UPDATE viewed_at = NOW()")
    int upsertViewedAt(@Param("userId") Long userId, @Param("phoneId") Long phoneId);

    @Select("SELECT COUNT(DISTINCT user_id) FROM user_history WHERE phone_id = #{phoneId}")
    int countDistinctUsersByPhoneId(@Param("phoneId") Long phoneId);
}
