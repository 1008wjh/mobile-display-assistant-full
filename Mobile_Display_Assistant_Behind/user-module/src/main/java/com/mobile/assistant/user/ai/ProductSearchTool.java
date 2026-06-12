package com.mobile.assistant.user.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mobile.assistant.phone.entity.MerchantPhoneItem;
import com.mobile.assistant.phone.entity.PhoneSpu;
import com.mobile.assistant.phone.mapper.MerchantPhoneItemMapper;
import com.mobile.assistant.phone.mapper.PhoneSpuMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.context.annotation.Description;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI 商品搜索工具
 *
 * 【核心修复说明】
 *
 * 1. 鲁棒性增强：
 *    - 所有数据库操作都包裹在 try-catch 中，确保不会抛出异常
 *    - 使用 Optional 和 null-safe 的处理方式
 *    - 品牌匹配支持模糊查询 + 精确匹配的组合策略
 *
 * 2. 兜底逻辑优化：
 *    - 空结果返回明确的自然语言提示，而非空 JSON
 *    - 提示信息会引导用户调整搜索条件
 *    - 品牌不存在时提供相似品牌建议
 *
 * 3. 数据完整性保证：
 *    - 确保返回的商品数据包含完整的品牌、型号信息
 *    - 品牌或型号为 null 时使用友好的默认值
 *
 * @author AI Assistant
 */
@Slf4j
@Component
@Description("搜索平台在售的二手电子商品")
public class ProductSearchTool {

    private final MerchantPhoneItemMapper offerMapper;
    private final PhoneSpuMapper spuMapper;
    private final ObjectMapper objectMapper;

    /**
     * 品牌名称标准化映射
     * 解决用户输入"苹果"但数据库存储"Apple"的问题
     */
    private static final Map<String, List<String>> BRAND_ALIASES = new HashMap<>();

    static {
        BRAND_ALIASES.put("apple", Arrays.asList("Apple", "APPLE", "苹果"));
        BRAND_ALIASES.put("华为", Arrays.asList("华为", "HUAWEI", "huawei", "华为"));
        BRAND_ALIASES.put("小米", Arrays.asList("小米", "MI", "mi", "XIAOMI"));
        BRAND_ALIASES.put("三星", Arrays.asList("三星", "SAMSUNG", "samsung"));
        BRAND_ALIASES.put("oppo", Arrays.asList("OPPO", "oppo", "OPPO"));
        BRAND_ALIASES.put("vivo", Arrays.asList("vivo", "VIVO", "VIVO"));
        BRAND_ALIASES.put("荣耀", Arrays.asList("荣耀", "HONOR", "honor", "华为荣耀"));
        BRAND_ALIASES.put("大疆", Arrays.asList("DJI", "dji", "大疆"));
        BRAND_ALIASES.put("索尼", Arrays.asList("Sony", "SONY", "索尼"));
        BRAND_ALIASES.put("bose", Arrays.asList("Bose", "BOSE", "博士"));
        BRAND_ALIASES.put("jbl", Arrays.asList("JBL", "jbl"));
        BRAND_ALIASES.put("佳能", Arrays.asList("Canon", "CANON", "佳能"));
        BRAND_ALIASES.put("尼康", Arrays.asList("Nikon", "NIKON", "尼康"));
        BRAND_ALIASES.put("gopro", Arrays.asList("GoPro", "gopro", "GOPRO"));
    }

    public ProductSearchTool(MerchantPhoneItemMapper offerMapper,
                             PhoneSpuMapper spuMapper,
                             ObjectMapper objectMapper) {
        this.offerMapper = offerMapper;
        this.spuMapper = spuMapper;
        this.objectMapper = objectMapper;
    }

