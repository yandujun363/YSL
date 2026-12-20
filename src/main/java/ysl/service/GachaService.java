// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import ysl.api.JsonValues;
import ysl.core.FileOps;
import ysl.core.Json;
import ysl.core.Log;
import ysl.core.Version;
import ysl.model.GachaRecord;
import ysl.model.GachaStats;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** UIGF import/export and pity statistics. */
public final class GachaService
{
    private static final String[] STANDARD_POOLS = { "100", "200", "301", "302", "500" };

    public static final class ImportResult
    {
        public final Map<String, List<GachaRecord>> byUid = new LinkedHashMap<>();
        public int total = 0;
    }

    public static final class ImportSummary
    {
        public final Map<String, Integer> addedByUid = new LinkedHashMap<>();
        public int totalAdded = 0;
        public int totalRead = 0;
    }

    private GachaService()
    {
    }

    /**
     * Reads UIGF 2.2/3.x (top-level {@code list}) and 4.x (top-level {@code hk4e}).
     * UGC entries in 4.2 are ignored because YSL does not implement the UGC wishing system.
     */
    public static ImportResult readUigf(String text) throws IOException
    {
        JsonObject root;
        try
        {
            root = Json.parseObject(text);
        }
        catch (JsonParseException | IllegalStateException ex)
        {
            throw new IOException("UIGF JSON 解析失败：" + ex.getMessage(), ex);
        }

        ImportResult result = new ImportResult();
        JsonArray hk4e = JsonValues.array(root, "hk4e");
        if (hk4e != null)
        {
            for (JsonElement entryElement : hk4e)
            {
                if (!entryElement.isJsonObject())
                {
                    continue;
                }

                JsonObject entry = entryElement.getAsJsonObject();
                String uid = JsonValues.str(entry, "uid");
                JsonArray list = JsonValues.array(entry, "list");
                if (list == null)
                {
                    continue;
                }

                parseUigfItems(list, uid, result);
            }
        }
        else
        {
            JsonArray list = JsonValues.array(root, "list");
            if (list == null)
            {
                throw new IOException("不支持的 UIGF 格式：找不到 hk4e 或 list 数组");
            }

            JsonObject info = JsonValues.object(root, "info");
            String uid = info == null ? "" : JsonValues.str(info, "uid");
            parseUigfItems(list, uid, result);
        }

        if (result.byUid.isEmpty())
        {
            throw new IOException("UIGF 文件中没有可导入的抽卡记录");
        }

        return result;
    }

    private static void parseUigfItems(JsonArray list, String fallbackUid, ImportResult result)
    {
        for (JsonElement element : list)
        {
            if (!element.isJsonObject())
            {
                continue;
            }

            JsonObject item = element.getAsJsonObject();
            GachaRecord record = new GachaRecord();
            record.id = JsonValues.str(item, "id");
            record.uid = JsonValues.str(item, "uid");
            if (record.uid.isBlank())
            {
                record.uid = fallbackUid == null ? "" : fallbackUid;
            }

            record.gachaType = JsonValues.str(item, "gacha_type");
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
            if (record.key().isBlank() || record.uid.isBlank())
            {
                continue;
            }

            if (record.gachaType.isBlank())
            {
                record.gachaType = record.canonicalType();
            }

            result.byUid.computeIfAbsent(record.uid, ignored -> new ArrayList<>()).add(record);
            result.total++;
        }
    }

    /** Merges an ImportResult into storage. Returns how many new rows were written. */
    public static ImportSummary importInto(GachaRepository repository, ImportResult imported) throws IOException
    {
        ImportSummary summary = new ImportSummary();
        summary.totalRead = imported.total;
        for (Map.Entry<String, List<GachaRecord>> entry : imported.byUid.entrySet())
        {
            List<GachaRecord> deduped = new ArrayList<>();
            Set<String> seen = new LinkedHashSet<>();
            for (GachaRecord record : entry.getValue())
            {
                if (seen.add(record.key()))
                {
                    deduped.add(record);
                }
            }

            int added = repository.merge(entry.getKey(), deduped);
            summary.addedByUid.put(entry.getKey(), added);
            summary.totalAdded += added;
        }

        return summary;
    }

    public static String exportUigf(String uid, List<GachaRecord> records)
    {
        JsonObject root = new JsonObject();
        JsonObject info = new JsonObject();
        info.addProperty("export_timestamp", Instant.now().getEpochSecond());
        info.addProperty("export_app", Version.APP_NAME);
        info.addProperty("export_app_version", Version.VERSION);
        info.addProperty("version", "v4.1");
        root.add("info", info);

        JsonArray hk4e = new JsonArray();
        JsonObject entry = new JsonObject();
        entry.addProperty("uid", uid);
        entry.addProperty("timezone", timezoneForUid(uid));
        entry.addProperty("lang", "zh-cn");
        JsonArray list = new JsonArray();
        for (GachaRecord record : records)
        {
            JsonObject item = new JsonObject();
            item.addProperty("uigf_gacha_type", record.canonicalType());
            item.addProperty("gacha_type", record.gachaType == null || record.gachaType.isBlank()
                ? record.canonicalType() : record.gachaType);
            item.addProperty("item_id", record.itemId == null ? "" : record.itemId);
            item.addProperty("count", record.count == null || record.count.isBlank() ? "1" : record.count);
            item.addProperty("time", record.time == null ? "" : record.time);
            item.addProperty("name", record.name == null ? "" : record.name);
            item.addProperty("item_type", record.itemType == null ? "" : record.itemType);
            item.addProperty("rank_type", record.rankType == null ? "" : record.rankType);
            item.addProperty("id", record.id == null ? "" : record.id);
            list.add(item);
        }

        entry.add("list", list);
        hk4e.add(entry);
        root.add("hk4e", hk4e);
        return Json.pretty(root);
    }

