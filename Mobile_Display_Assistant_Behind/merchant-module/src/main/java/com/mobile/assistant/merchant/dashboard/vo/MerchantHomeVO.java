package com.mobile.assistant.merchant.dashboard.vo;

import com.mobile.assistant.merchant.conversation.vo.ConversationVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商家端首页摘要。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantHomeVO {

    private String shopName;

    private Integer listedPhones;

    private Integer pendingPhones;

    private Integer rejectedPhones;

    private Integer todayMessages;

    private Integer unreadMessages;

    private Integer totalViews;

    private Integer totalCollections;

    private List<ConversationVO> recentConversations;
}
