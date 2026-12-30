package com.hospital.stoma.common;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfGState;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/** 康复报告 PDF 生成（内嵌中文字体，含固定免责声明与查看人水印）。 */
@Service
public class PdfService {

    private volatile BaseFont cachedBaseFont;

    /** 优先内嵌 classpath 字体，其次系统常见中文字体，最后回退到 PDF 内置 CJK 字体。 */
    private BaseFont loadBaseFont() throws Exception {
        if (cachedBaseFont != null) return cachedBaseFont;
        try (InputStream in = PdfService.class.getResourceAsStream("/fonts/simhei.ttf")) {
            if (in != null) {
                byte[] bytes = in.readAllBytes();
                cachedBaseFont = BaseFont.createFont("simhei.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, bytes, null);
                return cachedBaseFont;
            }
        } catch (Exception ignored) {
            // 继续尝试系统字体
        }
        String[] systemFonts = {
                "C:/Windows/Fonts/simhei.ttf", "C:/Windows/Fonts/simsun.ttc,0", "C:/Windows/Fonts/msyh.ttc,0",
                "/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc,0", "/usr/share/fonts/truetype/arphic/uming.ttc,0",
                "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc,0"
        };
        for (String path : systemFonts) {
            try {
                String filePath = path.contains(",") ? path.substring(0, path.indexOf(',')) : path;
                if (!Files.exists(Path.of(filePath))) continue;
                cachedBaseFont = BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                return cachedBaseFont;
            } catch (Exception ignored) {
                // 尝试下一个
            }
        }
        cachedBaseFont = BaseFont.createFont("STSong-Light", "UniGB-UCS2-H", BaseFont.NOT_EMBEDDED);
        return cachedBaseFont;
    }

    public byte[] renderRehabReport(Map<String, Object> patient, Map<String, Object> report,
                                    List<Map<String, Object>> trend, String viewerName, String watermarkText) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 48, 48, 56, 56);
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            doc.open();

            BaseFont bf = loadBaseFont();
            Font titleFont = new Font(bf, 18, Font.BOLD, new Color(15, 123, 108));
            Font headFont = new Font(bf, 12, Font.BOLD, new Color(23, 37, 42));
            Font bodyFont = new Font(bf, 10, Font.NORMAL, new Color(40, 50, 55));
            Font smallFont = new Font(bf, 8, Font.NORMAL, new Color(110, 120, 125));

