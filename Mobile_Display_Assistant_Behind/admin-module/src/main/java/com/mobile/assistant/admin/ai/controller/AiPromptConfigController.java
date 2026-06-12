package com.mobile.assistant.admin.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mobile.assistant.common.ai.entity.AiPromptConfig;
import com.mobile.assistant.common.ai.mapper.AiPromptConfigMapper;
import com.mobile.assistant.common.ai.service.AiPromptConfigService;
import com.mobile.assistant.common.pagination.PageResponse;
import com.mobile.assistant.common.result.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/v1/admin/ai-prompts")
@RequiredArgsConstructor
@Validated
public class AiPromptConfigController {

    private final AiPromptConfigMapper aiPromptConfigMapper;
    private final AiPromptConfigService aiPromptConfigService;

    @GetMapping
    public Result<PageResponse<AiPromptConfig>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        LambdaQueryWrapper<AiPromptConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(status != null, AiPromptConfig::getStatus, status)
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(AiPromptConfig::getCode, keyword.trim())
                        .or()
                        .like(AiPromptConfig::getName, keyword.trim()))
                .orderByDesc(AiPromptConfig::getUpdatedAt);

        Page<AiPromptConfig> result = aiPromptConfigMapper.selectPage(new Page<>(page, limit), wrapper);
        return Result.success(PageResponse.of(result.getTotal(), result.getRecords()));
    }

    @GetMapping("/{code}")
    public Result<AiPromptConfig> detail(@PathVariable String code) {
        return Result.success(findByCode(code));
    }

    @PutMapping("/{code}")
    public Result<Map<String, Object>> upsert(@PathVariable String code, @Valid @RequestBody UpsertRequest req) {
        AiPromptConfig config = findByCode(code);
        boolean created = false;

        if (config == null) {
            config = new AiPromptConfig();
            config.setCode(code);
            config.setVersion(req.getVersion() == null ? 1 : req.getVersion());
            config.setStatus(req.getStatus() == null ? 1 : req.getStatus());
            created = true;
        }

        config.setName(req.getName());
        config.setConfigType(req.getConfigType() == null || req.getConfigType().isBlank() ? "system" : req.getConfigType());
        config.setContent(req.getContent());
        config.setRemark(req.getRemark());
        if (req.getVersion() != null) {
            config.setVersion(req.getVersion());
        }
        if (req.getStatus() != null) {
            config.setStatus(req.getStatus());
        }

        if (created) {
            aiPromptConfigMapper.insert(config);
        } else {
            aiPromptConfigMapper.updateById(config);
        }
        aiPromptConfigService.refreshCache();
        return Result.success(Map.of("id", config.getId(), "created", created));
    }

    @PostMapping("/refresh")
    public Result<Void> refresh() {
        aiPromptConfigService.refreshCache();
        return Result.success();
    }

    private AiPromptConfig findByCode(String code) {
        return aiPromptConfigMapper.selectOne(
                new LambdaQueryWrapper<AiPromptConfig>()
                        .eq(AiPromptConfig::getCode, code)
                        .orderByDesc(AiPromptConfig::getVersion)
                        .orderByDesc(AiPromptConfig::getUpdatedAt)
                        .last("LIMIT 1")
        );
    }

    @Data
    public static class UpsertRequest {
        @NotBlank(message = "name cannot be blank")
        private String name;

        private String configType;

        @NotBlank(message = "content cannot be blank")
        private String content;

        private Integer version;
        private Integer status;
        private String remark;
    }
}
