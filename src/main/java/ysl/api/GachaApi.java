// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import ysl.core.Version;
import ysl.model.Account;
import ysl.model.GachaRecord;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Fetches wish history through the official getGachaLog endpoint. Query handling and the set
 * of polled banner types follow Snap.Hutao.Remastered's GachaLogService / GachaInfoClient.
 * The short-lived authkey is obtained from the account SToken by {@link #fetchForAccount}
 * (binding genAuthKey) and is never persisted or logged.
 */
public final class GachaApi
{
    private static final String CN_GACHA_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) miHoYoBBS/"
        + PassportApi.CN_APP_VERSION + " " + Version.USER_AGENT_SUFFIX;
    private static final String OS_GACHA_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) miHoYoBBSOversea/"
        + PassportApi.OS_APP_VERSION + " " + Version.USER_AGENT_SUFFIX;
    private static final String[] POOLS = { "100", "200", "301", "302", "500" };
    private static final int PAGE_SIZE = 20;
    private static final int MAX_PAGES_PER_POOL = 1000;

    private GachaApi()
    {
    }

    public static final class FetchResult
    {
        public final String uid;
        public final List<GachaRecord> records;

        public FetchResult(String uid, List<GachaRecord> records)
        {
            this.uid = uid;
            this.records = records;
        }
    }

    public static FetchResult fetch(String linkOrAuthkey, boolean preferOversea,
                                    BooleanSupplier cancelled, Consumer<String> progress)
        throws IOException, InterruptedException
    {
        ParsedLink parsed = parseLink(linkOrAuthkey, preferOversea);
        if (parsed.authkeyBlank)
        {
            throw new IOException("链接中缺少 authkey 参数");
        }

        long delayMs = 150L;
        try
        {
            delayMs = Long.parseLong(System.getProperty("ysl.gacha.delayMs", "150"));
        }
        catch (NumberFormatException ignored)
        {
            // use default
        }

        LinkedHashMap<String, GachaRecord> byKey = new LinkedHashMap<>();
        int total = 0;
        try
        {
            for (String gachaType : POOLS)
            {
                String endId = "0";
                int fetchedForPool = 0;
                for (int page = 0; page < MAX_PAGES_PER_POOL; page++)
                {
                    checkCancelled(cancelled);
                    String query = buildQuery(parsed.params, gachaType, endId);
                    HttpRequest request = Http.builder(Endpoints.gachaLog(parsed.oversea) + "?" + query)
                        .header("User-Agent", parsed.oversea ? OS_GACHA_UA : CN_GACHA_UA)
                        .header("Accept", "application/json")
                        .GET()
                        .build();

                    JsonObject root;
                    try
                    {
                        root = Http.sendJson(request, "获取抽卡记录");
                    }
                    catch (ApiException ex)
                    {
                        if (ex.retcode == -100 || ex.retcode == -101)
                        {
                            throw new ApiException("获取抽卡记录", ex.retcode,
                                "临时 authkey 已过期或无效，请重新点击“从账户获取”");
                        }

                        throw ex;
                    }

                    JsonObject data = JsonValues.object(root, "data");
                    if (data == null)
                    {
                        break;
                    }

                    JsonArray list = JsonValues.array(data, "list");
                    if (list == null || list.isEmpty())
                    {
                        break;
                    }

                    String lastId = endId;
                    for (JsonElement element : list)
                    {
                        if (!element.isJsonObject())
                        {
                            continue;
                        }

                        GachaRecord record = parseRecord(element.getAsJsonObject(), gachaType);
                        if (record.key().isBlank())
                        {
                            continue;
                        }

                        if (!record.id.isBlank())
                        {
                            lastId = record.id;
                        }

                        if (byKey.putIfAbsent(record.key(), record) == null)
                        {
                            fetchedForPool++;
                            total++;
                        }
                    }

                    if (progress != null)
                    {
                        progress.accept(GachaRecord.bannerName(canonicalType(gachaType))
                            + "：已获取 " + fetchedForPool + " 条");
                    }

                    if (list.size() < PAGE_SIZE || lastId.equals(endId))
                    {
                        break;
                    }

                    endId = lastId;
                    if (delayMs > 0)
                    {
                        Thread.sleep(delayMs);
                    }
                }

                if (delayMs > 0)
                {
                    Thread.sleep(delayMs * 2);
                }
            }
        }
        catch (InterruptedException ex)
        {
            Thread.currentThread().interrupt();
            throw ex;
        }

        List<GachaRecord> records = new ArrayList<>(byKey.values());
        String uid = "";
        for (GachaRecord record : records)
        {
            if (record.uid != null && !record.uid.isBlank())
            {
                uid = record.uid;
                break;
            }
        }

        if (!uid.isBlank())
        {
            for (GachaRecord record : records)
            {
                if (record.uid == null || record.uid.isBlank())
                {
                    record.uid = uid;
                }
            }
        }

        records.sort(Comparator
            .comparing((GachaRecord record) -> record.time == null ? "" : record.time)
            .thenComparingLong(record -> parseLong(record.id)));

        return new FetchResult(uid, records);
    }


    /**
     * Fetches wish history using the currently selected account. The account's SToken is
     * exchanged for a temporary gacha authkey via the binding API; nothing is persisted.
     * Hutao marks the SToken provider as CN-only, so Global accounts use UIGF import.
     */
    public static FetchResult fetchForAccount(Account account, BooleanSupplier cancelled, Consumer<String> progress)
        throws IOException, InterruptedException
    {
        if (account == null)
        {
            throw new IOException("请先添加并选择一个国服账户");
        }

        if (!account.isCn())
        {
            throw new IOException("国际服暂不支持通过账户自动获取祈愿记录，请导入 UIGF 文件");
        }

        if (account.effectiveGameUid().isBlank())
        {
            throw new IOException("账户还没有游戏角色，请先在“账户”页刷新登录状态");
        }

        GameRecordApi.GachaAuthKey key = GameRecordApi.createCnGachaAuthKey(account);
        String query = "lang=zh-cn&auth_appid=webview_gacha&authkey=" + encode(key.authKey)
            + "&authkey_ver=" + key.authKeyVersion + "&sign_type=" + key.signType;
        return fetch(query, false, cancelled, progress);
    }

    private static void checkCancelled(BooleanSupplier cancelled) throws InterruptedException
    {
        if (Thread.currentThread().isInterrupted() || (cancelled != null && cancelled.getAsBoolean()))
        {
            throw new InterruptedException("已取消");
        }
    }

    private static final class ParsedLink
    {
        final LinkedHashMap<String, String> params = new LinkedHashMap<>();
        boolean oversea = false;
        boolean authkeyBlank = true;
    }

    private static ParsedLink parseLink(String input, boolean preferOversea) throws IOException
    {
        ParsedLink parsed = new ParsedLink();
        String trimmed = input == null ? "" : input.trim();
        if (trimmed.isEmpty())
        {
            throw new IOException("缺少祈愿记录查询参数（authkey）");
        }

        String host = "";
        String rawQuery;
        if (trimmed.regionMatches(true, 0, "http://", 0, 7)
            || trimmed.regionMatches(true, 0, "https://", 0, 8))
        {
            URI uri;
            try
            {
                uri = URI.create(trimmed);
            }
            catch (IllegalArgumentException ex)
            {
                throw new IOException("祈愿链接格式不正确");
            }

            host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            rawQuery = uri.getRawQuery() == null ? "" : uri.getRawQuery();
        }
        else if (trimmed.contains("authkey="))
        {
            int question = trimmed.indexOf('?');
            rawQuery = question >= 0 ? trimmed.substring(question + 1) : trimmed;
        }
        else
        {
            // Bare authkey convenience input. Base64 padding '=' is preserved by encoding.
            rawQuery = "authkey=" + encode(trimmed);
        }

        LinkedHashMap<String, String> rawParams = new LinkedHashMap<>();
        for (String part : rawQuery.split("&"))
        {
            if (part.isEmpty())
            {
                continue;
            }

            int equals = part.indexOf('=');
            String rawKey = equals < 0 ? part : part.substring(0, equals);
            String rawValue = equals < 0 ? "" : part.substring(equals + 1);
            String key = decode(rawKey);
            if (key.equals("gacha_type") || key.equals("size") || key.equals("end_id") || key.equals("page"))
            {
                continue;
            }

            rawParams.put(key, rawValue);
        }

        parsed.params.putAll(rawParams);
        String authkey = parsed.params.getOrDefault("authkey", "");
        parsed.authkeyBlank = authkey.isBlank();
        String gameBiz = decode(parsed.params.getOrDefault("game_biz", ""));
        parsed.oversea = host.contains("hoyoverse")
            || gameBiz.contains("global")
            || (host.isEmpty() && gameBiz.isBlank() && preferOversea);
        if (gameBiz.isBlank())
        {
            parsed.params.put("game_biz", parsed.oversea ? "hk4e_global" : "hk4e_cn");
        }

        parsed.params.putIfAbsent("authkey_ver", "1");
        parsed.params.putIfAbsent("sign_type", "2");
        parsed.params.putIfAbsent("lang", "zh-cn");
        return parsed;
    }

    private static String buildQuery(LinkedHashMap<String, String> base, String gachaType, String endId)
    {
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, String> entry : base.entrySet())
        {
            if (!builder.isEmpty())
            {
                builder.append('&');
            }

            builder.append(encode(entry.getKey())).append('=').append(entry.getValue());
        }

        if (!builder.isEmpty())
        {
            builder.append('&');
        }

        builder.append("gacha_type=").append(encode(gachaType))
            .append("&size=").append(PAGE_SIZE)
            .append("&end_id=").append(encode(endId));
        return builder.toString();
    }

    private static GachaRecord parseRecord(JsonObject item, String requestedType)
    {
        GachaRecord record = new GachaRecord();
        record.id = JsonValues.str(item, "id");
        record.uid = JsonValues.str(item, "uid");
        record.gachaType = JsonValues.str(item, "gacha_type");
        if (record.gachaType.isBlank())
        {
            record.gachaType = requestedType;
        }

        String uigfType = JsonValues.str(item, "uigf_gacha_type");
        record.uigfGachaType = canonicalType(uigfType.isBlank() ? record.gachaType : uigfType);
        record.itemId = JsonValues.str(item, "item_id");
        record.name = JsonValues.str(item, "name");
        record.itemType = JsonValues.str(item, "item_type");
        record.rankType = JsonValues.str(item, "rank_type");
        record.time = JsonValues.str(item, "time");
        record.count = JsonValues.str(item, "count");
        if (record.count.isBlank())
        {
            record.count = "1";
        }

        record.lang = JsonValues.str(item, "lang");
        return record;
    }

    public static String canonicalType(String type)
    {
        String value = type == null ? "" : type.trim();
        return "400".equals(value) ? "301" : value;
    }

    private static String encode(String value)
    {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String decode(String value)
    {
        try
        {
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        }
        catch (IllegalArgumentException ex)
        {
            return value;
        }
    }

    private static long parseLong(String value)
    {
        if (value == null)
        {
            return 0L;
        }

        try
        {
            return Long.parseLong(value.trim());
        }
        catch (NumberFormatException ex)
        {
            return 0L;
        }
    }
}

