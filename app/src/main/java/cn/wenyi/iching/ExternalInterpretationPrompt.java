package cn.wenyi.iching;

/** Builds a self-contained prompt that users can paste into another LLM. */
final class ExternalInterpretationPrompt {
    private ExternalInterpretationPrompt() { }

    static String build(DivinationEngine.Reading reading,
                        ClassicTextRepository.ClassicText originalText,
                        ClassicTextRepository.ClassicText changedText) {
        StringBuilder out = new StringBuilder();
        out.append("【问心 · 六爻解卦提示词】\n\n")
                .append("请依据下列已经确定的卦象与《周易》原文进行解读。不要重新起卦，不要修改爻值，也不要杜撰未提供的排盘字段。请区分“排盘事实”和“你的解释”，避免把卦象表述为必然预言。\n\n")
                .append("【所问之事】\n").append(reading.question).append("\n\n")
                .append("【起卦信息】\n")
                .append("解卦方式：").append(reading.isProfessional() ? "专业六爻排盘" : "快速解卦（未排纳甲盘）").append('\n')
                .append("起卦时间：").append(DivinationEngine.timeText(reading.createdAt)).append('\n')
                .append("地点摘要：").append(reading.locationLabel).append('\n')
                .append("随机来源：").append(reading.source).append('\n')
                .append("六爻原始值（初爻到上爻）：");
        for (int i = 0; i < reading.lines.length; i++) {
            if (i > 0) out.append('、');
            out.append(reading.lines[i]);
        }
        out.append("\n动爻：").append(DivinationEngine.movingText(reading)).append("\n\n")
                .append("【本卦】\n")
                .append("第 ").append(reading.original.number).append(" 卦 · ").append(reading.original.name).append('\n')
                .append("卦辞：").append(textOrFallback(originalText == null ? "" : originalText.judgment, reading.original.judgment)).append('\n');
        if (originalText != null && !originalText.greatImage.isEmpty()) out.append("《大象》曰：").append(originalText.greatImage).append('\n');

        out.append("\n【本卦六爻爻辞】\n");
        for (int i = 0; i < 6; i++) {
            out.append(DivinationEngine.lineName(i)).append("〔").append(DivinationEngine.lineType(reading.lines[i])).append("〕：");
            String lineText = originalText == null ? "" : originalText.lineTexts[i];
            out.append(lineText.isEmpty() ? "（经典爻辞缺失）" : lineText).append('\n');
            String smallImage = originalText == null ? "" : originalText.smallImages[i];
            if (!smallImage.isEmpty()) out.append("《象》曰：").append(smallImage).append('\n');
        }

        if (!reading.original.code.equals(reading.changed.code)) {
            out.append("\n【变卦】\n")
                    .append("第 ").append(reading.changed.number).append(" 卦 · ").append(reading.changed.name).append('\n');
            if (changedText != null) {
                if (!changedText.judgment.isEmpty()) out.append("卦辞：").append(changedText.judgment).append('\n');
                if (!changedText.greatImage.isEmpty()) out.append("《大象》曰：").append(changedText.greatImage).append('\n');
            }
        } else {
            out.append("\n【变卦】\n无变卦（无动爻）\n");
        }

        if (reading.isProfessional() && reading.plate != null) appendProfessionalPlate(out, reading);
        else out.append("\n【模式边界】\n本次未生成纳甲、六亲、六神、世应、用神、四柱、旬空和旺衰数据，请不要补算或虚构这些字段。\n");

        out.append("\n【请按以下结构回答】\n")
                .append("1. 核心判断：直接回应所问之事，并说明判断边界。\n")
                .append("2. 卦象总论：结合本卦卦辞与大象。\n")
                .append("3. 动爻解析：逐条引用实际动爻及对应爻辞；无动爻时明确说明。\n")
                .append("4. 变化趋势：说明本卦到变卦的关系。\n")
                .append("5. 行动建议：给出可执行、可验证的下一步。\n")
                .append("6. 风险与边界：说明不确定性；不替代医疗、法律或投资专业意见。\n\n")
                .append("经典版本：").append(ClassicTextRepository.VERSION).append('\n')
                .append("规则版本：").append(reading.ruleVersion);
        return out.toString();
    }

    private static void appendProfessionalPlate(StringBuilder out, DivinationEngine.Reading reading) {
        ProfessionalPlateEngine.Plate plate = reading.plate;
        out.append("\n【专业排盘事实】\n")
                .append("真太阳时：").append(plate.calendar.trueSolarTime).append("（").append(plate.calendar.timeMode).append("）\n")
                .append("四柱：").append(plate.calendar.yearGanZhi).append("年　")
                .append(plate.calendar.monthGanZhi).append("月　")
                .append(plate.calendar.dayGanZhi).append("日　")
                .append(plate.calendar.timeGanZhi).append("时\n")
                .append("月建：").append(plate.calendar.monthBranch)
                .append("　日辰：").append(plate.calendar.dayBranch)
                .append("　旬空：").append(plate.calendar.xunKong).append('\n')
                .append("宫位：").append(plate.palace).append(" · ").append(plate.palaceStage)
                .append("　宫五行：").append(plate.palaceElement).append('\n')
                .append("世爻：").append(plate.shiLine).append("爻　应爻：").append(plate.yingLine).append("爻\n")
                .append("用神状态：").append(reading.useGodConfirmed?(reading.useGodManuallySelected?"用户已确认":"系统高置信度推荐"):"待用户确认的初步候选").append('\n')
                .append("本次用神：").append(reading.selectedUseGod)
                .append("　系统推荐：").append(plate.useGod.primary)
                .append("　辅看：").append(plate.useGod.secondary).append('\n')
                .append("分析重点：").append(plate.useGod.focus).append('\n')
                .append("问意证据：").append(plate.useGod.evidence).append("　置信度：").append(Math.round(plate.useGod.confidence*100)).append("%\n")
                .append("用神依据：").append(plate.useGod.basis).append('\n')
                .append("用神落爻：").append(plate.useGod.matchingLines).append("\n\n")
                .append("六爻排盘（上爻在上）：\n");
        for (int i = 5; i >= 0; i--) {
            ProfessionalPlateEngine.Line line = plate.lines[i];
            out.append(DivinationEngine.lineName(i)).append("：")
                    .append(line.spirit).append('　').append(line.relative).append(' ')
                    .append(line.stem).append(line.branch).append(line.element);
            if (!line.marker().isEmpty()) out.append('　').append(line.marker());
            out.append("　").append(line.strengthLevel).append("〔").append(line.strengthScore).append("〕")
                    .append("（").append(line.strengthFactors).append("）");
            if (line.moving) out.append("　动→").append(line.changedRelative).append(' ')
                    .append(line.changedStem).append(line.changedBranch).append(line.changedElement);
            out.append('\n');
        }
    }

    private static String textOrFallback(String text, String fallback) {
        return text == null || text.isEmpty() ? fallback : text;
    }
}
