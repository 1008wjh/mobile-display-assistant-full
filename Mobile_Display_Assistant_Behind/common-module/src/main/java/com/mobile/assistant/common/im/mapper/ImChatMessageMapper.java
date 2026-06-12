package com.mobile.assistant.common.im.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mobile.assistant.common.im.entity.ImChatMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ImChatMessageMapper extends BaseMapper<ImChatMessage> {
}
