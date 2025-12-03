package com.sucre.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PolymarketArbitrageCalculator {

    // 👇 新增：套利计算方法（可被多次调用）
    public static BigDecimal calculateArbitrageAndReturnRateByQuantity(
            BigDecimal ta,      // YES 数量
            BigDecimal tb,      // NO 数量
            BigDecimal pYes,    // YES 成交均价
            BigDecimal pNo,     // NO 成交均价
            StringBuilder sb) {

        // 总成本 = ta * pYes + tb * pNo
        BigDecimal totalCost = ta.multiply(pYes).add(tb.multiply(pNo));

        // 保证回报 = min(ta, tb)
        BigDecimal guaranteedReturn = ta.min(tb);

        // 利润 = guaranteedReturn - totalCost
        BigDecimal profit = guaranteedReturn.subtract(totalCost);

        // 收益率 = profit / totalCost （注意除零）
        BigDecimal rate;
        if (totalCost.compareTo(BigDecimal.ZERO) <= 0) {
            rate = BigDecimal.valueOf(Double.NEGATIVE_INFINITY);
        } else {
            // 保留足够精度（如 10 位），后续可四舍五入显示
            rate = profit.divide(totalCost, 10, RoundingMode.HALF_UP);
        }

        // --- 日志输出（转为 double 仅用于格式化，不影响计算）---
        BigDecimal costYes = ta.multiply(pYes);
        BigDecimal costNo = tb.multiply(pNo);

        sb.append(String.format("买入数量: Yes=%.0f, No=%.0f\n", ta.doubleValue(), tb.doubleValue()));
        sb.append(String.format("成交均价: Yes=%.6f, No=%.6f\n", pYes.doubleValue(), pNo.doubleValue()));
        sb.append(String.format("花费金额: Yes=$%.4f, No=$%.4f\n", costYes.doubleValue(), costNo.doubleValue())); // 👈 新增这一行
        sb.append(String.format("总成本: $%.4f\n", totalCost.doubleValue()));
        sb.append(String.format("保证回报: $%.4f\n", guaranteedReturn.doubleValue()));
        sb.append("----------------------------------------\n");
        sb.append(String.format("无风险利润: $%.4f (%.4f%%)\n",
                profit.doubleValue(),
                rate.multiply(BigDecimal.valueOf(100)).doubleValue()));

        return rate; // 返回 BigDecimal 用于精确比较
    }
}