// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.service;

import ysl.core.Log;
import ysl.model.Account;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Starts the official game executable with {@code login_auth_ticket=<ticket>}. No injection,
 * no registry access. The argument format follows Hutao's GameProcessFactory.
 *
 * <p>On Windows the official game carries a requireAdministrator manifest, so a plain
 * {@code ProcessBuilder} (CreateProcess) fails with error 740. When that happens the game is
 * started through ShellExecute's {@code runas} verb (via PowerShell Start-Process), which shows
 * the normal UAC prompt. The launcher itself never elevates.
 */
public final class GameLauncher
{
    private static final String ELEVATION_SCRIPT =
        "[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false); "
            + "$ErrorActionPreference = 'Stop'; try { "
            + "$exe = [System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String($env:YSL_LAUNCH_EXE)); "
            + "$arg = [System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String($env:YSL_LAUNCH_ARGS)); "
            + "$dir = [System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String($env:YSL_LAUNCH_DIR)); "
            + "$p = Start-Process -FilePath $exe -ArgumentList $arg -WorkingDirectory $dir -Verb RunAs -PassThru; "
            + "Write-Output ('PID=' + $p.Id) "
            + "} catch { Write-Output ('ERROR=' + $_.Exception.Message); exit 1 }";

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

    /** Launches the game and returns its PID. */
    public static long launch(Account account, Path executable, boolean fullscreen, boolean borderless, String extraArgs)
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
        List<String> arguments = buildArguments(ticket, fullscreen, borderless, extraArgs);
        Path directory = executable.toAbsolutePath().normalize().getParent();

        Process process;
        try
        {
            process = startDirect(executable, arguments, directory);
        }
        catch (IOException ex)
        {
            if (!isWindows() || !isElevationRequired(ex))
            {
                throw ex;
            }

            Log.info("直接启动游戏被拒绝（CreateProcess error=740），改用 UAC 提权启动");
            long pid = launchElevated(executable, arguments, directory);
            Log.info("已通过 UAC 启动游戏进程，PID=" + pid + "，区域=" + account.regionLabel());
            return pid;
        }

        Log.info("已启动游戏进程，PID=" + process.pid() + "，区域=" + account.regionLabel());
        return process.pid();
    }

    private static Process startDirect(Path executable, List<String> arguments, Path directory) throws IOException
    {
        List<String> command = new ArrayList<>();
        command.add(executable.toAbsolutePath().normalize().toString());
        command.addAll(arguments);

        ProcessBuilder builder = new ProcessBuilder(command);
        if (directory != null)
        {
            builder.directory(directory.toFile());
        }

        builder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        builder.redirectError(ProcessBuilder.Redirect.DISCARD);
        return builder.start();
    }

    /**
     * Starts the game through ShellExecute's runas verb. The executable, working directory and
     * already-quoted arguments are passed as UTF-8 base64 environment variables so paths with
     * spaces or non-ASCII characters cannot break the PowerShell script.
     */
    private static long launchElevated(Path executable, List<String> arguments, Path directory)
        throws IOException, InterruptedException
    {
        String exe = executable.toAbsolutePath().normalize().toString();
        String argsLine = windowsCommandLine(arguments);
        String dir = directory == null ? "" : directory.toAbsolutePath().normalize().toString();

        ProcessBuilder builder = new ProcessBuilder("powershell.exe",
            "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
            "-WindowStyle", "Hidden", "-Command", ELEVATION_SCRIPT);
        builder.environment().put("YSL_LAUNCH_EXE", base64Utf8(exe));
        builder.environment().put("YSL_LAUNCH_ARGS", base64Utf8(argsLine));
        builder.environment().put("YSL_LAUNCH_DIR", base64Utf8(dir));
        builder.redirectErrorStream(true);

        Process process;
        try
        {
            process = builder.start();
        }
        catch (IOException ex)
        {
            throw new IOException("无法启动 UAC 提权（需要 Windows PowerShell）：" + ex.getMessage(), ex);
        }

        String output;
        int exitCode;
        try
        {
            output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            exitCode = process.waitFor();
        }
        catch (InterruptedException ex)
        {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw ex;
        }

        if (!output.isEmpty() && output.charAt(0) == '\uFEFF')
        {
            output = output.substring(1).trim();
        }

        Matcher pidMatcher = Pattern.compile("(?m)^PID=(\\d+)\\s*$").matcher(output);
        if (pidMatcher.find())
        {
            return Long.parseLong(pidMatcher.group(1));
        }

        String message = output;
        int errorIndex = output.indexOf("ERROR=");
        if (errorIndex >= 0)
        {
            message = output.substring(errorIndex + "ERROR=".length()).trim();
        }

        if (isUacCancelled(message))
        {
            throw new IOException("已取消 UAC 提权，游戏未启动");
        }

        if (message.isBlank())
        {
            message = "PowerShell 退出码 " + exitCode;
        }

        throw new IOException("无法以管理员权限启动游戏：" + message);
    }

    /**
     * Text that equals 740 means CreateProcess refused because the target requires elevation.
     * JDK's message is "CreateProcess error=740, ..." on every Windows locale.
     */
    public static boolean isElevationRequired(Throwable error)
    {
        for (Throwable current = error; current != null; current = current.getCause())
        {
            String message = current.getMessage();
            if (message != null && message.contains("error=740"))
            {
                return true;
            }
        }

        return false;
    }

    private static boolean isUacCancelled(String message)
    {
        if (message == null)
        {
            return false;
        }

        String lower = message.toLowerCase(Locale.ROOT);
        return lower.contains("canceled by the user")
            || lower.contains("cancelled by the user")
            || message.contains("操作已被用户取消")
            || message.contains("用户取消")
            || message.contains("已取消");
    }

    private static boolean isWindows()
    {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    private static String base64Utf8(String value)
    {
        return Base64.getEncoder().encodeToString((value == null ? "" : value).getBytes(StandardCharsets.UTF_8));
    }

    /** Builds the single command-line string ShellExecute expects, quoting each argument. */
    public static String windowsCommandLine(List<String> arguments)
    {
        StringBuilder builder = new StringBuilder();
        for (String argument : arguments)
        {
            if (!builder.isEmpty())
            {
                builder.append(' ');
            }

            builder.append(quoteWindowsArgument(argument == null ? "" : argument));
        }

        return builder.toString();
    }

    /**
     * Quotes one argument following the Microsoft C runtime rules: backslashes are only
     * special before a double quote, and trailing backslashes must be doubled before the
     * closing quote.
     */
    private static String quoteWindowsArgument(String argument)
    {
        if (argument.isEmpty())
        {
            return "\"\"";
        }

        boolean needsQuotes = false;
        for (int i = 0; i < argument.length(); i++)
        {
            char c = argument.charAt(i);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\u000B' || c == '"')
            {
                needsQuotes = true;
                break;
            }
        }

        if (!needsQuotes)
        {
            return argument;
        }

        StringBuilder builder = new StringBuilder(argument.length() + 8);
        builder.append('"');
        int backslashes = 0;
        for (int i = 0; i < argument.length(); i++)
        {
            char c = argument.charAt(i);
            if (c == '\\')
            {
                backslashes++;
            }
            else if (c == '"')
            {
                builder.append("\\".repeat(backslashes * 2 + 1)).append('"');
                backslashes = 0;
            }
            else
            {
                builder.append("\\".repeat(backslashes)).append(c);
                backslashes = 0;
            }
        }

        builder.append("\\".repeat(backslashes * 2));
        builder.append('"');
        return builder.toString();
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
