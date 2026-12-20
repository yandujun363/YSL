// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import ysl.model.Account;
import ysl.model.DailyNote;
import ysl.model.SignInfo;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * CN real-time notes and community check-in. Request shapes are adapted from
 * Snap.Hutao.Remastered's GameRecordClient and SignInClient. Overseas notes and sign-in are
 * intentionally not implemented.
 */
public final class GameRecordApi
{
    public static final String SIGN_ACTIVITY_ID = "e202311201442471";
    private static final String WEB_STATIC_REFERER = "https://webstatic.mihoyo.com";
    private static final Gson BODY_GSON = new GsonBuilder().disableHtmlEscaping().create();

    private GameRecordApi()
    {
    }


    /** Result of the binding genAuthKey endpoint used to query wish history without a URL. */
    public static final class GachaAuthKey
    {
        public final String authKey;
        public final int authKeyVersion;
        public final int signType;

        public GachaAuthKey(String authKey, int authKeyVersion, int signType)
        {
            this.authKey = authKey;
            this.authKeyVersion = authKeyVersion;
            this.signType = signType;
        }
    }

    /**
     * Generates a short-lived gacha authkey from the CN account's SToken for its bound game
     * role. This mirrors Hutao's BindingClient2.GenerateAuthenticationKeyAsync and
     * GachaLogQuerySTokenProvider, which is the only supported way to fetch wish history
     * without asking the user to copy a URL that the game no longer exposes.
     */
    public static GachaAuthKey createCnGachaAuthKey(Account account) throws IOException, InterruptedException
    {
        String uid = requireCnRole(account, "获取祈愿记录");
        if (account.stoken == null || account.stoken.isBlank()
            || account.aid == null || account.aid.isBlank()
            || account.mid == null || account.mid.isBlank())
        {
            throw new IOException("账户缺少 SToken / aid / mid，请先重新登录");
        }

        int gameUid;
        try
        {
            gameUid = Integer.parseInt(uid);
        }
        catch (NumberFormatException ex)
        {
            throw new IOException("游戏 UID 不是有效数字：" + uid);
        }

        String region = account.effectiveGameRegion();
        if (!region.startsWith("cn_"))
        {
            throw new IOException("目前仅支持通过国服账户自动获取祈愿记录");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("auth_appid", "webview_gacha");
        body.put("game_biz", "hk4e_cn");
        body.put("game_uid", gameUid);
        body.put("region", region);
        String bodyJson = BODY_GSON.toJson(body);

        HttpRequest request = DeviceFpApi.applyDeviceFp(Http.builder(Endpoints.cnGenGachaAuthKey()), account)
            .header("User-Agent", PassportApi.CN_WINDOWS_UA)
            .header("Accept", "application/json")
            .header("x-rpc-app_version", PassportApi.CN_APP_VERSION)
            .header("x-rpc-client_type", "5")
            .header("x-rpc-device_id", deviceId())
            .header("Cookie", Cookies.cnSTokenCookie(account))
            .header("DS", DataSigner.signGen1(DataSigner.SALT_CN_LK2))
            .header("Referer", "https://app.mihoyo.com")
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
            .build();

        JsonObject root = Http.sendJson(request, "生成祈愿记录访问密钥");
        JsonObject data = Http.dataObject(root, "生成祈愿记录访问密钥");
        String authKey = JsonValues.str(data, "authkey");
        if (authKey.isBlank())
        {
            throw new IOException("生成祈愿记录访问密钥失败：响应中没有 authkey");
        }

        return new GachaAuthKey(authKey,
            JsonValues.integer(data, "authkey_ver", 1),
            JsonValues.integer(data, "sign_type", 2));
    }

    public static DailyNote fetchCnDailyNote(Account account) throws IOException, InterruptedException
    {
        String uid = requireCnRole(account, "实时便笺");
        if (account.cookieToken == null || account.cookieToken.isBlank()
            || account.ltoken == null || account.ltoken.isBlank())
        {
            throw new IOException("账户缺少 CookieToken 或 LToken，请先刷新登录状态");
        }

        String region = account.effectiveGameRegion();
        String query = "role_id=" + encode(uid) + "&server=" + encode(region);
        String ds = DataSigner.signGen2(DataSigner.SALT_CN_X4, false, "", query);

        HttpRequest request = DeviceFpApi.applyDeviceFp(Http.builder(Endpoints.cnDailyNote() + "?" + query), account)
            .header("User-Agent", PassportApi.CN_WINDOWS_UA)
            .header("Accept", "application/json")
            .header("x-rpc-app_version", PassportApi.CN_APP_VERSION)
            .header("x-rpc-client_type", "5")
            .header("x-rpc-device_id", deviceId())
            .header("x-rpc-tool_verison", "v5.0.1-ys")
            .header("Cookie", Cookies.cnCookieTokenAndLTokenCookie(account))
            .header("DS", ds)
            .header("Referer", WEB_STATIC_REFERER)
            .GET()
            .build();

        JsonObject root = Http.sendJson(request, "获取实时便笺");
        JsonObject data = Http.dataObject(root, "获取实时便笺");
        DailyNote note = new DailyNote();
        note.currentResin = JsonValues.integer(data, "current_resin", 0);
        note.maxResin = JsonValues.integer(data, "max_resin", 0);
        note.resinRecoverySeconds = JsonValues.longValue(data, "resin_recovery_time", 0L);
        note.finishedTasks = JsonValues.integer(data, "finished_task_num", 0);
        note.totalTasks = JsonValues.integer(data, "total_task_num", 0);
        note.extraTaskRewardReceived = JsonValues.bool(data, "is_extra_task_reward_received");
        note.currentHomeCoin = JsonValues.integer(data, "current_home_coin", 0);
        note.maxHomeCoin = JsonValues.integer(data, "max_home_coin", 0);
        note.homeCoinRecoverySeconds = JsonValues.longValue(data, "home_coin_recovery_time", 0L);
        note.remainResinDiscountNum = JsonValues.integer(data, "remain_resin_discount_num", 0);
        note.resinDiscountNumLimit = JsonValues.integer(data, "resin_discount_num_limit", 0);
        note.currentExpeditionNum = JsonValues.integer(data, "current_expedition_num", 0);
        note.maxExpeditionNum = JsonValues.integer(data, "max_expedition_num", 0);

        JsonArray expeditions = JsonValues.array(data, "expeditions");
        if (expeditions != null)
        {
            int finished = 0;
            for (JsonElement element : expeditions)
            {
                if (element.isJsonObject())
                {
                    String status = JsonValues.str(element.getAsJsonObject(), "status");
                    if ("Finished".equalsIgnoreCase(status))
                    {
                        finished++;
                    }
                }
            }

            note.finishedExpeditions = finished;
            if (note.currentExpeditionNum == 0)
            {
                note.currentExpeditionNum = expeditions.size();
            }
        }

        JsonObject transformer = JsonValues.object(data, "transformer");
        if (transformer != null)
        {
            note.transformerObtained = JsonValues.bool(transformer, "obtained");
            JsonObject recovery = JsonValues.object(transformer, "recovery_time");
            if (recovery != null)
            {
                note.transformerReached = JsonValues.bool(recovery, "reached");
                if (!note.transformerReached)
                {
                    note.transformerRemainingSeconds =
                        JsonValues.longValue(recovery, "Day", 0L) * 86400L
                            + JsonValues.longValue(recovery, "Hour", 0L) * 3600L
                            + JsonValues.longValue(recovery, "Minute", 0L) * 60L
                            + JsonValues.longValue(recovery, "Second", 0L);
                }
            }
        }

        return note;
    }

    public static SignInfo fetchCnSignInfo(Account account) throws IOException, InterruptedException
    {
        String uid = requireCnRole(account, "米游社签到");
        if (account.cookieToken == null || account.cookieToken.isBlank())
        {
            throw new IOException("账户缺少 CookieToken，请先刷新登录状态");
        }

        String region = account.effectiveGameRegion();
        String query = "lang=zh-cn&act_id=" + SIGN_ACTIVITY_ID + "&uid=" + encode(uid) + "&region=" + encode(region);
        HttpRequest request = DeviceFpApi.applyDeviceFp(Http.builder(Endpoints.cnSignInfo() + "?" + query), account)
            .header("User-Agent", PassportApi.CN_WINDOWS_UA)
            .header("Accept", "application/json")
            .header("x-rpc-app_version", PassportApi.CN_APP_VERSION)
            .header("x-rpc-client_type", "5")
            .header("x-rpc-device_id", deviceId())
            .header("x-rpc-signgame", "hk4e")
            .header("Cookie", Cookies.cnCookieTokenCookie(account))
            .header("DS", DataSigner.signGen1(DataSigner.SALT_CN_LK2))
            .GET()
            .build();

        JsonObject root = Http.sendJson(request, "获取签到信息");
        JsonObject data = Http.dataObject(root, "获取签到信息");
        SignInfo info = new SignInfo();
        info.totalSignDay = JsonValues.integer(data, "total_sign_day", 0);
        info.today = JsonValues.str(data, "today");
        info.signed = JsonValues.bool(data, "is_sign");
        info.subscribed = JsonValues.bool(data, "is_sub");
        info.signCountMissed = JsonValues.integer(data, "sign_cnt_missed", 0);
        return info;
    }

    public static void signCn(Account account) throws IOException, InterruptedException
    {
        String uid = requireCnRole(account, "米游社签到");
        if (account.cookieToken == null || account.cookieToken.isBlank())
        {
            throw new IOException("账户缺少 CookieToken，请先刷新登录状态");
        }

        String region = account.effectiveGameRegion();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("act_id", SIGN_ACTIVITY_ID);
        body.put("region", region);
        body.put("uid", uid);
        String bodyJson = BODY_GSON.toJson(body);

        HttpRequest request = DeviceFpApi.applyDeviceFp(Http.builder(Endpoints.cnSignAction()), account)
            .header("User-Agent", PassportApi.CN_WINDOWS_UA)
            .header("Accept", "application/json")
            .header("x-rpc-app_version", PassportApi.CN_APP_VERSION)
            .header("x-rpc-client_type", "5")
            .header("x-rpc-device_id", deviceId())
            .header("x-rpc-signgame", "hk4e")
            .header("Cookie", Cookies.cnCookieTokenCookie(account))
            .header("DS", DataSigner.signGen1(DataSigner.SALT_CN_LK2))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
            .build();

        JsonObject root = Http.sendJson(request, "米游社签到");
        JsonObject data = JsonValues.object(root, "data");
        if (data == null)
        {
            throw new IOException("米游社签到失败：响应中缺少 data");
        }

        int success = JsonValues.integer(data, "success", 0);
        int riskCode = JsonValues.integer(data, "risk_code", 0);
        String gt = JsonValues.str(data, "gt");
        String challenge = JsonValues.str(data, "challenge");
        if (JsonValues.bool(data, "is_risk") || !gt.isBlank() || !challenge.isBlank() || riskCode != 0)
        {
            throw new IOException("米游社要求完成风控验证，请打开米游社 App 手动签到");
        }

        if (success != 1)
        {
            throw new IOException("米游社签到未成功（success=" + success + "）");
        }
    }

    private static String requireCnRole(Account account, String action) throws IOException
    {
        if (account == null || !account.isCn())
        {
            throw new IOException(action + "目前仅支持国服官服账户");
        }

        String uid = account.effectiveGameUid();
        if (uid.isBlank())
        {
            throw new IOException("账户还没有游戏角色，请先在“账户”页刷新登录状态");
        }

        String region = account.effectiveGameRegion();
        if (!region.startsWith("cn_"))
        {
            throw new IOException(action + "目前仅支持国服服务器");
        }

        return uid;
    }

    private static String deviceId()
    {
        return PassportApi.deviceId36();
    }

    private static String encode(String value)
    {
        return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}

