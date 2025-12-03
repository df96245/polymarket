package com.sucre.notify;

import com.alibaba.fastjson2.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class FeishuBot {

    private static final String WEBHOOK_URL = "https://open.feishu.cn/open-apis/bot/v2/hook/c2d3f1aa-3033-4086-8da4-f96b20461c7a";

    public static void sendMessage(String message) throws Exception {
        URL url = new URL(WEBHOOK_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setDoOutput(true);

        // 使用 Fastjson2 构建 JSON
        JSONObject content = new JSONObject();
        content.put("text", message);

        JSONObject json = new JSONObject();
        json.put("msg_type", "text");
        json.put("content", content);

        // 注意：Fastjson2 使用 toJSONString() 而不是 toString()
        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = json.toJSONString().getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        int responseCode = conn.getResponseCode();
        System.out.println("Response Code : " + responseCode);

        if (responseCode == HttpURLConnection.HTTP_OK) {
            System.out.println("Message sent successfully.");
        } else {
            System.out.println("Failed to send message.");
        }
    }

    public static void main(String[] args) {
        try {
            sendMessage("这是一个测试消息（Fastjson2 版）！");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}