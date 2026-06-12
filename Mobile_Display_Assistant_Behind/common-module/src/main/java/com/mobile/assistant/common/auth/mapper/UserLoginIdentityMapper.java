package com.mobile.assistant.common.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mobile.assistant.common.auth.entity.UserLoginIdentity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface UserLoginIdentityMapper extends BaseMapper<UserLoginIdentity> {

    @Select("SELECT * FROM user_login_identities " +
            "WHERE identity_type = #{identityType} AND appid = #{appid} AND identifier = #{identifier} AND status = 1 " +
            "LIMIT 1")
    UserLoginIdentity selectActiveIdentity(@Param("identityType") String identityType,
                                           @Param("appid") String appid,
                                           @Param("identifier") String identifier);

    @Update("UPDATE user_login_identities SET last_login_at = NOW(), updated_at = NOW() WHERE id = #{id}")
    int markLogin(@Param("id") Long id);
}
