// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.service;

import ysl.core.Log;
import ysl.model.Account;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Starts the official game executable with {@code login_auth_ticket=<ticket>}. No injection,
 * no registry access and no elevation. The argument format follows Hutao's GameProcessFactory.
 */
public final class GameLauncher
{
    private GameLauncher()
    {
    }

    public static List<String> buildArguments(String ticket, boolean fullscreen, boolean borderless, String extraArgs)
        throws IOException
    {
        List<String> args = new ArrayList<>();
        args.add("-screen-fullscreen");
        args.add(fullscreen ? "1" : "0");
        if (borderless)
        {
            args.add("-popupwindow");
        }

        args.add("login_auth_ticket=" + ticket);
        if (extraArgs != null && !extraArgs.isBlank())
        {
            for (String arg : splitCommandLine(extraArgs))
            {
                if (arg.toLowerCase(java.util.Locale.ROOT).startsWith("login_auth_ticket"))
                {
                    throw new IOException("附加启动参数中不能包含 login_auth_ticket");
                }

                args.add(arg);
            }
        }

        return args;
    }

    public static Process launch(Account account, Path executable, boolean fullscreen, boolean borderless, String extraArgs)
        throws IOException, InterruptedException
    {
        if (executable == null || !Files.isRegularFile(executable))
        {
            throw new IOException("找不到游戏程序，请先在设置中选择正确的可执行文件");
        }

        validateRegion(account, executable);
        if (account == null || !account.launchReady())
        {
            throw new IOException("当前账户缺少启动凭据，请重新登录或刷新登录状态");
        }

        String ticket = ysl.api.PassportApi.createAuthTicket(account);
        List<String> command = new ArrayList<>();
        command.add(executable.toAbsolutePath().normalize().toString());
        command.addAll(buildArguments(ticket, fullscreen, borderless, extraArgs));

        ProcessBuilder builder = new ProcessBuilder(command);
        Path directory = executable.toAbsolutePath().normalize().getParent();
        if (directory != null)
        {
            builder.directory(directory.toFile());
        }

        builder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        builder.redirectError(ProcessBuilder.Redirect.DISCARD);
        Process process = builder.start();
        Log.info("已启动游戏进程，PID=" + process.pid() + "，区域=" + account.regionLabel());
        return process;
    }

    public static void validateRegion(Account account, Path executable) throws IOException
    {
        if (account == null)
        {
            return;
        }

        String name = fileName(executable);
        if (account.isCn() && GameLocator.OS_EXE.equalsIgnoreCase(name))
        {
            throw new IOException("当前账户是国服，但选择的程序是国际服客户端（GenshinImpact.exe）；请切换账户或重新选择游戏");
        }

        if (!account.isCn() && GameLocator.CN_EXE.equalsIgnoreCase(name))
        {
            throw new IOException("当前账户是国际服，但选择的程序是国服客户端（YuanShen.exe）；请切换账户或重新选择游戏");
        }
    }

    private static String fileName(Path path)
    {
        String text = path == null ? "" : path.toString();
        int slash = Math.max(text.lastIndexOf('/'), text.lastIndexOf('\\'));
        return slash >= 0 ? text.substring(slash + 1) : text;
    }

    /** Splits extra arguments on whitespace, honouring double and single quotes. */
    public static List<String> splitCommandLine(String line) throws IOException
    {
        List<String> result = new ArrayList<>();
        if (line == null || line.isBlank())
        {
            return result;
        }

        StringBuilder current = new StringBuilder();
        boolean inToken = false;
        char quote = 0;
        for (int i = 0; i < line.length(); i++)
        {
            char c = line.charAt(i);
            if (quote != 0)
            {
                if (c == quote)
                {
                    quote = 0;
                }
                else if (c == '\\' && i + 1 < line.length() && (line.charAt(i + 1) == quote || line.charAt(i + 1) == '\\'))
                {
                    current.append(line.charAt(++i));
                }
                else
                {
                    current.append(c);
                }
            }
            else if (c == '"' || c == '\'')
            {
                quote = c;
                inToken = true;
            }
            else if (Character.isWhitespace(c))
            {
                if (inToken)
                {
                    result.add(current.toString());
                    current.setLength(0);
                    inToken = false;
                }
            }
            else
            {
                current.append(c);
                inToken = true;
            }
        }

        if (quote != 0)
        {
            throw new IOException("附加启动参数中的引号没有闭合");
        }

        if (inToken)
        {
            result.add(current.toString());
        }

        return result;
    }
}

