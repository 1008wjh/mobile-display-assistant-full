package com.mobile.assistant.user.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户信息VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileVO {

    private Long id;

    private String nickname;

    private String avatar;

    private String phone;

    private String bio;

    private UserStatsVO stats;
}