    public static void exportUigf(Path file, String uid, List<GachaRecord> records) throws IOException
    {
        FileOps.writeStringAtomic(file, exportUigf(uid, records), false);
        Log.info("已导出 UID " + uid + " 的 " + records.size() + " 条记录到 " + file.getFileName());
    }

    public static GachaStats analyze(String uid, List<GachaRecord> source)
    {
        Map<String, List<GachaRecord>> grouped = new LinkedHashMap<>();
        for (String type : STANDARD_POOLS)
        {
            grouped.put(type, new ArrayList<>());
        }

        for (GachaRecord record : source)
        {
            if (record == null)
            {
                continue;
            }

            String type = canonicalType(record.canonicalType());
            grouped.computeIfAbsent(type, ignored -> new ArrayList<>()).add(record);
        }

        GachaStats stats = new GachaStats();
        stats.uid = uid == null ? "" : uid;
        double allCostSum = 0;
        for (Map.Entry<String, List<GachaRecord>> entry : grouped.entrySet())
        {
            GachaStats.PoolStats pool = analyzePool(entry.getKey(), entry.getValue());
            stats.pools.add(pool);
            stats.totalPulls += pool.totalPulls;
            stats.fiveStarCount += pool.fiveStarCount;
            stats.fourStarCount += pool.fourStarCount;
            stats.threeStarCount += pool.threeStarCount;
            stats.maxCurrentPity = Math.max(stats.maxCurrentPity, pool.currentPity);
            allCostSum += pool.fiveStarCosts.stream().mapToInt(Integer::intValue).sum();
            for (GachaStats.FiveStarEvent event : collectFiveStars(entry.getKey(), entry.getValue()))
            {
                stats.fiveStars.add(event);
            }
        }

        stats.fiveStars.sort((a, b) ->
        {
            int byTime = a.time.compareTo(b.time);
            return byTime != 0 ? byTime : 0;
        });
        stats.averageFiveStarPity = stats.fiveStarCount > 0 ? allCostSum / stats.fiveStarCount : 0;
        return stats;
    }

    private static GachaStats.PoolStats analyzePool(String type, List<GachaRecord> records)
    {
        GachaService.sortRecords(records);
        GachaStats.PoolStats pool = new GachaStats.PoolStats();
        pool.type = type;
        pool.name = GachaRecord.bannerName(type);
        int pity = 0;
        int costSum = 0;
        for (GachaRecord record : records)
        {
            int count = record.countValue();
            pool.totalPulls += count;
            pity += count;
            switch (record.rankType == null ? "" : record.rankType)
            {
                case "5" ->
                {
                    pool.fiveStarCount++;
                    pool.fiveStarCosts.add(pity);
                    pool.maxPity = Math.max(pool.maxPity, pity);
                    costSum += pity;
                    pity = 0;
                }
                case "4" -> pool.fourStarCount += count;
                default -> pool.threeStarCount += count;
            }
        }

        pool.currentPity = pity;
        pool.averageFiveStarPity = pool.fiveStarCount > 0 ? (double) costSum / pool.fiveStarCount : 0;
        return pool;
    }

    private static List<GachaStats.FiveStarEvent> collectFiveStars(String type, List<GachaRecord> records)
    {
        GachaService.sortRecords(records);
        List<GachaStats.FiveStarEvent> events = new ArrayList<>();
        int pity = 0;
        for (GachaRecord record : records)
        {
            int count = record.countValue();
            pity += count;
            if ("5".equals(record.rankType))
            {
                events.add(new GachaStats.FiveStarEvent(
                    record.time == null ? "" : record.time,
                    record.name == null ? "" : record.name,
                    type,
                    GachaRecord.bannerName(type),
                    pity));
                pity = 0;
            }
        }

        return events;
    }

    public static String canonicalType(String type)
    {
        String value = type == null ? "" : type.trim();
        return "400".equals(value) ? "301" : value;
    }

    private static void sortRecords(List<GachaRecord> records)
    {
        GachaRepository.sortRecords(records);
    }

    private static int timezoneForUid(String uid)
    {
        if (uid == null || uid.isBlank())
        {
            return 8;
        }

        return switch (uid.charAt(0))
        {
            case '6' -> -5;
            case '7' -> 1;
            default -> 8;
        };
    }
}

