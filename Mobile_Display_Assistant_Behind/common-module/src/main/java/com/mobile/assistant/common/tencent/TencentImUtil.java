package com.mobile.assistant.common.tencent;

import com.google.gson.JsonObject;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Random;
import java.util.zip.Deflater;

@Slf4j
public class TencentImUtil {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final int EXPIRY_TIME_DEFAULT = 604800;

    public static String genUserSig(long sdkAppId, String secretKey, String userId) {
        return genUserSig(sdkAppId, secretKey, userId, EXPIRY_TIME_DEFAULT);
    }

    public static String genUserSig(long sdkAppId, String secretKey, String userId, int expireSeconds) {
        try {
            int currTime = (int) (System.currentTimeMillis() / 1000);
            String signature = hmacSha256(buildStringToSign(sdkAppId, userId, currTime, expireSeconds), secretKey);

            JsonObject json = new JsonObject();
            json.addProperty("TLS.ver", "2.0");
            json.addProperty("TLS.identifier", userId);
            json.addProperty("TLS.sdkappid", sdkAppId);
            json.addProperty("TLS.expire", expireSeconds);
            json.addProperty("TLS.time", currTime);
            json.addProperty("TLS.sig", signature);

            return base64UrlEncode(deflate(json.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            log.error("[IM] Generate UserSig failed: userId={}", userId, e);
            return null;
        }
    }

    private static String buildStringToSign(long sdkAppId, String userId, int currTime, int expireSeconds) {
        return "TLS.identifier:" + userId + "\n"
                + "TLS.sdkappid:" + sdkAppId + "\n"
                + "TLS.time:" + currTime + "\n"
                + "TLS.expire:" + expireSeconds + "\n";
    }

    private static String hmacSha256(String data, String key) throws Exception {
        Mac mac = Mac.getInstance(HMAC_SHA256);
        SecretKeySpec secretKeySpec = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
        mac.init(secretKeySpec);
        return Base64.getEncoder().encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    private static byte[] deflate(byte[] data) {
        Deflater deflater = new Deflater();
        deflater.setInput(data);
        deflater.finish();

        byte[] buffer = new byte[2048];
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        while (!deflater.finished()) {
            int count = deflater.deflate(buffer);
            output.write(buffer, 0, count);
        }
        deflater.end();
        return output.toByteArray();
    }

    private static String base64UrlEncode(byte[] data) {
        return Base64.getEncoder()
                .encodeToString(data)
                .replace('+', '*')
                .replace('/', '-')
                .replace('=', '_');
    }

    public static String genRandomString(int length) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }
}
