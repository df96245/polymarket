package com.sucre.task;

import com.sucre.calculator.PolymarketArbitrageCalculator;
import com.sucre.PolymarketDualMarketFetcher;
import com.sucre.dto.Ask;
import com.sucre.dto.OptimalAllocation;
import com.sucre.notify.FeishuBot;
import com.sucre.util.OrderBookUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

@Component
public class PolymarketTask {

    @Scheduled(fixedRate = 3 * 60 * 1000) // 单位：毫秒
    public void collectMarketData() {
        System.out.println("🕒 [" + LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + "] 开始采集市场数据...");

        try {
            System.out.println("🔍 获取市场数据...");
            BigDecimal targetRate=new BigDecimal(0.07);
            //总共预算
            BigDecimal tradePriceTotal =new BigDecimal(3000);

            StringBuilder sb = new StringBuilder();
            // --- 获取 Airdrop No 价格 ---
            List<Ask> bids = PolymarketDualMarketFetcher.getBids();
            // --- 获取 FDV >1B 价格 ---
            List<Ask> asks = PolymarketDualMarketFetcher.getAsks();

//            double pNo=bids.get(1).getPrice().doubleValue();

            OptimalAllocation optimalAllocation = findOptimalAllocationByBudget(asks, bids, tradePriceTotal);

            sb.append("\n📊 市场价格 (基于实际深度):\n");

            if (optimalAllocation.getReturnRate().compareTo(targetRate)>0){
                FeishuBot.sendMessage(optimalAllocation.getLog());
            }

        } catch (Exception e) {
            System.err.println("❌ 采集失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static OptimalAllocation findOptimalAllocationByBudget(
            List<Ask> asks,
            List<Ask> bids,
            BigDecimal totalBudget) { // e.g., new BigDecimal("3000")

        // 排序
        asks.sort(Comparator.comparing(Ask::getPrice));
        bids.sort(Comparator.comparing(Ask::getPrice));

        BigDecimal bestReturnRate = BigDecimal.valueOf(-1); // 初始为负
        BigDecimal bestTa = BigDecimal.ZERO;
        BigDecimal bestTb = BigDecimal.ZERO;
        StringBuilder bestLog = new StringBuilder();

        // 估算最大可能 shares（保守估计：最低价 0.01，则最多 3000/0.01 = 300,000 shares）
        // 但实际订单深度有限，我们设个合理上限，比如 10,000
        int maxShares = 10000;
        int step = 10;

        for (int taInt = 0; taInt <= maxShares; taInt += step) {
            BigDecimal ta = new BigDecimal(taInt);

            // 计算买 ta shares YES 的成本
            BigDecimal pYes = OrderBookUtils.calculateWeightedAveragePrice(
                    asks,
                    ta,
                    ask -> ask.getPrice(),
                    ask -> ask.getSize()
            );
            if (pYes == null) continue;

            BigDecimal costYes = ta.multiply(pYes);
            if (costYes.compareTo(totalBudget) > 0) break; // 超预算，后续更大，可提前退出

            BigDecimal remainingBudget = totalBudget.subtract(costYes);

            // 用剩余预算买尽可能多的 NO shares tb=可购买NO的数量
            BigDecimal tb = OrderBookUtils.maxSharesAffordableForAsks(bids, remainingBudget);

            if (tb == null || tb.compareTo(BigDecimal.ZERO) <= 0) continue;

            // 计算 tb 的加权均价（用于日志和验证）
            BigDecimal pNo = OrderBookUtils.calculateWeightedAveragePrice(
                    bids,
                    tb,
                    bid -> bid.getPrice(),
                    bid -> bid.getSize()
            );
            if (pNo == null) continue;

            // 总成本
            BigDecimal totalCost = costYes.add(tb.multiply(pNo));
            if (totalCost.compareTo(totalBudget) > 0) continue;

            StringBuilder sb = new StringBuilder();
            BigDecimal rate = PolymarketArbitrageCalculator.calculateArbitrageAndReturnRateByQuantity(ta, tb, pYes, pNo, sb);

            if (rate.compareTo(BigDecimal.ZERO) > 0 && rate.compareTo(bestReturnRate) > 0) {
                bestReturnRate = rate;
                bestTa = ta;
                bestTb = tb;
                bestLog = new StringBuilder(sb);
            }
        }

        return new OptimalAllocation(
                bestTa.intValue(),
                bestTb.intValue(),
                bestReturnRate,
                bestLog.toString());
    }
}