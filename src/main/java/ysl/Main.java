// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl;

import ysl.core.AppConfig;
import ysl.core.AppPaths;
import ysl.core.Crypto;
import ysl.core.Log;
import ysl.core.Version;
import ysl.model.Account;
import ysl.service.AccountStore;
import ysl.service.AppContext;
import ysl.service.GachaRepository;
import ysl.service.GameLocator;
import ysl.ui.AppFrame;
import ysl.ui.Dialogs;
import ysl.ui.PasswordDialog;
import ysl.ui.Theme;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;

/** Entry point. Keeps CLI-only queries (version/help/data-dir) usable without a display. */
public final class Main
{
    private Main()
    {
    }

    public static void main(String[] args)
    {
        boolean showHelp = false;
        boolean showVersion = false;
        boolean showDataDir = false;
        for (int i = 0; i < args.length; i++)
        {
            String arg = args[i];
            switch (arg)
            {
                case "--home" ->
                {
                    if (i + 1 < args.length)
                    {
                        System.setProperty("ysl.home", args[++i]);
                    }
                }
                case "--version", "-v" -> showVersion = true;
                case "--help", "-h" -> showHelp = true;
                case "--data-dir" -> showDataDir = true;
                default -> { }
            }
        }

        AppPaths paths = AppPaths.resolve();
        if (showVersion)
        {
            System.out.println(Version.APP_NAME + " " + Version.VERSION + " (" + Version.APP_LONG_NAME + ")");
            System.out.println("License: " + Version.LICENSE);
            System.out.println("Java: " + System.getProperty("java.version"));
            return;
        }

        if (showHelp)
        {
            printHelp();
            return;
        }

        try
        {
            paths.ensureDirectories();
        }
        catch (IOException ex)
        {
            System.err.println("YSL: 无法创建数据目录 " + paths.dataDir() + "：" + ex.getMessage());
            System.exit(1);
            return;
        }

        if (showDataDir)
        {
            System.out.println(paths.dataDir());
            return;
        }

        if (GraphicsEnvironment.isHeadless())
        {
            System.err.println("YSL 需要图形桌面环境；当前 Java 运行在 headless 模式。");
            System.err.println("可用参数：--version, --data-dir, --home <目录>, --help");
            System.exit(2);
            return;
        }

        Log.init(paths.logFile());
        Runtime.getRuntime().addShutdownHook(new Thread(Log::shutdown, "ysl-log-shutdown"));
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            Log.error("未捕获的异常（线程 " + thread.getName() + "）", throwable);
            try
            {
                SwingUtilities.invokeLater(() -> Dialogs.error(null, "YSL 发生错误", throwable));
            }
            catch (RuntimeException ignored)
            {
                // UI may not be available.
            }
        });

        System.setProperty("apple.awt.application.name", Version.APP_LONG_NAME);
        SwingUtilities.invokeLater(() -> boot(paths));
    }

    private static void boot(AppPaths paths)
    {
        try
        {
            Theme.install();
            AppConfig config = AppConfig.load(paths.configFile());
            AccountStore store = new AccountStore(paths);
            if (store.hasEncryptedFile())
            {
                if (!unlockLoop(store))
                {
                    return;
                }
            }
            else
            {
                try
                {
                    store.loadPlain();
                }
                catch (IOException ex)
                {
                    Log.error("读取账户文件失败", ex);
                    Dialogs.error(null, "无法读取账户文件",
                        "读取 .ysl/accounts.json 失败：\n" + ex.getMessage()
                            + "\n\n可以将该文件移走后重新启动（原账户数据将不再显示）。");
                    System.exit(1);
                    return;
                }
            }

            AppContext ctx = new AppContext(paths, config, store, new GachaRepository(paths));
            boolean dirty = false;
            if (config.selectedAccountId.isBlank() && !store.accounts().isEmpty())
            {
                ctx.ensureSelection();
                dirty = true;
            }

            if (config.gamePath == null || config.gamePath.isBlank())
            {
                Path detected = GameLocator.detectPath();
                if (detected != null)
                {
                    config.gamePath = detected.toString();
                    dirty = true;
                    Log.info("自动检测到游戏：" + detected);
                }
            }

            if (dirty)
            {
                ctx.saveConfig();
            }

            AppFrame frame = new AppFrame(ctx);
            frame.setVisible(true);
            Log.info(Version.APP_NAME + " " + Version.VERSION + " 已启动，数据目录：" + paths.dataDir());
        }
        catch (Throwable ex)
        {
            Log.error("启动失败", ex);
            Dialogs.error(null, "YSL 启动失败",
                Dialogs.friendly(ex) + "\n\n日志位置：" + paths.logFile());
            System.exit(1);
        }
    }

    /**
     * Returns false if the user cancelled, in which case the app should exit. On success the
     * store is unlocked and loaded.
     */
    private static boolean unlockLoop(AccountStore store)
    {
        String description = "账户文件已使用密码加密（.ysl/accounts.enc）。\n"
            + "输入密码以解锁。如果忘记密码，请关闭 YSL 并删除该文件后重新登录（账户数据无法恢复）。";
        while (true)
        {
            char[] password = PasswordDialog.ask(null, "解锁 YSL", description);
            if (password == null)
            {
                Log.info("用户取消解锁账户文件");
                System.exit(0);
                return false;
            }

            try
            {
                store.unlock(password);
                Log.info("账户文件已解锁");
                return true;
            }
            catch (Crypto.CryptoException ex)
            {
                Dialogs.error(null, "解锁失败", ex.getMessage());
            }
            catch (IOException ex)
            {
                Log.error("解锁账户文件失败", ex);
                Dialogs.error(null, "无法读取账户文件", ex.getMessage());
            }
            finally
            {
                Arrays.fill(password, '\0');
            }
        }
    }

    private static void printHelp()
    {
        System.out.println(Version.APP_NAME + " " + Version.VERSION + " - " + Version.APP_LONG_NAME);
        System.out.println();
        System.out.println("用法：");
        System.out.println("  java -jar YSL.jar [选项]");
        System.out.println();
        System.out.println("选项：");
        System.out.println("  --home <目录>   覆盖运行目录（默认是当前工作目录，配置文件位于 <目录>/.ysl）");
        System.out.println("  --data-dir      打印 .ysl 数据目录后退出");
        System.out.println("  --version, -v   打印版本后退出");
        System.out.println("  --help, -h      显示本帮助");
        System.out.println();
        System.out.println("许可证：" + Version.LICENSE + "（GNU GPL v3），界面参考 HMCL（GPL-3.0），API 参考 Snap.Hutao.Remastered（MIT）；代码由 AI 编写，详见 README.md。");
    }
}

