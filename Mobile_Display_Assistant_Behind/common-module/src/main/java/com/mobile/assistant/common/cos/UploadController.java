package com.mobile.assistant.common.cos;

import com.mobile.assistant.common.result.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 统一文件上传接口
 * 所有端（商家端、管理端、用户端）共用此接口上传图片到腾讯云 COS
 *
 * POST /v1/upload/image          通用上传（目录：uploads）
 * POST /v1/upload/image/{dir}    指定目录上传，dir 可为 merchant / admin / user
 */
@Slf4j
@RestController
@RequestMapping("/v1/upload")
@RequiredArgsConstructor
public class UploadController {

    private final CosService cosService;

    /**
     * 通用图片上传
     * 前端 wx.uploadFile 的 name 字段需设为 "file"
     */
    @PostMapping("/image")
    public Result<Map<String, String>> uploadImage(
            @RequestParam("file") MultipartFile file) {
        String url = cosService.upload(file, "uploads");
        return Result.success(Map.of("url", url), "上传成功");
    }

    /**
     * 按业务目录上传
     * 例：POST /v1/upload/image/merchant  → 存到 merchant/2025-05-22/xxx.jpg
     */
    @PostMapping("/image/{dir}")
    public Result<Map<String, String>> uploadImageToDir(
            @PathVariable String dir,
            @RequestParam("file") MultipartFile file) {
        // 只允许白名单目录，防止路径注入
        if (!dir.matches("^(merchant|admin|user|shop|avatar)$")) {
            return Result.error(400, "不支持的上传目录: " + dir);
        }
        String url = cosService.upload(file, dir);
        return Result.success(Map.of("url", url), "上传成功");
    }

    /**
     * 从URL上传图片（用于处理微信临时文件）
     * 前端先 wx.chooseImage 选择图片，再调用此接口上传
     * 请求体: { "url": "http://tmp/xxx.bmp", "dir": "merchant" }
     */
    @PostMapping("/image/from-url")
    public Result<Map<String, String>> uploadImageFromUrl(@RequestBody Map<String, String> request) {
        String url = request.get("url");
        String dir = request.getOrDefault("dir", "merchant");

        if (url == null || url.isBlank()) {
            return Result.error(400, "图片URL不能为空");
        }

        if (!dir.matches("^(merchant|admin|user|shop|avatar)$")) {
            return Result.error(400, "不支持的上传目录: " + dir);
        }

        String uploadedUrl = cosService.uploadFromUrl(url, dir);
        return Result.success(Map.of("url", uploadedUrl), "上传成功");
    }
}
