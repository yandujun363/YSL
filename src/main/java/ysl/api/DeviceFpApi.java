// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import ysl.model.Account;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * miHoYo public device-fingerprint client. The endpoint, payload shape and the ext_fields
 * device properties follow Snap.Hutao.Remastered's UserFingerprintService / DeviceFpClient;
 * the resulting value is sent as {@code x-rpc-device_fp} on authenticated XRpc requests,
 * which is what Hutao does to reduce 1034/5003 risk control responses.
 */
public final class DeviceFpApi
{
    private static final Gson BODY_GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private DeviceFpApi()
    {
    }

    /** Requests a fingerprint; {@code existingFingerprint} is reused as the seed when present. */
    public static String fetchFingerprint(String existingFingerprint) throws IOException, InterruptedException
    {
        String device = randomString(UPPER, 12);
        String product = randomString(UPPER, 6);
        Map<String, Object> ext = new LinkedHashMap<>();
        ext.put("proxyStatus", 0);
        ext.put("isRoot", 0);
        ext.put("romCapacity", "512");
        ext.put("deviceName", device);
        ext.put("productName", product);
        ext.put("romRemain", "512");
        ext.put("hostname", "dg02-pool03-kvm87");
        ext.put("screenSize", "1440x2905");
        ext.put("isTablet", 0);
        ext.put("aaid", "");
        ext.put("model", device);
        ext.put("brand", "XiaoMi");
        ext.put("hardware", "qcom");
        ext.put("deviceType", "OP5913L1");
        ext.put("devId", "REL");
        ext.put("serialNumber", "unknown");
        ext.put("sdCapacity", 512215);
        ext.put("buildTime", "1693626947000");
        ext.put("buildUser", "android-build");
        ext.put("simState", 5);
        ext.put("ramRemain", "239814");
        ext.put("appUpdateTimeDiff", 1702604034482L);
        ext.put("deviceInfo", "XiaoMi/" + product
            + "/OP5913L1:13/SKQ1.221119.001/T.118e6c7-5aa23-73911:user/release-keys");
        ext.put("vaid", "");
        ext.put("buildType", "user");
        ext.put("sdkVersion", "34");
        ext.put("ui_mode", "UI_MODE_TYPE_NORMAL");
        ext.put("isMockLocation", 0);
        ext.put("cpuType", "arm64-v8a");
        ext.put("isAirMode", 0);
        ext.put("ringMode", 2);
        ext.put("chargeStatus", 1);
        ext.put("manufacturer", "XiaoMi");
        ext.put("emulatorStatus", 0);
        ext.put("appMemory", "512");
        ext.put("osVersion", "14");
        ext.put("vendor", "unknown");
        ext.put("accelerometer", "1.4883357x7.1712894x6.2847486");
        ext.put("sdRemain", 239600);
        ext.put("buildTags", "release-keys");
        ext.put("packageName", "com.mihoyo.hyperion");
        ext.put("networkType", "WiFi");
        ext.put("oaid", "");
        ext.put("debugStatus", 1);
        ext.put("ramCapacity", "469679");
        ext.put("magnetometer", "20.081251x-27.487501x2.1937501");
        ext.put("display", product + "_13.1.0.181(CN01)");
        ext.put("appInstallTimeDiff", 1688455751496L);
        ext.put("packageVersion", "2.20.1");
        ext.put("gyroscope", "0.030226856x0.014647375x0.010652636");
        ext.put("batteryStatus", 100);
        ext.put("hasKeyboard", 0);
        ext.put("board", "taro");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("device_id", randomString(LOWER, 16));
        body.put("bbs_device_id", PassportApi.deviceId36());
        body.put("seed_id", UUID.randomUUID().toString());
        body.put("seed_time", Long.toString(System.currentTimeMillis()));
        body.put("platform", "2");
        body.put("device_fp", existingFingerprint == null || existingFingerprint.isBlank()
            ? randomString(LOWER, 13) : existingFingerprint.trim());
        body.put("app_name", "bbs_cn");
        body.put("ext_fields", BODY_GSON.toJson(ext));

        String bodyJson = BODY_GSON.toJson(body);
        HttpRequest request = Http.builder(Endpoints.cnDeviceFp())
            .header("User-Agent", PassportApi.CN_WINDOWS_UA)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
            .build();

        JsonObject root = Http.sendJson(request, "获取设备指纹");
        JsonObject data = Http.dataObject(root, "获取设备指纹");
        String fingerprint = JsonValues.str(data, "device_fp");
        if (fingerprint.isBlank())
        {
            throw new IOException("获取设备指纹失败：响应中没有 device_fp");
        }

        return fingerprint;
    }

    /** Adds x-rpc-device_fp when the account has a fingerprint. */
    public static HttpRequest.Builder applyDeviceFp(HttpRequest.Builder builder, Account account)
    {
        if (account != null && account.deviceFp != null && !account.deviceFp.isBlank())
        {
            builder.header("x-rpc-device_fp", account.deviceFp.trim());
        }

        return builder;
    }

    private static String randomString(String alphabet, int length)
    {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++)
        {
            builder.append(alphabet.charAt(RANDOM.nextInt(alphabet.length())));
        }

        return builder.toString();
    }
}
