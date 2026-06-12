package com.mobile.assistant.merchant.phone.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mobile.assistant.merchant.dict.vo.MerchantSpuAuditItemVO;
import com.mobile.assistant.merchant.dict.vo.SpuSearchResultVO;
import com.mobile.assistant.merchant.phone.entity.PhoneSpu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 标准机型(SPU) Mapper接口
 */
@Mapper
public interface PhoneSpuMapper extends BaseMapper<PhoneSpu> {

    List<SpuSearchResultVO> searchByKeyword(@Param("keyword") String keyword);

    /**
     * 商家端：分页查询本人提交的 SPU 审核记录
     *
     * @param creatorId 商家用户ID
     * @param status    0=待审核 1=已通过 2=已驳回，传 null 则查询全部
     * @param offset    分页偏移
     * @param limit     分页大小
     */
    List<MerchantSpuAuditItemVO> listMySubmissions(@Param("creatorId") Long creatorId,
                                                   @Param("status") Integer status,
                                                   @Param("keyword") String keyword,
                                                   @Param("offset") int offset,
                                                   @Param("limit") int limit);

    int countMySubmissions(@Param("creatorId") Long creatorId,
                           @Param("status") Integer status,
                           @Param("keyword") String keyword);

    /**
     * 商家端：查询自己提交的某条 SPU 详情（带驳回原因）
     */
    MerchantSpuAuditItemVO getMySubmission(@Param("creatorId") Long creatorId,
                                          @Param("id") Long id,
                                          @Param("status") Integer status,
                                          @Param("keyword") String keyword);
}
