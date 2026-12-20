// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.service;

import com.google.gson.JsonParseException;
import ysl.core.AppPaths;
import ysl.core.FileOps;
import ysl.core.Json;
import ysl.core.Log;
import ysl.model.GachaRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** One JSON file per UID under {@code .ysl/gacha/<uid>.json}. */
public final class GachaRepository
{
    private static final class GachaFile
    {
        int version = 1;
        String uid = "";
        List<GachaRecord> records = new ArrayList<>();
    }

    private final AppPaths paths;

    public GachaRepository(AppPaths paths)
    {
        this.paths = paths;
    }

    public List<String> listUids() throws IOException
    {
        if (!Files.isDirectory(paths.gachaDir()))
        {
            return new ArrayList<>();
        }

        List<String> uids = new ArrayList<>();
        try (Stream<Path> stream = Files.list(paths.gachaDir()))
        {
            stream.filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().endsWith(".json"))
                .forEach(path ->
                {
                    String name = path.getFileName().toString();
                    uids.add(name.substring(0, name.length() - ".json".length()));
                });
        }

        uids.sort(Comparator.naturalOrder());
        return uids;
    }

    public List<GachaRecord> load(String uid) throws IOException
    {
        Path file = paths.gachaFile(uid);
        if (!Files.isRegularFile(file))
        {
            return new ArrayList<>();
        }

        try
        {
            GachaFile container = Json.gson().fromJson(FileOps.readString(file), GachaFile.class);
            List<GachaRecord> result = new ArrayList<>();
            if (container != null && container.records != null)
            {
                for (GachaRecord record : container.records)
                {
                    if (record == null || record.key().isBlank())
                    {
                        continue;
                    }

                    if (record.uid == null || record.uid.isBlank())
                    {
                        record.uid = uid;
                    }

                    result.add(record);
                }
            }

            sortRecords(result);
            return result;
        }
        catch (JsonParseException ex)
        {
            throw new IOException("抽卡记录文件损坏：" + file.getFileName(), ex);
        }
    }

    public void save(String uid, List<GachaRecord> records) throws IOException
    {
        paths.ensureDirectories();
        GachaFile container = new GachaFile();
        container.uid = uid;
        container.records = new ArrayList<>(records);
        sortRecords(container.records);
        FileOps.writeStringAtomic(paths.gachaFile(uid), Json.pretty(container), true);
    }

    /** Merges by record id, never overwriting existing rows. Returns the number of new rows. */
    public int merge(String uid, List<GachaRecord> incoming) throws IOException
    {
        if (uid == null || uid.isBlank())
        {
            throw new IOException("无法合并记录：UID 为空");
        }

        List<GachaRecord> existing = load(uid);
        Set<String> keys = new HashSet<>();
        for (GachaRecord record : existing)
        {
            keys.add(record.key());
        }

        int added = 0;
        for (GachaRecord record : incoming)
        {
            if (record == null || record.key().isBlank())
            {
                continue;
            }

            if (record.uid == null || record.uid.isBlank())
            {
                record.uid = uid;
            }
            else if (!uid.equals(record.uid))
            {
                continue;
            }

            if (!keys.add(record.key()))
            {
                continue;
            }

            existing.add(record);
            added++;
        }

        if (added > 0 || !Files.isRegularFile(paths.gachaFile(uid)))
        {
            save(uid, existing);
        }

        if (added > 0)
        {
            Log.info("UID " + uid + " 抽卡记录新增 " + added + " 条，共 " + existing.size() + " 条");
        }

        return added;
    }

    public boolean delete(String uid) throws IOException
    {
        return Files.deleteIfExists(paths.gachaFile(uid));
    }

    public static void sortRecords(List<GachaRecord> records)
    {
        records.sort(Comparator
            .comparing((GachaRecord record) -> record.time == null ? "" : record.time)
            .thenComparingLong(record -> parseLong(record.id))
            .thenComparing(record -> record.name == null ? "" : record.name));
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

