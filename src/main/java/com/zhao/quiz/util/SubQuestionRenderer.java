package com.zhao.quiz.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;

public class SubQuestionRenderer {

    private static final ObjectMapper mapper = new ObjectMapper();

    public static String render(String subJson, int questionId) {
        if (subJson == null || subJson.trim().isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        try {
            List<Map<String, Object>> subs = mapper.readValue(subJson, List.class);
            for (int i = 0; i < subs.size(); i++) {
                Map<String, Object> sub = subs.get(i);
                String content = (String) sub.get("sub");
                String type = (String) sub.get("type");
                String opa = (String) sub.get("opa");
                String opb = (String) sub.get("opb");
                String opc = (String) sub.get("opc");
                String opd = (String) sub.get("opd");

                sb.append("<div class=\"sub-q-block\" style=\"margin-bottom:16px; padding:12px; background:#f8fafc; border-radius:8px; border:1px solid #e2e8f0;\">");
                sb.append("<p class=\"sub-q-title\" style=\"margin:0 0 10px; font-weight:600; color:#334155;\">小问 ").append(i + 1).append("：").append(escapeHtml(content)).append("</p>");

                String inputName = "optionsSelect" + questionId + "_" + i;

                if ("x".equals(type)) {
                    sb.append(renderRadio(inputName, "A", opa));
                    sb.append(renderRadio(inputName, "B", opb));
                    if (opc != null && !opc.isEmpty()) sb.append(renderRadio(inputName, "C", opc));
                    if (opd != null && !opd.isEmpty()) sb.append(renderRadio(inputName, "D", opd));
                } else if ("y".equals(type)) {
                    sb.append(renderCheckbox(inputName, "A", opa));
                    sb.append(renderCheckbox(inputName, "B", opb));
                    sb.append(renderCheckbox(inputName, "C", opc));
                    sb.append(renderCheckbox(inputName, "D", opd));
                } else if ("z".equals(type)) {
                    sb.append(renderRadio(inputName, "T", opa != null ? opa : "正确"));
                    sb.append(renderRadio(inputName, "F", opb != null ? opb : "错误"));
                } else {
                    sb.append("<textarea class=\"form-control\" name=\"").append(inputName).append("\" rows=\"3\" placeholder=\"请输入答案\" style=\"width:100%; resize:vertical; border:1px solid #e2e8f0; border-radius:8px; padding:10px; font-size:14px;\"></textarea>");
                }

                sb.append("</div>");
            }
        } catch (Exception e) {
            return "<textarea class=\"form-control\" name=\"optionsSelect" + questionId + "\" rows=\"6\" placeholder=\"请按小问顺序作答\" style=\"width:100%; resize:vertical; border:1px solid #e2e8f0; border-radius:8px; padding:12px; font-size:14px;\"></textarea>";
        }
        return sb.toString();
    }

    public static String renderPreview(String subJson) {
        if (subJson == null || subJson.trim().isEmpty()) {
            return "<div class=\"paper-answer\">暂无组合题小问内容</div>";
        }

        StringBuilder sb = new StringBuilder();
        try {
            List<Map<String, Object>> subs = mapper.readValue(subJson, List.class);
            for (int i = 0; i < subs.size(); i++) {
                Map<String, Object> sub = subs.get(i);
                String content = (String) sub.get("sub");
                String type = (String) sub.get("type");
                String opa = (String) sub.get("opa");
                String opb = (String) sub.get("opb");
                String opc = (String) sub.get("opc");
                String opd = (String) sub.get("opd");
                String answer = (String) sub.get("answer");

                sb.append("<div class=\"paper-sub-question\">");
                sb.append("<div class=\"paper-sub-title\">小问 ").append(i + 1).append("：").append(escapeHtml(content)).append("</div>");
                sb.append("<div class=\"paper-options\">");
                if ("x".equals(type)) {
                    sb.append(renderPreviewOption("A", opa));
                    sb.append(renderPreviewOption("B", opb));
                    sb.append(renderPreviewOption("C", opc));
                    sb.append(renderPreviewOption("D", opd));
                } else if ("y".equals(type)) {
                    sb.append(renderPreviewOption("A", opa));
                    sb.append(renderPreviewOption("B", opb));
                    sb.append(renderPreviewOption("C", opc));
                    sb.append(renderPreviewOption("D", opd));
                } else if ("z".equals(type)) {
                    sb.append(renderPreviewOption("T", opa != null && !opa.isEmpty() ? opa : "正确"));
                    sb.append(renderPreviewOption("F", opb != null && !opb.isEmpty() ? opb : "错误"));
                } else {
                    sb.append("<div class=\"paper-answer\">主观作答题</div>");
                }
                sb.append("</div>");
                sb.append("<div class=\"paper-answer\"><strong>参考答案：</strong>").append(escapeHtml(answer)).append("</div>");
                sb.append("</div>");
            }
        } catch (Exception e) {
            return "<div class=\"paper-answer\">组合题内容解析失败</div>";
        }
        return sb.toString();
    }

    private static String renderRadio(String name, String value, String label) {
        return "<label class=\"do-option\" style=\"margin-bottom:6px;\"><input type=\"radio\" name=\"" + name + "\" value=\"" + value + "\"><span>" + value + ". " + escapeHtml(label) + "</span></label>";
    }

    private static String renderCheckbox(String name, String value, String label) {
        if (label == null || label.isEmpty()) return "";
        return "<label class=\"do-option\" style=\"margin-bottom:6px;\"><input type=\"checkbox\" name=\"" + name + "\" value=\"" + value + "\"><span>" + value + ". " + escapeHtml(label) + "</span></label>";
    }

    private static String renderPreviewOption(String value, String label) {
        if (label == null || label.isEmpty()) {
            return "";
        }
        return "<div class=\"paper-option\"><span class=\"paper-option-key\">" + value + "</span><span>" + escapeHtml(label) + "</span></div>";
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
