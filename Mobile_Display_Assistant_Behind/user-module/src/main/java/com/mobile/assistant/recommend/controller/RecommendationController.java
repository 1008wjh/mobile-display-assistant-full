package com.mobile.assistant.recommend.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.phone.entity.Phone;
import com.mobile.assistant.phone.mapper.PhoneMapper;
import com.mobile.assistant.phone.vo.PhoneSimpleVO;
import com.mobile.assistant.recommend.dto.RecommendRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * 智能推荐控制器（用户端）
 */
@RestController
@RequestMapping("/v1/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final PhoneMapper phoneMapper;
    private final ObjectMapper objectMapper;

    /**
     * 智能推荐
     */
    @PostMapping
    public Result<PhoneSimpleVO> recommend(@Valid @RequestBody RecommendRequest request) {
        String budget = request.getAnswers().getOrDefault("budget", "不限");

        BigDecimal minPrice = BigDecimal.ZERO;
        BigDecimal maxPrice = new BigDecimal("999999");

        // 解析预算范围
        if (budget.matches("\\d+-\\d+")) {
            String[] parts = budget.split("-");
            minPrice = new BigDecimal(parts[0]);
            maxPrice = new BigDecimal(parts[1]);
        }

        // 查询符合条件的手机
        LambdaQueryWrapper<Phone> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(Phone::getMsrp, minPrice)
                .le(Phone::getMsrp, maxPrice)
                .orderByDesc(Phone::getMsrp)
                .last("LIMIT 1");

        Phone phone = phoneMapper.selectOne(wrapper);

        if (phone == null) {
            return Result.success(null, "未找到符合条件的手机");
        }

        PhoneSimpleVO vo = convertToSimpleVO(phone);
        return Result.success(vo, "推荐成功");
    }

    /**
     * 转换为简单VO
     */
    private PhoneSimpleVO convertToSimpleVO(Phone phone) {
        String image = extractFirstImage(phone.getImages());
        List<String> tags = parseJsonArray(phone.getTags());

        return PhoneSimpleVO.builder()
                .id(phone.getId())
                .name(phone.getName())
                .brand(phone.getBrand())
                .price(phone.getMsrp())
                .image(image)
                .tags(tags)
                .build();
    }

    private String extractFirstImage(String imagesJson) {
        List<String> images = parseJsonArray(imagesJson);
        return images.isEmpty() ? null : images.get(0);
    }

    private List<String> parseJsonArray(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
