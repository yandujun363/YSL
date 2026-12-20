// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.core.AppConfig;
import ysl.core.Log;
import ysl.model.Account;
import ysl.service.AccountService;
import ysl.service.AppContext;
import ysl.service.GameLauncher;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * HMCL-style home page: the wallpaper is fully visible and the only control is the
 * bottom-right launch pane, which shows the current account and opens an account menu.
 */
public final class HomePage extends Page
{
    private final LaunchPane launchPane;
    private boolean launching = false;

    public HomePage(AppContext ctx, AppFrame frame)
    {
        super(ctx, frame);
        setOpaque(false);
        launchPane = new LaunchPane(ctx, this::onLaunch, () -> {
            if (frame != null)
            {
                frame.showPage(AppFrame.PageId.ACCOUNTS);
            }
        });
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 20));
        bottom.setOpaque(false);
        bottom.add(launchPane);
        add(bottom, BorderLayout.SOUTH);
        ctx.addListener(this::refresh);
    }

    @Override
    public void refresh()
    {
        launchPane.update(ctx.selectedAccount());
        launchPane.setLaunching(launching);
    }

    private void onLaunch()
    {
        if (launching || frame == null)
        {
            return;
        }

        Account account = ctx.selectedAccount();
        if (account == null)
        {
            frame.showPage(AppFrame.PageId.ACCOUNTS);
            return;
        }

        if (!account.launchReady())
        {
            Dialogs.error(frame, "无法启动", "当前账户缺少启动凭据。请到“账户”页刷新登录状态，或重新扫码 / 导入 Cookie。");
            frame.showPage(AppFrame.PageId.ACCOUNTS);
            return;
        }

        String raw = ctx.config().gamePath == null ? "" : ctx.config().gamePath.trim();
        Path game;
        try
        {
            game = raw.isBlank() ? null : Path.of(raw);
        }
        catch (RuntimeException ex)
        {
            game = null;
        }

        if (game == null || !Files.isRegularFile(game))
        {
            Dialogs.error(frame, "尚未设置游戏", "请先在“设置”中选择正确的原神客户端程序（YuanShen.exe 或 GenshinImpact.exe）。");
            frame.showPage(AppFrame.PageId.SETTINGS);
            return;
        }

        final Path executable = game;
        final AppConfig config = ctx.config();
        launching = true;
        launchPane.setLaunching(true);
        frame.setStatus("正在获取登录票据并启动游戏…");
        Background.run(this, () -> {
            if (account.isCn())
            {
                AccountService.ensureCnDerivedTokens(account);
                ctx.saveAccounts();
            }

            return GameLauncher.launch(account, executable, config.fullscreen, config.borderless, config.extraArgs);
        }, process -> {
            launching = false;
            launchPane.setLaunching(false);
            refresh();
            frame.setStatus("已启动游戏，进程 PID " + process.pid());
            if (config.exitAfterLaunch)
            {
                ctx.saveConfig();
                frame.dispose();
                System.exit(0);
            }
        }, error -> {
            launching = false;
            launchPane.setLaunching(false);
            refresh();
            frame.setStatus("启动失败：" + Dialogs.friendly(error));
            Log.error("启动游戏失败", error);
            Dialogs.error(frame, "启动失败", error);
        });
    }
}