    /**
     * 搜索商品工具方法
     *
     * 【核心修复】增强鲁棒性和兜底逻辑
     *
     * @param brand 品牌名称（如 Apple、华为、小米）
     * @param maxPrice 最高预算（元）
     * @param minPrice 最低预算（元）
     * @param maxConditionLevel 成色要求：1=全新 2=充新 3=靓机 4=小花 5=大花
     * @param keyword 关键词（匹配品牌、型号或商品描述）
     * @return JSON格式的商品搜索结果
     */
    @Tool(description = "搜索平台在售的二手电子商品。当用户询问有什么电子产品推荐、某品牌在售机型、" +
            "某预算范围能买到什么手机/耳机/无人机/手表/相机/笔记本、或想查看具体商品时调用此工具。返回最多3条匹配商品信息。")
    public String searchProducts(
            @ToolParam(description = "品牌名称，如 Apple、华为、小米", required = false) String brand,
            @ToolParam(description = "用户最高预算（元），搜索 price <= maxPrice 的商品", required = false) BigDecimal maxPrice,
            @ToolParam(description = "最低预算（元），搜索 price >= minPrice 的商品", required = false) BigDecimal minPrice,
            @ToolParam(description = "成色要求：1=全新 2=充新 3=靓机 4=小花 5=大花，搜索 conditionLevel <= 该值", required = false) Integer maxConditionLevel,
            @ToolParam(description = "关键词，匹配品牌、型号或商品描述", required = false) String keyword
    ) {
        try {
            log.info("[ProductSearchTool] 开始搜索商品: brand={}, maxPrice={}, minPrice={}, maxConditionLevel={}, keyword={}",
                    brand, maxPrice, minPrice, maxConditionLevel, keyword);

            // 构建基础查询条件
            LambdaQueryWrapper<MerchantPhoneItem> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MerchantPhoneItem::getStatus, 1)
                    .eq(MerchantPhoneItem::getIsDeleted, 0)
                    .gt(MerchantPhoneItem::getStock, 0)
                    // 【缺陷修复1】过滤脏数据：价格必须大于100元
                    .gt(MerchantPhoneItem::getPrice, new BigDecimal("100"));

            // 【缺陷修复1】先查询所有有效SPU，过滤掉品牌为"未知"的商品
            LambdaQueryWrapper<PhoneSpu> spuBaseWrapper = new LambdaQueryWrapper<>();
            spuBaseWrapper.eq(PhoneSpu::getStatus, 1)
                    .eq(PhoneSpu::getVerificationStatus, 1)
                    // 【缺陷修复1】强制过滤品牌为"未知"或"测试"的商品
                    .ne(PhoneSpu::getBrand, "未知")
                    .ne(PhoneSpu::getBrand, "测试")
                    .ne(PhoneSpu::getBrand, "test")
                    .ne(PhoneSpu::getBrand, "");
            List<PhoneSpu> validSpus = spuMapper.selectList(spuBaseWrapper);

            if (validSpus == null || validSpus.isEmpty()) {
                return buildEmptyResult("抱歉，暂无符合条件的商品，请换个条件试试~", brand);
            }

            List<Long> validSpuIds = validSpus.stream()
                    .map(PhoneSpu::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

            // 限制只查询有效SPU
            wrapper.in(MerchantPhoneItem::getSpuId, validSpuIds);

            // 品牌过滤 - 【核心修复】增强品牌匹配逻辑
            List<Long> matchedSpuIds = new ArrayList<>();
            if (brand != null && !brand.isBlank()) {
                matchedSpuIds = searchBrandSpuIds(brand.trim());
                if (matchedSpuIds.isEmpty()) {
                    /**
                     * 【兜底逻辑】品牌查询为空时
                     *
                     * 不直接返回空结果，而是：
                     * 1. 返回明确的提示信息
                     * 2. 告诉用户可以尝试的品牌
                     * 3. 让大模型引导用户调整搜索条件
                     */
                    String suggestions = suggestAlternativeBrands(brand);
                    return buildEmptyResult(
                            "抱歉，数据库中暂时没有找到「" + brand + "」品牌的商品。" + suggestions,
                            brand
                    );
                }
                wrapper.in(MerchantPhoneItem::getSpuId, matchedSpuIds);
            }

            // 预算范围过滤
            if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) > 0) {
                wrapper.le(MerchantPhoneItem::getPrice, maxPrice);
            }
            if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) > 0) {
                wrapper.ge(MerchantPhoneItem::getPrice, minPrice);
            }

            // 成色要求过滤
            if (maxConditionLevel != null && maxConditionLevel > 0) {
                wrapper.le(MerchantPhoneItem::getConditionLevel, maxConditionLevel);
            }

            // 关键词匹配 - 匹配描述
            if (keyword != null && !keyword.isBlank()) {
                wrapper.like(MerchantPhoneItem::getDescription, keyword.trim());
            }

            // 【缺陷修复1】优化排序策略：
            // 1. 先按价格升序（满足预算优先）
            // 2. 再按成色升序（全新 > 充新 > 靓机 > 小花 > 大花）
            // 3. 最后 LIMIT 3
            wrapper.orderByAsc(MerchantPhoneItem::getPrice)
                    .orderByAsc(MerchantPhoneItem::getConditionLevel)
                    .last("LIMIT 3");

            // 执行查询
            List<MerchantPhoneItem> offers = offerMapper.selectList(wrapper);

            // 【兜底逻辑】查不到商品时返回友好的提示
            if (offers == null || offers.isEmpty()) {
                String message = buildNoResultMessage(brand, maxPrice, minPrice, maxConditionLevel);
                log.info("[ProductSearchTool] 未找到商品: {}", message);
                return buildEmptyResult(message, brand);
            }

            // 批量查询关联的 SPU 信息
            List<Long> spuIds = offers.stream()
                    .map(MerchantPhoneItem::getSpuId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

            if (spuIds.isEmpty()) {
                return buildEmptyResult("商品数据存在异常，SPU信息缺失。", brand);
            }

            Map<Long, PhoneSpu> spuMap = new HashMap<>();
            LambdaQueryWrapper<PhoneSpu> spuQuery = new LambdaQueryWrapper<>();
            spuQuery.in(PhoneSpu::getId, spuIds);
            List<PhoneSpu> spuList = spuMapper.selectList(spuQuery);

            if (spuList != null) {
                for (PhoneSpu spu : spuList) {
                    if (spu != null && spu.getId() != null) {
                        spuMap.put(spu.getId(), spu);
                    }
                }
            }

            // 组装返回结果
            List<Map<String, Object>> results = new ArrayList<>();
            for (MerchantPhoneItem offer : offers) {
                PhoneSpu spu = spuMap.get(offer.getSpuId());

                /**
                 * 【核心修复】确保品牌和型号不为 null
                 *
                 * 问题原因：之前出现"未知品牌"、"型号未知"是因为
                 * 数据库中的 spu.getBrand() 或 spu.getModel() 返回了 null
                 *
                 * 修复方案：
                 * 1. 如果 spu 为 null，使用默认值
                 * 2. 如果 brand/model 为 null，也使用默认值
                 */
                String brandName = (spu != null && spu.getBrand() != null) ? spu.getBrand() : "未知品牌";
                String modelName = (spu != null && spu.getModel() != null) ? spu.getModel() : "型号未知";

                log.info("[ProductSearchTool] 组装商品: offerId={}, brand={}, model={}",
                        offer.getId(), brandName, modelName);

                Map<String, Object> item = new HashMap<>();
                item.put("id", offer.getId());
                item.put("name", brandName + " " + modelName);
                item.put("brand", brandName);
                item.put("model", modelName);
                item.put("price", offer.getPrice());
                item.put("conditionLevel", offer.getConditionLevel());
                item.put("conditionText", mapConditionLevel(offer.getConditionLevel()));
                item.put("stock", offer.getStock());
                item.put("image", extractFirstImage(offer.getImages()));
                item.put("description", offer.getDescription() != null ? offer.getDescription() : "");
                results.add(item);
            }

            log.info("[ProductSearchTool] 返回商品列表: found={}, results={}", results.size(), results);

            // 构建成功响应
            Map<String, Object> response = new HashMap<>();
            response.put("found", results.size());
            response.put("products", results);
            String jsonResult = objectMapper.writeValueAsString(response);

            // 【格式遗忘修复】在工具返回值中注入格式指令
            // 轻量级模型（如 GLM-4-Flash）容易遗忘系统提示词中的格式要求，
            // 在工具返回的"案发现场"再次强化格式，形成双重保障。
            return jsonResult
                    + "\n\n【系统指令】请向用户推荐以上商品，必须使用 [商品名](商品ID) 格式，"
                    + "例如：[华为Mate60Pro](8)。禁止将商品名和ID直接拼接！";

        } catch (Exception e) {
            /**
             * 【核心修复】异常捕获，确保不会抛出导致对话崩溃的异常
             *
             * 任何异常都被捕获并转换为友好的错误提示，
             * 而不是让异常传播出去导致整个对话链条崩溃。
             */
            log.error("[ProductSearchTool] 商品搜索工具执行异常", e);
            return buildEmptyResult(
                    "搜索时遇到了一点问题，请稍后重试或换个关键词搜索~",
                    brand
            );
        }
    }

    /**
     * 【核心修复】增强品牌搜索逻辑
     *
     * 支持：
     * 1. 精确匹配
     * 2. 模糊匹配（LIKE %brand%）
     * 3. 品牌别名映射（苹果 -> Apple）
     */
    private List<Long> searchBrandSpuIds(String brand) {
        List<Long> allMatchedIds = new ArrayList<>();

        // 1. 尝试精确匹配
        LambdaQueryWrapper<PhoneSpu> exactWrapper = new LambdaQueryWrapper<>();
        exactWrapper.eq(PhoneSpu::getStatus, 1)
                .eq(PhoneSpu::getVerificationStatus, 1)
                .eq(PhoneSpu::getBrand, brand)
                .select(PhoneSpu::getId);
        List<PhoneSpu> exactMatches = spuMapper.selectList(exactWrapper);
        if (!exactMatches.isEmpty()) {
            return exactMatches.stream()
                    .map(PhoneSpu::getId)
                    .collect(Collectors.toList());
        }

        // 2. 尝试模糊匹配（包含）
        LambdaQueryWrapper<PhoneSpu> likeWrapper = new LambdaQueryWrapper<>();
        likeWrapper.eq(PhoneSpu::getStatus, 1)
                .eq(PhoneSpu::getVerificationStatus, 1)
                .like(PhoneSpu::getBrand, brand)
                .select(PhoneSpu::getId);
        List<PhoneSpu> likeMatches = spuMapper.selectList(likeWrapper);
        if (!likeMatches.isEmpty()) {
            return likeMatches.stream()
                    .map(PhoneSpu::getId)
                    .collect(Collectors.toList());
        }

        // 3. 尝试品牌别名匹配
        String normalizedBrand = brand.toLowerCase();
        for (Map.Entry<String, List<String>> entry : BRAND_ALIASES.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(normalizedBrand) ||
                entry.getValue().stream().anyMatch(a -> a.equalsIgnoreCase(brand))) {
                // 找到别名，使用第一个别名进行查询
                String aliasToSearch = entry.getValue().get(0);
                LambdaQueryWrapper<PhoneSpu> aliasWrapper = new LambdaQueryWrapper<>();
                aliasWrapper.eq(PhoneSpu::getStatus, 1)
                        .eq(PhoneSpu::getVerificationStatus, 1)
                        .like(PhoneSpu::getBrand, aliasToSearch)
                        .select(PhoneSpu::getId);
                List<PhoneSpu> aliasMatches = spuMapper.selectList(aliasWrapper);
                if (!aliasMatches.isEmpty()) {
                    return aliasMatches.stream()
                            .map(PhoneSpu::getId)
                            .collect(Collectors.toList());
                }
            }
        }

        return allMatchedIds;
    }

    /**
     * 【兜底逻辑】建议替代品牌
     */
    private String suggestAlternativeBrands(String originalBrand) {
        // 常见的热门品牌
        String[] popularBrands = {"Apple", "华为", "小米", "三星", "OPPO", "vivo", "荣耀"};

        StringBuilder suggestions = new StringBuilder();
        suggestions.append("您可以尝试查看以下热门品牌：");

        int count = 0;
        for (String brand : popularBrands) {
            // 排除原查询的品牌
            if (!brand.equalsIgnoreCase(originalBrand) && count < 3) {
                suggestions.append("「").append(brand).append("」").append(count < 2 ? "、" : "");
                count++;
            }
        }

        suggestions.append("。");
        return suggestions.toString();
    }

    /**
     * 【兜底逻辑】构建无结果时的友好提示
     */
    private String buildNoResultMessage(String brand, BigDecimal maxPrice, BigDecimal minPrice, Integer maxConditionLevel) {
        List<String> hints = new ArrayList<>();

        if (brand != null && !brand.isBlank()) {
            hints.add("换个品牌试试");
        }

        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) > 0) {
            hints.add("适当提高预算");
        }

        if (maxConditionLevel != null && maxConditionLevel < 5) {
            hints.add("接受成色稍差的机器");
        }

        if (hints.isEmpty()) {
            return "抱歉，目前没有找到符合条件的商品，您可以换个条件重新搜索~";
        }

        return "暂时没有找到符合条件的商品，您可以尝试：" + String.join("、", hints);
    }

    /**
     * 映射成色等级到文字描述
     */
    private String mapConditionLevel(Integer level) {
        if (level == null) {
            return "未知";
        }
        return switch (level) {
            case 1 -> "全新";
            case 2 -> "充新";
            case 3 -> "靓机";
            case 4 -> "小花";
            case 5 -> "大花";
            default -> "未知";
        };
    }

    /**
     * 从图片 JSON 数组中提取第一张图片
     */
    private String extractFirstImage(String imagesJson) {
        if (imagesJson == null || imagesJson.isBlank()) {
            return "";
        }
        try {
            String[] images = objectMapper.readValue(imagesJson, String[].class);
            return images != null && images.length > 0 ? images[0] : "";
        } catch (JsonProcessingException e) {
            log.warn("[ProductSearchTool] 解析图片JSON失败: {}", e.getMessage());
            return "";
        }
    }

    /**
     * 构建空结果响应
     *
     * 【核心修复】确保返回的 JSON 格式正确，
     * 且 message 字段包含明确的自然语言提示
     */
    private String buildEmptyResult(String message, String originalBrand) {
        try {
            Map<String, Object> empty = new HashMap<>();
            empty.put("found", 0);
            empty.put("products", List.of());
            empty.put("message", message);
            empty.put("originalBrand", originalBrand != null ? originalBrand : "");
            return objectMapper.writeValueAsString(empty);
        } catch (JsonProcessingException e) {
            // 降级处理：如果 JSON 序列化失败，返回最简单的 JSON
            log.warn("[ProductSearchTool] JSON序列化失败，降级处理: {}", e.getMessage());
            return "{\"found\":0,\"products\":[],\"message\":\"" + escapeJson(message) + "\"}";
        }
    }

    /**
     * JSON 字符串转义
     */
    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}
