package com.sucre;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.sucre.dto.Ask;

import java.io.*;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

public class PolymarketDualMarketFetcher {

    // 代理设置（如不需要，设为 null）
    private static final Proxy PROXY = new Proxy(
            Proxy.Type.HTTP,
            new InetSocketAddress("127.0.0.1", 7897)
    );

    private static final String FDV_TOKEN ="108054592060808479303370270554306028883916458239782628449790057811735078958789";
    private static final String AIR_DROP_TOKEN = "27883764370315616702272351726454432090929880995587991470626045704871419241763";

    public static List<Ask> getBids() throws Exception {
        System.out.println("\n🔍 正在获取 airdrop事件 市场订单簿...");

        JSONObject airdropBook = fetchAirdropBook(AIR_DROP_TOKEN);
        List<Ask> airdropBids = airdropBook.getJSONArray("bids").toJavaList(Ask.class);
        if (airdropBids == null || airdropBids.isEmpty()) {
            System.out.println("  ❌ Airdrop 无 airdropBids 数据");
            return null;
        }

        List<Ask> top3AirdropBids = airdropBids.stream()
                .filter(bid -> bid != null && bid.getPrice() != null)
                .sorted(Comparator.comparing(Ask::getPrice).reversed()) // 从大到小
                .limit(5)
                .collect(Collectors.toList());

        top3AirdropBids.stream().forEach(bid-> bid.setPrice( BigDecimal.ONE.subtract(bid.getPrice())));
        return top3AirdropBids;
    }

    public static List<Ask> getAsks() throws Exception {
        System.out.println("🚀 开始采集 FDV 和 Airdrop 市场数据...\n");

        // 2. 获取 Airdrop 市场的订单簿（包含 airdropBids/fdvAsks）
        System.out.println("\n🔍 正在获取 fdv事件 市场订单簿...");
        JSONObject fdvBook = fetchAirdropBook(FDV_TOKEN);
        if (fdvBook == null) {
            System.out.println("  ❌ 无法获取 fdv事件 订单簿");
            return null;
        }

        List<Ask> fdvAsks  = fdvBook.getJSONArray("asks").toJavaList(Ask.class);
        if (fdvAsks == null || fdvAsks.isEmpty()) {
            System.out.println("  ❌ fdvBook 无 fdvAsks 数据");
            return null;
        }

        List<Ask> top3FdvAsks = fdvAsks.stream()
                .sorted(Comparator.comparing(ask -> ask.getPrice())) // 从小到大
                .limit(5)
                .collect(Collectors.toList());
        return top3FdvAsks;
    }


    // 获取 Airdrop 市场的完整订单簿（通过 /books 批量接口）

    public static JSONObject fetchAirdropBook(String tokenId) throws Exception {
        // 构造请求体：直接是一个 JSONArray
        JSONArray requestBody = new JSONArray();

        JSONObject tokenObj = new JSONObject();
        tokenObj.put("token_id", tokenId);
        requestBody.add(tokenObj);

        String jsonPayload = requestBody.toJSONString();

        // 打印请求体（可选）
        System.out.println("🚀 请求体: " + jsonPayload);

        // 发送请求的逻辑保持不变...
        String urlStr = "https://clob.polymarket.com/books";
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection(PROXY);
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("User-Agent", "Mozilla/5.0");
        conn.setConnectTimeout(10_000);
        conn.setReadTimeout(15_000);
        conn.setDoOutput(true);

        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = jsonPayload.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        if (conn.getResponseCode() != 200) {
            throw new RuntimeException("Airdrop books API error: " + conn.getResponseCode());
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) response.append(line);

            JSONArray books = JSON.parseArray(response.toString());
            if (books.isEmpty()) return null;
            return books.getJSONObject(0); // 只有一个 market
        }
    }


}