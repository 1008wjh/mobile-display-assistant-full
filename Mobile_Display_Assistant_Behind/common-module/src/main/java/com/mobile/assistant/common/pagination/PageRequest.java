package com.mobile.assistant.common.pagination;

import lombok.Data;

/**
 * 分页请求基类
 */
@Data
public class PageRequest {

    /**
     * 页码，默认第1页
     */
    private Integer page = 1;

    /**
     * 每页数量，默认20条
     */
    private Integer limit = 20;

    /**
     * 计算偏移量（MyBatis-Plus会自动处理，此方法备用）
     */
    public long getOffset() {
        return (long) (page - 1) * limit;
    }
}
