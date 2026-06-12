package com.mobile.assistant.common.cos;

import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.result.ResultCode;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.region.Region;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.util.UUID;

/**
 * 腾讯云 COS 上传服务
 * 供 merchant-module、admin-module、user-module 统一调用
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CosService {

    private static final long MAX_IMAGE_SIZE = 10L * 1024 * 1024;

    private final CosProperties cosProperties;

    /**
     * 上传文件到 COS
     *
     * @param file      MultipartFile 文件
     * @param directory 存储目录前缀，如 "merchant"、"admin"、"user"
     * @return 文件访问 URL
     */
    public String upload(MultipartFile file, String directory) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "上传文件不能为空");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "图片过大，请压缩后重试（单张不超过10MB）");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("image/")) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能上传图片文件");
        }

        // 生成唯一文件名，按 directory/日期/UUID.ext 分目录存储
        String originalName = file.getOriginalFilename();
        String ext = (originalName != null && originalName.contains("."))
                ? originalName.substring(originalName.lastIndexOf(".")).toLowerCase()
                : ".jpg";
        String key = directory + "/" + LocalDate.now() + "/" + UUID.randomUUID() + ext;

        COSClient cosClient = buildClient();
        try {
            ObjectMetadata meta = new ObjectMetadata();
            meta.setContentLength(file.getSize());
            meta.setContentType(contentType);

            cosClient.putObject(new PutObjectRequest(
                    cosProperties.getBucket(), key, file.getInputStream(), meta));

            String url = buildUrl(key);
            log.info("[COS] 上传成功: key={}, url={}", key, url);
            return url;

        } catch (IOException e) {
            log.error("[COS] 文件读取失败: {}", e.getMessage(), e);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "文件读取失败");
        } catch (Exception e) {
            log.error("[COS] 上传失败: {}", e.getMessage(), e);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "上传失败: " + e.getMessage());
        } finally {
            cosClient.shutdown();
        }
    }

    /**
     * 从 URL 下载文件并上传到 COS
     * 用于处理微信临时文件URL (http://tmp/...)
     *
     * @param url       文件URL
     * @param directory 存储目录前缀
     * @return 文件访问 URL
     */
    public String uploadFromUrl(String url, String directory) {
        if (url == null || url.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "URL不能为空");
        }

        log.info("[COS] 从URL下载并上传: url={}, directory={}", url, directory);

        try {
            URL fileUrl = new URL(url);
            HttpURLConnection conn = (HttpURLConnection) fileUrl.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");

            int responseCode = conn.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "无法从URL下载文件，响应码: " + responseCode);
            }

            String contentType = conn.getContentType();
            String ext = getExtensionFromContentType(contentType);

            byte[] bytes = conn.getInputStream().readAllBytes();
            conn.disconnect();

            String key = directory + "/" + LocalDate.now() + "/" + UUID.randomUUID() + ext;

            COSClient cosClient = buildClient();
            try {
                ObjectMetadata meta = new ObjectMetadata();
                meta.setContentLength(bytes.length);
                meta.setContentType(contentType);

                cosClient.putObject(new PutObjectRequest(
                        cosProperties.getBucket(), key, new ByteArrayInputStream(bytes), meta));

                String resultUrl = buildUrl(key);
                log.info("[COS] URL文件上传成功: key={}, url={}", key, resultUrl);
                return resultUrl;

            } finally {
                cosClient.shutdown();
            }

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("[COS] 从URL上传失败: {}", e.getMessage(), e);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 从 Content-Type 获取文件扩展名
     */
    private String getExtensionFromContentType(String contentType) {
        if (contentType == null) return ".jpg";
        return switch (contentType.toLowerCase()) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            case "image/bmp" -> ".bmp";
            default -> ".jpg";
        };
    }

    /**
     * 使用默认目录 "uploads" 上传
     */
    public String upload(MultipartFile file) {
        return upload(file, "uploads");
    }

    /**
     * 使用默认目录从URL上传
     */
    public String uploadFromUrl(String url) {
        return uploadFromUrl(url, "uploads");
    }

    /**
     * 构建文件访问 URL
     */
    private String buildUrl(String key) {
        String domain = cosProperties.getDomain();
        if (domain != null && !domain.isBlank()) {
            return domain.replaceAll("/$", "") + "/" + key;
        }
        return "https://" + cosProperties.getBucket()
                + ".cos." + cosProperties.getRegion()
                + ".myqcloud.com/" + key;
    }

    /**
     * 构建 COSClient（每次上传后 shutdown，避免连接泄漏）
     */
    private COSClient buildClient() {
        return new COSClient(
                new BasicCOSCredentials(cosProperties.getSecretId(), cosProperties.getSecretKey()),
                new ClientConfig(new Region(cosProperties.getRegion())));
    }
}
