// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import ysl.model.Account;
import ysl.model.GameRole;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * miHoYo Passport flow: QR login, SToken to LToken/cookie-token exchange, CN role discovery
 * and the login_auth_ticket used for launching the game.
 *
 * <p>Endpoint paths, headers, application ids and the request shapes follow
 * Snap.Hutao.Remastered's PassportClient / HoyoPlayPassportClient / BindingClient2.
 */
public final class PassportApi
{
    public static final String CN_APP_VERSION = "2.119.0";
    public static final String OS_APP_VERSION = "4.20.0";
    public static final String PASSPORT_SDK_VERSION = "2.44.0";
    public static final String HOYOPLAY_USER_AGENT = "HYPContainer/1.1.4.133";
    public static final String CN_WINDOWS_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) miHoYoBBS/" + CN_APP_VERSION;
    public static final String CN_MOBILE_UA = "Mozilla/5.0 (Linux; Android 12) Mobile miHoYoBBS/" + CN_APP_VERSION;
    private static final String CN_PASSPORT_APP_ID = "bll8iq97cem8";
    private static final String HOYOPLAY_CN_APP_ID = "ddxf5dufpuyo";
    private static final String HOYOPLAY_OS_APP_ID = "ddxf6vlr1reo";
    private static final Gson BODY_GSON = new GsonBuilder().disableHtmlEscaping().create();

    private static final String DEVICE_ID_36 = UUID.randomUUID().toString();
    private static final String DEVICE_ID_53 = DataSigner.randomAlphaNumeric(53);
    private static final String LIFECYCLE_ID = UUID.randomUUID().toString();

    private PassportApi()
    {
    }

    /** Stable per-launch device id shared by all XRpc clients and the fingerprint request. */
    public static String deviceId36()
    {
        return DEVICE_ID_36;
    }

    public static final class QrTicket
    {
        public final String url;
        public final String ticket;

        public QrTicket(String url, String ticket)
        {
            this.url = url;
            this.ticket = ticket;
        }
    }

    public static final class QrStatus
    {
        public final String status;
        public final String aid;
        public final String mid;
        public final String stoken;
        public final String ltoken;
        public final String cookieToken;

        public QrStatus(String status, String aid, String mid, String stoken, String ltoken, String cookieToken)
        {
            this.status = status;
            this.aid = aid;
            this.mid = mid;
            this.stoken = stoken;
            this.ltoken = ltoken;
            this.cookieToken = cookieToken;
        }

        public boolean confirmed()
        {
            return "Confirmed".equalsIgnoreCase(status);
        }
    }

    public static QrTicket createQrLogin() throws IOException, InterruptedException
    {
        HttpRequest request = Http.builder(Endpoints.cnQrCreate())
            .header("User-Agent", HOYOPLAY_USER_AGENT)
            .header("Accept", "application/json")
            .header("x-rpc-app_id", HOYOPLAY_CN_APP_ID)
            .header("x-rpc-client_type", "3")
            .header("x-rpc-device_id", DEVICE_ID_53)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString("{}", StandardCharsets.UTF_8))
            .build();

        JsonObject root = Http.sendJson(request, "创建扫码登录");
        JsonObject data = Http.dataObject(root, "创建扫码登录");
        String url = JsonValues.str(data, "url");
        String ticket = JsonValues.str(data, "ticket");
        if (url.isBlank() || ticket.isBlank())
        {
            throw new IOException("创建扫码登录失败：响应中缺少 url / ticket");
        }

        return new QrTicket(url, ticket);
    }

    public static QrStatus queryQrLogin(String ticket) throws IOException, InterruptedException
    {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ticket", ticket);

        HttpRequest request = Http.builder(Endpoints.cnQrQuery())
            .header("User-Agent", HOYOPLAY_USER_AGENT)
            .header("Accept", "application/json")
            .header("x-rpc-app_id", HOYOPLAY_CN_APP_ID)
            .header("x-rpc-client_type", "3")
            .header("x-rpc-device_id", DEVICE_ID_53)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(BODY_GSON.toJson(body), StandardCharsets.UTF_8))
            .build();

        JsonObject root = Http.sendJson(request, "查询扫码登录状态");
        JsonObject data = Http.dataObject(root, "查询扫码登录状态");
        String status = JsonValues.str(data, "status");

        String aid = "";
        String mid = "";
        JsonObject userInfo = JsonValues.object(data, "user_info");
        if (userInfo != null)
        {
            aid = JsonValues.str(userInfo, "aid");
            mid = JsonValues.str(userInfo, "mid");
            if (aid.isBlank())
            {
                aid = JsonValues.str(userInfo, "uid");
            }
        }

        String stoken = "";
        String ltoken = "";
        String cookieToken = "";
        JsonArray tokens = JsonValues.array(data, "tokens");
        if (tokens != null)
        {
            for (JsonElement element : tokens)
            {
                if (!element.isJsonObject())
                {
                    continue;
                }

                JsonObject token = element.getAsJsonObject();
                String type = JsonValues.str(token, "token_type");
                String value = JsonValues.str(token, "token");
                if (value.isBlank())
                {
                    continue;
                }

                switch (type)
                {
                    case "1" -> stoken = value;
                    case "2" -> ltoken = value;
                    case "4" -> cookieToken = value;
                    default -> { }
                }
            }
        }

        return new QrStatus(status, aid, mid, stoken, ltoken, cookieToken);
    }

    /**
     * Exchanges the stored SToken for the LToken (tokenType 2) or cookie_token
     * (tokenType 4) on the Chinese Passport service.
     */
    public static String exchangeCnToken(Account account, int tokenType) throws IOException, InterruptedException
    {
        if (!account.isCn())
        {
            throw new IOException("仅国服账户支持 SToken 换票");
        }

        if (account.stoken == null || account.stoken.isBlank()
            || account.mid == null || account.mid.isBlank()
            || account.aid == null || account.aid.isBlank())
        {
            throw new IOException("账户缺少 aid / mid / stoken，无法换取令牌");
        }

        if (tokenType != 2 && tokenType != 4)
        {
            throw new IllegalArgumentException("不支持的目标令牌类型：" + tokenType);
        }

        Map<String, Object> sourceToken = new LinkedHashMap<>();
        sourceToken.put("token", account.stoken);
        sourceToken.put("token_type", 1);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dst_token_type", tokenType);
        body.put("src_token", sourceToken);
        body.put("mid", account.mid);

        String bodyJson = BODY_GSON.toJson(body);
        String ds = DataSigner.signGen2(DataSigner.SALT_PASSPORT, true, bodyJson, "");

        HttpRequest.Builder exchangeBuilder = DeviceFpApi.applyDeviceFp(Http.builder(Endpoints.cnTokenExchange()), account);
        HttpRequest request = exchangeBuilder
            .header("User-Agent", CN_MOBILE_UA)
            .header("Accept", "application/json")
            .header("x-rpc-app_id", CN_PASSPORT_APP_ID)
            .header("x-rpc-app_version", CN_APP_VERSION)
            .header("x-rpc-client_type", "2")
            .header("x-rpc-device_id", DEVICE_ID_36)
            .header("x-rpc-device_name", "")
            .header("x-rpc-game_biz", "bbs_cn")
            .header("x-rpc-sdk_version", PASSPORT_SDK_VERSION)
            .header("x-rpc-account_version", PASSPORT_SDK_VERSION)
            .header("x-rpc-sys_version", "12")
            .header("x-rpc-lifecycle_id", LIFECYCLE_ID)
            .header("DS", ds)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
            .build();

        JsonObject root = Http.sendJson(request, "换取令牌");
        JsonObject data = Http.dataObject(root, "换取令牌");
        JsonObject tokenObject = JsonValues.object(data, "token");
        String token = tokenObject == null ? "" : JsonValues.str(tokenObject, "token");
        if (token.isBlank())
        {
            throw new IOException("换取令牌失败：响应中没有 token");
        }

        JsonObject accountInfo = JsonValues.object(data, "user_info");
        if (accountInfo != null)
        {
            String returnedAid = JsonValues.str(accountInfo, "aid");
            if (returnedAid.isBlank())
            {
                returnedAid = JsonValues.str(accountInfo, "uid");
            }

            if (!returnedAid.isBlank() && !returnedAid.equals(account.aid))
            {
                throw new IOException("换取令牌失败：返回的账号与当前账户不一致");
            }
        }

        return token;
    }

    /**
     * Creates a one-time login_auth_ticket. CN needs the LToken cookie; Global signs the
     * request with the SToken and the HoYoPlay overseas app id.
     */
    public static String createAuthTicket(Account account) throws IOException, InterruptedException
    {
        if (!account.launchReady())
        {
            throw new IOException("账户凭据不完整，请重新登录或导入 Cookie");
        }

        if (account.isCn())
        {
            if (account.ltoken == null || account.ltoken.isBlank())
            {
                throw new IOException("账户缺少 LToken，请先刷新登录状态");
            }

            long uid;
            try
            {
                uid = Long.parseLong(account.aid.trim());
            }
            catch (NumberFormatException ex)
            {
                throw new IOException("国服账号 ID 应为数字：" + account.aid);
            }

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("game_biz", "hk4e_cn");
            body.put("mid", account.mid);
            body.put("stoken", account.stoken);
            body.put("uid", uid);

            HttpRequest request = DeviceFpApi.applyDeviceFp(Http.builder(Endpoints.cnAuthTicket()), account)
                .header("User-Agent", HOYOPLAY_USER_AGENT)
                .header("Accept", "application/json")
                .header("x-rpc-app_id", HOYOPLAY_CN_APP_ID)
                .header("x-rpc-client_type", "3")
                .header("Cookie", Cookies.cnLTokenCookie(account))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(BODY_GSON.toJson(body), StandardCharsets.UTF_8))
                .build();

            return parseTicket(Http.sendJson(request, "获取登录票据"));
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("biz_name", "hk4e_global");
        body.put("mid", account.mid);
        body.put("stoken", account.stoken);

        HttpRequest request = Http.builder(Endpoints.osAuthTicket())
            .header("User-Agent", HOYOPLAY_USER_AGENT)
            .header("Accept", "application/json")
            .header("x-rpc-app_id", HOYOPLAY_OS_APP_ID)
            .header("x-rpc-client_type", "3")
            .header("x-rpc-device_id", DEVICE_ID_53)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(BODY_GSON.toJson(body), StandardCharsets.UTF_8))
            .build();

        return parseTicket(Http.sendJson(request, "获取登录票据"));
    }

    private static String parseTicket(JsonObject root) throws IOException
    {
        JsonObject data = Http.dataObject(root, "获取登录票据");
        String ticket = JsonValues.str(data, "ticket");
        if (ticket.isBlank())
        {
            throw new IOException("获取登录票据失败：响应中没有 ticket");
        }

        return ticket;
    }

    /**
     * Lists the Genshin roles bound to a CN account. The endpoint also returns roles for
     * other games, so only hk4e_cn entries are kept.
     */
    public static List<GameRole> fetchCnRoles(Account account) throws IOException, InterruptedException
    {
        if (!account.isCn())
        {
            return new ArrayList<>();
        }

        if (account.stoken == null || account.stoken.isBlank()
            || account.aid == null || account.aid.isBlank())
        {
            throw new IOException("账户缺少 SToken 或账号 ID");
        }

        HttpRequest request = DeviceFpApi.applyDeviceFp(Http.builder(Endpoints.cnRoleList()), account)
            .header("User-Agent", CN_WINDOWS_UA)
            .header("Accept", "application/json")
            .header("x-rpc-app_version", CN_APP_VERSION)
            .header("x-rpc-client_type", "2")
            .header("x-rpc-device_id", DEVICE_ID_36)
            .header("x-rpc-device_name", "")
            .header("Cookie", Cookies.cnSTokenCookie(account))
            .header("DS", DataSigner.signGen1(DataSigner.SALT_CN_K2))
            .header("Referer", "https://app.mihoyo.com")
            .GET()
            .build();

        JsonObject root = Http.sendJson(request, "获取游戏角色");
        JsonObject data = Http.dataObject(root, "获取游戏角色");
        JsonArray list = JsonValues.array(data, "list");
        List<GameRole> roles = new ArrayList<>();
        if (list == null)
        {
            return roles;
        }

        for (JsonElement element : list)
        {
            if (!element.isJsonObject())
            {
                continue;
            }

            JsonObject item = element.getAsJsonObject();
            String gameBiz = JsonValues.str(item, "game_biz");
            if (!gameBiz.isBlank() && !"hk4e_cn".equalsIgnoreCase(gameBiz))
            {
                continue;
            }

            String gameUid = JsonValues.str(item, "game_uid");
            if (gameUid.isBlank())
            {
                continue;
            }

            GameRole role = new GameRole();
            role.gameBiz = gameBiz;
            role.region = JsonValues.str(item, "region");
            role.gameUid = gameUid;
            role.nickname = JsonValues.str(item, "nickname");
            role.level = JsonValues.integer(item, "level", 0);
            role.chosen = JsonValues.bool(item, "is_chosen");
            role.regionName = JsonValues.str(item, "region_name");
            roles.add(role);
        }

        return roles;
    }
}

