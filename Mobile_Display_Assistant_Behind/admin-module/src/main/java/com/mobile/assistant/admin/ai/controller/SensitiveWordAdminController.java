package com.mobile.assistant.admin.ai.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mobile.assistant.common.im.entity.ImSensitiveWord;
import com.mobile.assistant.common.im.mapper.ImSensitiveWordMapper;
import com.mobile.assistant.common.im.service.ImSensitiveWordService;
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
@RequestMapping("/v1/admin/sensitive-words")
@RequiredArgsConstructor
@Validated
public class SensitiveWordAdminController {

    private final ImSensitiveWordMapper sensitiveWordMapper;
    private final ImSensitiveWordService sensitiveWordService;

    @GetMapping
    public Result<PageResponse<ImSensitiveWord>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        LambdaQueryWrapper<ImSensitiveWord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(status != null, ImSensitiveWord::getStatus, status)
                .like(keyword != null && !keyword.isBlank(), ImSensitiveWord::getWord, keyword == null ? null : keyword.trim())
                .orderByDesc(ImSensitiveWord::getUpdatedAt);

        Page<ImSensitiveWord> result = sensitiveWordMapper.selectPage(new Page<>(page, limit), wrapper);
        return Result.success(PageResponse.of(result.getTotal(), result.getRecords()));
    }

    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody SaveRequest req) {
        ImSensitiveWord word = sensitiveWordMapper.selectOne(
                new LambdaQueryWrapper<ImSensitiveWord>()
                        .eq(ImSensitiveWord::getWord, req.getWord())
                        .last("LIMIT 1")
        );
        boolean created = false;
        if (word == null) {
            word = new ImSensitiveWord();
            created = true;
        }
        apply(word, req);
        if (created) {
            sensitiveWordMapper.insert(word);
        } else {
            sensitiveWordMapper.updateById(word);
        }
        sensitiveWordService.refreshCache();
        return Result.success(Map.of("id", word.getId(), "created", created));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody SaveRequest req) {
        ImSensitiveWord word = sensitiveWordMapper.selectById(id);
        if (word == null) {
            return Result.error(404, "敏感词不存在");
        }
        apply(word, req);
        sensitiveWordMapper.updateById(word);
        sensitiveWordService.refreshCache();
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> disable(@PathVariable Long id) {
        ImSensitiveWord word = sensitiveWordMapper.selectById(id);
        if (word == null) {
            return Result.error(404, "敏感词不存在");
        }
        word.setStatus(0);
        sensitiveWordMapper.updateById(word);
        sensitiveWordService.refreshCache();
        return Result.success();
    }

    @PostMapping("/refresh")
    public Result<Void> refresh() {
        sensitiveWordService.refreshCache();
        return Result.success();
    }

    private void apply(ImSensitiveWord word, SaveRequest req) {
        word.setWord(req.getWord());
        word.setLevel(req.getLevel() == null ? 2 : req.getLevel());
        word.setReplacement(req.getReplacement() == null || req.getReplacement().isBlank() ? "***" : req.getReplacement());
        word.setStatus(req.getStatus() == null ? 1 : req.getStatus());
    }

    @Data
    public static class SaveRequest {
        @NotBlank(message = "word cannot be blank")
        private String word;

        private Integer level;
        private String replacement;
        private Integer status;
    }
}
