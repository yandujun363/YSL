// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.core;

import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Launcher settings stored in {@code .ysl/config.json}. Contains no account credentials. */
public final class AppConfig
{
    public int version = 1;
    public String selectedAccountId = "";
    public String gamePath = "";
    public String extraArgs = "";
    public boolean fullscreen = true;
    public boolean borderless = false;
    public boolean exitAfterLaunch = false;
    public String gachaUid = "";

    public static AppConfig load(Path file)
    {
        if (!Files.isRegularFile(file))
        {
            return new AppConfig();
        }

        try
        {
            AppConfig config = Json.gson().fromJson(FileOps.readString(file), AppConfig.class);
            if (config == null)
            {
                return new AppConfig();
            }

            if (config.selectedAccountId == null)
            {
                config.selectedAccountId = "";
            }

            if (config.gamePath == null)
            {
                config.gamePath = "";
            }

            if (config.extraArgs == null)
            {
                config.extraArgs = "";
            }

            if (config.gachaUid == null)
            {
                config.gachaUid = "";
            }

            return config;
        }
        catch (IOException | JsonParseException ex)
        {
            Log.warn("配置文件无法读取，将备份并使用默认设置：" + ex.getMessage());
            try
            {
                String suffix = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
                Path backup = file.resolveSibling("config.broken-" + suffix + ".json");
                Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
            }
            catch (IOException ignored)
            {
                // Keep going with defaults.
            }

            return new AppConfig();
        }
    }

    public void save(Path file) throws IOException
    {
        FileOps.writeStringAtomic(file, Json.pretty(this), false);
    }
}

