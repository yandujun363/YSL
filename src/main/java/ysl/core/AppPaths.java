// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * All persistent files live under {@code <runtime dir>/.ysl}.
 *
 * <p>The runtime directory is the current working directory (the folder that contains the
 * wrapper exe or the directory the user started {@code java -jar} from). It can be overridden
 * with {@code -Dysl.home=<dir>} or the {@code YSL_HOME} environment variable.
 */
public final class AppPaths
{
    private final Path root;
    private final Path dataDir;

    public AppPaths(Path root)
    {
        this.root = root.toAbsolutePath().normalize();
        this.dataDir = this.root.resolve(".ysl");
    }

    public static AppPaths resolve()
    {
        String override = System.getProperty("ysl.home");
        if (override == null || override.isBlank())
        {
            override = System.getenv("YSL_HOME");
        }

        Path root = override == null || override.isBlank()
            ? Paths.get(System.getProperty("user.dir", "."))
            : Paths.get(override);
        return new AppPaths(root);
    }

    public Path root()
    {
        return root;
    }

    public Path dataDir()
    {
        return dataDir;
    }

    public Path configFile()
    {
        return dataDir.resolve("config.json");
    }

    public Path accountsPlain()
    {
        return dataDir.resolve("accounts.json");
    }

    public Path accountsEncrypted()
    {
        return dataDir.resolve("accounts.enc");
    }

    public Path gachaDir()
    {
        return dataDir.resolve("gacha");
    }

    public Path gachaFile(String uid)
    {
        String safe = uid == null ? "" : uid.replaceAll("[^0-9A-Za-z_-]", "_");
        if (safe.isBlank())
        {
            safe = "unknown";
        }

        return gachaDir().resolve(safe + ".json");
    }

    public Path logsDir()
    {
        return dataDir.resolve("logs");
    }

    public Path logFile()
    {
        return logsDir().resolve("ysl.log");
    }

    public Path cacheDir()
    {
        return dataDir.resolve("cache");
    }

    public void ensureDirectories() throws IOException
    {
        Files.createDirectories(dataDir);
        Files.createDirectories(gachaDir());
        Files.createDirectories(logsDir());
        Files.createDirectories(cacheDir());
        FileOps.restrictDirectory(dataDir);
    }
}