            Paragraph title = new Paragraph("造口术后康复报告", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(8);
            doc.add(title);

            Paragraph sub = new Paragraph("重庆医科大学附属第一医院 胃肠外科/造口门诊", smallFont);
            sub.setAlignment(Element.ALIGN_CENTER);
            sub.setSpacingAfter(16);
            doc.add(sub);

            doc.add(new Paragraph("一、患者基本信息", headFont));
            doc.add(new Paragraph("患者姓名：" + safe(patient.get("patientName"))
                    + "    性别：" + genderLabel(patient.get("gender"))
                    + "    病种：" + diseaseLabel(patient.get("diseaseCode")), bodyFont));
            doc.add(new Paragraph("出院日期（D0）：" + safe(patient.get("dischargeDate"))
                    + "    联系电话：" + safe(patient.get("phoneMasked")), bodyFont));
            doc.add(new Paragraph("报告编号：" + safe(report.get("reportNo"))
                    + "    生成时间：" + formatTime(report.get("generatedAt")), bodyFont));
            doc.add(new Paragraph(" ", bodyFont));

            doc.add(new Paragraph("二、随访完成情况", headFont));
            doc.add(new Paragraph("计划随访总数：" + safe(report.get("totalPlanCount"))
                    + "    已完成随访数：" + safe(report.get("completedCount"))
                    + "    按时完成率：" + safe(report.get("ontimeRate")) + "%", bodyFont));
            doc.add(new Paragraph("统计周期：" + safe(report.get("periodStart")) + " 至 " + safe(report.get("periodEnd")), bodyFont));
            doc.add(new Paragraph(" ", bodyFont));

            doc.add(new Paragraph("三、各时点量表总分趋势（仅作健康管理参考，不含诊断结论）", headFont));
            PdfPTable table = new PdfPTable(new float[]{1.1f, 1.2f, 1.2f, 1f, 1.4f});
            table.setWidthPercentage(100);
            table.setSpacingBefore(6);
            addHead(table, "时点", headFont);
            addHead(table, "计划日期", headFont);
            addHead(table, "提交时间", headFont);
            addHead(table, "总分", headFont);
            addHead(table, "提示等级", headFont);
            if (trend == null || trend.isEmpty()) {
                PdfPCell cell = new PdfPCell(new Phrase("暂无已完成的随访记录", bodyFont));
                cell.setColspan(5);
                cell.setPadding(8);
                table.addCell(cell);
            } else {
                for (Map<String, Object> row : trend) {
                    addCell(table, safe(row.get("timepointName")), bodyFont);
                    addCell(table, safe(row.get("planDate")), bodyFont);
                    addCell(table, safe(row.get("submitTime")), bodyFont);
                    addCell(table, safe(row.get("totalScore")), bodyFont);
                    addCell(table, riskLabel(row.get("riskLevel")), bodyFont);
                }
            }
            doc.add(table);
            doc.add(new Paragraph(" ", bodyFont));
            doc.add(new Paragraph("四、说明", headFont));
            doc.add(new Paragraph("1. 本报告基于患者随访自评/代录量表结果自动汇总，仅展示随访完成情况与总分变化趋势，不构成医学诊断或治疗意见。", bodyFont));
            doc.add(new Paragraph("2. 如出现剧烈腹痛、大出血、晕厥、造口颜色异常等情况，请立即线下就医或拨打 120。", bodyFont));
            doc.add(new Paragraph("3. 报告查看人：" + (viewerName == null ? "授权用户" : viewerName), smallFont));

            // 页面水印（底层）
            PdfContentByte cb = writer.getDirectContentUnder();
            PdfGState gs = new PdfGState();
            gs.setFillOpacity(0.12f);
            cb.saveState();
            cb.setGState(gs);
            cb.beginText();
            cb.setColorFill(new Color(15, 123, 108));
            cb.setFontAndSize(bf, 22);
            String wm = watermarkText == null || watermarkText.isBlank()
                    ? "仅供健康管理参考，不作诊疗依据" : watermarkText;
            cb.showTextAligned(Element.ALIGN_CENTER, wm, 298, 520, 35);
            cb.setFontAndSize(bf, 14);
            cb.showTextAligned(Element.ALIGN_CENTER, wm, 298, 340, 35);
            cb.showTextAligned(Element.ALIGN_CENTER, "查看人：" + (viewerName == null ? "授权用户" : viewerName)
                    + "  " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")), 298, 180, 35);
            cb.endText();
            cb.restoreState();

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("PDF 生成失败", e);
        }
    }

    private void addHead(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(6);
        cell.setBackgroundColor(new Color(232, 242, 238));
        table.addCell(cell);
    }

    private void addCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(6);
        table.addCell(cell);
    }

    private String safe(Object v) {
        return v == null ? "-" : String.valueOf(v);
    }

    private String diseaseLabel(Object v) {
        String s = v == null ? "" : String.valueOf(v).trim();
        if (s.isEmpty()) return "未登记";
        return switch (s.toUpperCase()) {
            case "COLORECTAL", "COLORECTAL_CANCER" -> "结直肠癌";
            case "GASTRIC_CANCER" -> "胃癌";
            case "BLADDER_CANCER" -> "膀胱癌";
            case "STOMACH" -> "胃部疾病";
            case "UROLOGY" -> "泌尿系统疾病";
            case "OTHER" -> "其他";
            default -> s;
        };
    }

    private String genderLabel(Object v) {
        String s = v == null ? "" : String.valueOf(v);
        return switch (s) {
            case "M" -> "男";
            case "F" -> "女";
            default -> "未知";
        };
    }

    private String riskLabel(Object v) {
        String s = v == null ? "" : String.valueOf(v);
        return switch (s) {
            case "GOOD" -> "良好";
            case "NORMAL" -> "一般";
            case "ATTENTION" -> "需关注";
            case "HIGH" -> "高风险提示";
            default -> "-";
        };
    }

    private String formatTime(Object v) {
        if (v == null) return "-";
        String s = String.valueOf(v).replace('T', ' ');
        return s.length() > 19 ? s.substring(0, 19) : s;
    }
}