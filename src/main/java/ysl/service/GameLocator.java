// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds YuanShen.exe / GenshinImpact.exe without touching the registry. Detection follows the
 * same ideas as Hutao's UnityLogGameLocator plus common HoYoPlay install directories.
 */
public final class GameLocator
{
    public static final String CN_EXE = "YuanShen.exe";
    public static final String OS_EXE = "GenshinImpact.exe";
    private static final Pattern UNITY_LOG = Pattern.compile(".:(?:\\\\|/).+(?:GenshinImpact|YuanShen)(?=_Data)");

    private GameLocator()
    {
    }

    public static boolean isWindows()
    {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    public static String detect()
    {
        Path found = detectPath();
        return found == null ? "" : found.toString();
    }

    public static Path detectPath()
    {
        for (Path candidate : candidates())
        {
            try
            {
                if (Files.isRegularFile(candidate) && candidate.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".exe"))
                {
                    return candidate.toAbsolutePath().normalize();
                }
            }
            catch (RuntimeException ignored)
            {
                // Invalid path from the environment; skip it.
            }
        }

        return null;
    }

    /** Exposed for tests and manual diagnostics. */
    public static List<Path> candidates()
    {
        Set<Path> candidates = new LinkedHashSet<>();
        Path fromLog = fromUnityLog();
        if (fromLog != null)
        {
            candidates.add(fromLog);
        }

        Set<Path> roots = new LinkedHashSet<>();
        addEnvPath(roots, "ProgramFiles");
        addEnvPath(roots, "ProgramFiles(x86)");
        addEnvPath(roots, "LOCALAPPDATA");
        addEnvPath(roots, "USERPROFILE");

        Path localAppData = envPath("LOCALAPPDATA");
        if (localAppData != null)
        {
            roots.add(localAppData.resolve("Programs"));
        }

        for (Path root : roots)
        {
            addGameDirs(candidates, root);
            addGameDirs(candidates, root.resolve("HoYoPlay").resolve("games"));
        }

        if (isWindows())
        {
            for (java.io.File rootFile : java.io.File.listRoots())
            {
                Path root = rootFile.toPath();
                addGameDirs(candidates, root);
                addGameDirs(candidates, root.resolve("Program Files").resolve("HoYoPlay").resolve("games"));
                addGameDirs(candidates, root.resolve("Program Files (x86)").resolve("HoYoPlay").resolve("games"));
                addGameDirs(candidates, root.resolve("Games"));
                addGameDirs(candidates, root.resolve("HoYoPlay").resolve("games"));
            }
        }

        // Also support a portable layout where the game sits next to the launcher.
        Path cwd = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        addGameDir(candidates, cwd.resolve("Genshin Impact Game"));
        addGameDir(candidates, cwd.resolve("HoYoPlay").resolve("games").resolve("Genshin Impact Game"));
        return new ArrayList<>(candidates);
    }

    private static Path fromUnityLog()
    {
        Path localAppData = envPath("LOCALAPPDATA");
        if (localAppData == null)
        {
            Path userProfile = envPath("USERPROFILE");
            if (userProfile != null)
            {
                localAppData = userProfile.resolve("AppData").resolve("Local");
            }
        }

        if (localAppData == null)
        {
            return null;
        }

        Path localLow = localAppData.getParent() == null ? null : localAppData.getParent().resolve("LocalLow");
        if (localLow == null)
        {
            return null;
        }

        for (String folder : new String[] { "Genshin Impact", "原神" })
        {
            Path log = localLow.resolve("miHoYo").resolve(folder).resolve("output_log.txt");
            if (!Files.isRegularFile(log))
            {
                continue;
            }

            try
            {
                String text = Files.readString(log, StandardCharsets.UTF_8);
                Matcher matcher = UNITY_LOG.matcher(text);
                if (matcher.find())
                {
                    Path exe = Paths.get(matcher.group() + ".exe");
                    if (Files.isRegularFile(exe))
                    {
                        return exe.toAbsolutePath().normalize();
                    }
                }
            }
            catch (IOException | RuntimeException ignored)
            {
                // Try the next log.
            }
        }

        return null;
    }

    private static void addEnvPath(Set<Path> roots, String name)
    {
        Path path = envPath(name);
        if (path != null)
        {
            roots.add(path);
        }
    }

    private static Path envPath(String name)
    {
        String value = System.getenv(name);
        if (value == null || value.isBlank())
        {
            return null;
        }

        try
        {
            return Paths.get(value);
        }
        catch (RuntimeException ex)
        {
            return null;
        }
    }

    private static void addGameDirs(Set<Path> candidates, Path base)
    {
        addGameDir(candidates, base.resolve("Genshin Impact Game"));
        addGameDir(candidates, base.resolve("Genshin Impact").resolve("Genshin Impact Game"));
        addGameDir(candidates, base.resolve("YuanShen").resolve("Genshin Impact Game"));
    }

    private static void addGameDir(Set<Path> candidates, Path dir)
    {
        candidates.add(dir.resolve(CN_EXE));
        candidates.add(dir.resolve(OS_EXE));
    }

    public static boolean looksChineseExecutable(Path executable)
    {
        return executable != null && CN_EXE.equalsIgnoreCase(executable.getFileName().toString());
    }

    public static boolean looksOverseaExecutable(Path executable)
    {
        return executable != null && OS_EXE.equalsIgnoreCase(executable.getFileName().toString());
    }
}

