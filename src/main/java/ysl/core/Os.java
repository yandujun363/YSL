// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.core;

import java.awt.Desktop;
import java.nio.file.Files;
import java.nio.file.Path;

/** Best effort helpers for opening local files in the system file manager. */
public final class Os
{
    private Os()
    {
    }

    public static boolean openDirectory(Path directory)
    {
        if (directory == null || !Files.exists(directory))
        {
            return false;
        }

        try
        {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN))
            {
                Desktop.getDesktop().open(directory.toFile());
                return true;
            }
        }
        catch (Exception ex)
        {
            Log.warn("Desktop.open 失败：" + ex.getMessage());
        }

        try
        {
            String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
            ProcessBuilder builder;
            if (os.contains("win"))
            {
                builder = new ProcessBuilder("explorer.exe", directory.toAbsolutePath().toString());
            }
            else if (os.contains("mac"))
            {
                builder = new ProcessBuilder("open", directory.toAbsolutePath().toString());
            }
            else
            {
                builder = new ProcessBuilder("xdg-open", directory.toAbsolutePath().toString());
            }

            builder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            builder.redirectError(ProcessBuilder.Redirect.DISCARD);
            builder.start();
            return true;
        }
        catch (Exception ex)
        {
            Log.warn("打开目录失败：" + ex.getMessage());
            return false;
        }
    }
}

