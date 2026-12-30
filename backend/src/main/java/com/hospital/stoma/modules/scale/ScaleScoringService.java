package com.hospital.stoma.modules.scale;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 量表计分与阈值规则匹配：全部读取数据库已确认配置，代码中不写死任何临床阈值。 */
@Service
public class ScaleScoringService {
    private final Db db;

    public ScaleScoringService(Db db) {
        this.db = db;
    }

    public Map<String, Object> score(Long scaleId, List<Map<String, Object>> answers) {
        Map<String, Object> scale = db.one("SELECT * FROM scale WHERE id=? AND deleted=0", scaleId);
        if (scale == null) throw BizException.notFound("量表不存在");
        if (!"CONFIRMED".equals(scale.get("configStatus"))) {
            throw new BizException(ErrorCode.SCALE_CONFIG_PENDING, "当前量表配置待医护确认");
        }
        List<Map<String, Object>> items = db.list("SELECT * FROM scale_item WHERE scale_id=? AND deleted=0 ORDER BY item_no, id", scaleId);
        if (items.isEmpty()) throw new BizException(ErrorCode.SCALE_CONFIG_PENDING, "当前量表配置待医护确认");
        List<Map<String, Object>> options = db.list("SELECT * FROM scale_option WHERE scale_id=? AND deleted=0 ORDER BY sort_order, id", scaleId);
        Map<Long, Map<String, Object>> optionById = new LinkedHashMap<>();
        for (Map<String, Object> o : options) optionById.put(Db.asLong(o.get("id")), o);

        Map<Long, Map<String, Object>> answerByItem = new LinkedHashMap<>();
        if (answers != null) {
            for (Map<String, Object> a : answers) {
                Long itemId = Db.asLong(a.get("itemId"));
                if (itemId != null) answerByItem.put(itemId, a);
            }
        }

        BigDecimal total = BigDecimal.ZERO;
        Map<String, BigDecimal> dims = new LinkedHashMap<>();
        List<Map<String, Object>> answerRows = new ArrayList<>();
        for (Map<String, Object> item : items) {
            Long itemId = Db.asLong(item.get("id"));
            int itemNo = Db.asInt(item.get("itemNo")) == null ? 0 : Db.asInt(item.get("itemNo"));
            boolean required = Db.asInt(item.get("requiredFlag")) == null || Db.asInt(item.get("requiredFlag")) == 1;
            Map<String, Object> ans = answerByItem.get(itemId);
            Long optionId = ans == null ? null : Db.asLong(ans.get("optionId"));
            String textAnswer = ans == null ? null : (ans.get("textAnswer") == null ? null : String.valueOf(ans.get("textAnswer")).trim());
            if (optionId == null && (textAnswer == null || textAnswer.isEmpty())) {
                if (required) {
                    Map<String, Object> missing = new LinkedHashMap<>();
                    missing.put("itemId", itemId);
                    missing.put("itemNo", itemNo);
                    missing.put("questionText", item.get("questionText"));
                    throw new BizException(ErrorCode.SCALE_INCOMPLETE, "尚有未作答题目，请完成后提交", missing);
                }
                continue;
            }
            BigDecimal score = BigDecimal.ZERO;
            String optionTextSnap = null;
            if (optionId != null) {
                Map<String, Object> option = optionById.get(optionId);
                if (option == null || !itemId.equals(Db.asLong(option.get("scaleItemId")))) {
                    throw BizException.badRequest("第 " + itemNo + " 题所选选项无效");
                }
                score = new BigDecimal(String.valueOf(option.get("score")));
                optionTextSnap = String.valueOf(option.get("optionText"));
            }
            total = total.add(score);
            String dimCode = item.get("dimensionCode") == null ? null : String.valueOf(item.get("dimensionCode"));
            if (dimCode != null && !dimCode.isBlank()) {
                dims.merge(dimCode, score, BigDecimal::add);
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("scaleItemId", itemId);
            row.put("scaleOptionId", optionId);
            row.put("optionTextSnap", optionTextSnap);
            row.put("score", score);
            row.put("textAnswer", textAnswer);
            answerRows.add(row);
        }

        List<Map<String, Object>> rules = db.list("SELECT * FROM scale_score_rule WHERE scale_id=? AND deleted=0 AND config_status='CONFIRMED' " +
                "ORDER BY priority DESC, id ASC", scaleId);
        if (rules.isEmpty()) {
            throw new BizException(ErrorCode.SCALE_CONFIG_PENDING, "当前量表配置待医护确认");
        }
        Map<String, Object> matched = null;
        for (Map<String, Object> rule : rules) {
            BigDecimal value = "DIMENSION".equals(rule.get("ruleScope"))
                    ? dims.getOrDefault(rule.get("dimensionCode") == null ? "" : String.valueOf(rule.get("dimensionCode")), BigDecimal.ZERO)
                    : total;
            if (matches(rule, value)) {
                matched = rule;
                break;
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("scaleId", scaleId);
        result.put("scaleName", scale.get("scaleName"));
        result.put("scaleVersion", Db.asInt(scale.get("version")) == null ? 1 : Db.asInt(scale.get("version")));
        result.put("totalScore", total);
        result.put("dimensionScores", dims);
        result.put("answers", answerRows);
        if (matched != null) {
            result.put("matchedRuleId", Db.asLong(matched.get("id")));
            result.put("riskLevel", matched.get("riskLevel"));
            result.put("suggestHuman", Db.asInt(matched.get("suggestHuman")) == null ? 0 : Db.asInt(matched.get("suggestHuman")));
            result.put("tipText", matched.get("tipText"));
        } else {
            result.put("matchedRuleId", null);
            result.put("riskLevel", "NORMAL");
            result.put("suggestHuman", 0);
            result.put("tipText", "暂未匹配到特定提示，请继续关注身体变化，如有不适及时联系医护人员。");
        }
        return result;
    }

    private boolean matches(Map<String, Object> rule, BigDecimal value) {
        if (value == null) value = BigDecimal.ZERO;
        BigDecimal min = new BigDecimal(String.valueOf(rule.get("thresholdMin")));
        BigDecimal max = rule.get("thresholdMax") == null ? null : new BigDecimal(String.valueOf(rule.get("thresholdMax")));
        String op = String.valueOf(rule.get("compareOp"));
        return switch (op) {
            case "GT" -> value.compareTo(min) > 0;
            case "GTE" -> value.compareTo(min) >= 0;
            case "LT" -> value.compareTo(min) < 0;
            case "LTE" -> value.compareTo(min) <= 0;
            case "BETWEEN" -> max != null && value.compareTo(min) >= 0 && value.compareTo(max) <= 0;
            default -> false;
        };
    }
}