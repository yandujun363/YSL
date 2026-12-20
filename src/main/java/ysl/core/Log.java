// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.core;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Tiny append-only file log. Never pass tokens, cookies or authkeys to these methods. */
public final class Log
{
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final long MAX_BYTES = 2L * 1024L * 1024L;
    private static final Object LOCK = new Object();

    private static BufferedWriter writer;
    private static Path activeFile;

    private Log()
    {
    }

    public static void init(Path logFile)
    {
        synchronized (LOCK)
        {
            closeQuietly();
            try
            {
                Path parent = logFile.toAbsolutePath().getParent();
                if (parent != null)
                {
                    Files.createDirectories(parent);
                }

                if (Files.isRegularFile(logFile) && Files.size(logFile) > MAX_BYTES)
                {
                    Path rotated = logFile.resolveSibling(logFile.getFileName() + ".1");
                    Files.move(logFile, rotated, StandardCopyOption.REPLACE_EXISTING);
                }

                writer = Files.newBufferedWriter(logFile, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.APPEND);
                activeFile = logFile;
            }
            catch (IOException ex)
            {
                writer = null;
                activeFile = null;
                System.err.println("YSL: 无法初始化日志文件：" + ex.getMessage());
            }
        }
    }

    public static void info(String message)
    {
        write("INFO ", message, null);
    }

    public static void warn(String message)
    {
        write("WARN ", message, null);
    }

    public static void error(String message, Throwable throwable)
    {
        write("ERROR", message, throwable);
    }

    private static void write(String level, String message, Throwable throwable)
    {
        String line = LocalDateTime.now().format(FORMAT) + " [" + level + "] " + message;
        String trace = null;
        if (throwable != null)
        {
            StringWriter buffer = new StringWriter();
            throwable.printStackTrace(new PrintWriter(buffer));
            trace = buffer.toString();
        }

        synchronized (LOCK)
        {
            if (writer == null)
            {
                System.err.println(line);
                if (trace != null)
                {
                    System.err.print(trace);
                }

                return;
            }

            try
            {
                writer.write(line);
                writer.newLine();
                if (trace != null)
                {
                    writer.write(trace);
                }

                writer.flush();
            }
            catch (IOException ex)
            {
                System.err.println("YSL: 写入日志失败：" + ex.getMessage());
            }
        }
    }

    public static void shutdown()
    {
        synchronized (LOCK)
        {
            closeQuietly();
        }
    }

    public static Path activeFile()
    {
        synchronized (LOCK)
        {
            return activeFile;
        }
    }

    private static void closeQuietly()
    {
        if (writer != null)
        {
            try
            {
                writer.close();
            }
            catch (IOException ignored)
            {
                // ignore
            }

            writer = null;
        }
    }
}

