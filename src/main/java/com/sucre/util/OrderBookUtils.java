package com.sucre.util;

import com.sucre.dto.Ask;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.function.Function;

public class OrderBookUtils {

    /**
     * 通用方法：计算加权平均成交价
     *
     * @param orders        订单列表（Ask 或 Bid）
     * @param quantity      目标交易量
     * @param priceExtractor 从订单提取 price 的函数
     * @param sizeExtractor  从订单提取 size（字符串）的函数
     * @return 加权平均价格，深度不足返回 null
     */
    public static <T> BigDecimal calculateWeightedAveragePrice(
            List<T> orders,
            BigDecimal quantity,
            Function<T, BigDecimal> priceExtractor,
            Function<T, String> sizeExtractor) {

        if (orders == null || orders.isEmpty() || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }

        BigDecimal remaining = quantity;
        BigDecimal totalCost = BigDecimal.ZERO;

        for (T order : orders) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;

            String sizeStr = sizeExtractor.apply(order);
            if (sizeStr == null || sizeStr.trim().isEmpty()) continue;

            try {
                BigDecimal availableSize = new BigDecimal(sizeStr);
                if (availableSize.compareTo(BigDecimal.ZERO) <= 0) continue;

                BigDecimal takeSize = remaining.min(availableSize);
                BigDecimal price = priceExtractor.apply(order);
                totalCost = totalCost.add(price.multiply(takeSize));
                remaining = remaining.subtract(takeSize);

            } catch (NumberFormatException e) {
                // 日志 or 跳过无效 size
                continue;
            }
        }

        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            return null; // 深度不足
        }

        return totalCost.divide(quantity, 10, RoundingMode.HALF_UP);
    }

    /**
     * 给定预算，计算最多能买入多少 shares（从订单簿吃单）
     *
     * @return 可买入的最大 share 数量（精确到小数），若无法买入返回 null
     */
    public static BigDecimal maxSharesAffordableForAsks(List<Ask> asks, BigDecimal budget) {
        if (budget == null || budget.compareTo(BigDecimal.ZERO) <= 0 || asks == null || asks.isEmpty()) {
            return BigDecimal.ZERO;
        }

        BigDecimal remainingBudget = budget;
        BigDecimal totalShares = BigDecimal.ZERO;

        for (Ask ask : asks) {
            if (remainingBudget.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }

            String sizeStr = ask.getSize();
            BigDecimal price = ask.getPrice();

            if (sizeStr == null || sizeStr.trim().isEmpty() || price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            try {
                BigDecimal size = new BigDecimal(sizeStr);
                if (size.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }

                // 当前订单最多能买多少 shares？
                BigDecimal maxSharesFromThisOrder = remainingBudget.divide(price, 10, RoundingMode.FLOOR);
                BigDecimal takeShares = maxSharesFromThisOrder.min(size);

                totalShares = totalShares.add(takeShares);
                remainingBudget = remainingBudget.subtract(takeShares.multiply(price));

            } catch (NumberFormatException e) {
                // 忽略无效 size
                continue;
            }
        }

        return totalShares;
    }
}