// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.core.AppConfig;
import ysl.core.Crypto;
import ysl.core.Log;
import ysl.core.Os;
import ysl.model.Account;
import ysl.service.AccountStore;
import ysl.service.AppContext;
import ysl.service.GameLauncher;
import ysl.service.GameLocator;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/** Settings: launch options, local account encryption and data directory. */
public final class SettingsPage extends Page
{
    private final JTextField gamePathField = Components.textField("选择 YuanShen.exe 或 GenshinImpact.exe");
    private final JTextField extraArgsField = Components.textField("例如 -screen-width 1920 -screen-height 1080");
    private final JCheckBox fullscreenCheck = new JCheckBox("全屏启动（-screen-fullscreen 1）");
    private final JCheckBox borderlessCheck = new JCheckBox("无边框窗口（-popupwindow）");
    private final JCheckBox exitAfterLaunchCheck = new JCheckBox("启动游戏后退出 YSL");
    private final JPanel securityHost = new JPanel(new BorderLayout());
    private final JLabel dataDirLabel = new JLabel(" ");
    private final JLabel dataHintLabel = new JLabel(" ");

    public SettingsPage(AppContext ctx, AppFrame frame)
    {
        super(ctx, frame);
        PillButton saveButton = new PillButton("保存设置", "check", PillButton.Kind.PRIMARY);
        saveButton.setHorizontalPadding(18);
        saveButton.addActionListener(e -> saveSettings());
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(new EmptyBorder(14, 28, 10, 28));
        JLabel topHint = Components.hint("启动参数与本地账户文件安全；修改后点击右侧“保存设置”");
        topBar.add(topHint, BorderLayout.WEST);
        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        headerRight.setOpaque(false);
        headerRight.add(saveButton);
        topBar.add(headerRight, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        JPanel content = Components.scrollColumn();
        content.setLayout(new GridBagLayout());
        content.setBorder(new EmptyBorder(0, 28, 22, 28));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.gridy = 0;
        c.insets = new java.awt.Insets(0, 0, 16, 0);
        content.add(buildGameCard(), c);
        c.gridy = 1;
        c.insets = new java.awt.Insets(0, 0, 16, 0);
        content.add(securityHost, c);
        c.gridy = 2;
        c.insets = new java.awt.Insets(0, 0, 0, 0);
        content.add(buildDataCard(), c);
        c.gridy = 3;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        content.add(Box.createVerticalGlue(), c);
        add(Components.scrollPane(content, false), BorderLayout.CENTER);
    }

    private JComponent buildGameCard()
    {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
        card.setRadius(16);
        card.setFill(Theme.CARD);
        card.setBorderColor(Theme.BORDER);
        card.setBorder(new EmptyBorder(18, 20, 16, 20));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = Components.sectionTitle("游戏与启动");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = Components.hint("客户端区域需与账户一致：YuanShen.exe 为国服，GenshinImpact.exe 为国际服");
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(subtitle);
        card.add(titles, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 0;
        c.insets = new java.awt.Insets(0, 0, 10, 12);
        JLabel pathLabel = Components.label("游戏目录", 12.5f, Font.BOLD, Theme.TEXT);
        pathLabel.setPreferredSize(new Dimension(84, 28));
        form.add(pathLabel, c);

        c.gridx = 1;
        c.weightx = 1;
        c.insets = new java.awt.Insets(0, 0, 10, 8);
        gamePathField.setPreferredSize(new Dimension(300, 34));
        form.add(gamePathField, c);

        JPanel pathButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pathButtons.setOpaque(false);
        PillButton detect = compactButton("自动检测", "refresh", PillButton.Kind.SECONDARY);
        detect.addActionListener(e -> detectGame());
        PillButton browse = compactButton("浏览…", "folder", PillButton.Kind.SECONDARY);
        browse.addActionListener(e -> browseGame());
        pathButtons.add(detect);
        pathButtons.add(browse);
        c.gridx = 2;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        c.insets = new java.awt.Insets(0, 0, 10, 0);
        form.add(pathButtons, c);

        c.gridy = 1;
        c.gridx = 0;
        c.weightx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new java.awt.Insets(0, 0, 10, 12);
        JLabel argsLabel = Components.label("附加参数", 12.5f, Font.BOLD, Theme.TEXT);
        argsLabel.setPreferredSize(new Dimension(84, 28));
        form.add(argsLabel, c);
        c.gridx = 1;
        c.gridwidth = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new java.awt.Insets(0, 0, 10, 0);
        extraArgsField.setPreferredSize(new Dimension(300, 34));
        form.add(extraArgsField, c);

        c.gridy = 2;
        c.gridx = 1;
        c.gridwidth = 2;
        c.insets = new java.awt.Insets(0, 0, 2, 0);
        JLabel argsHint = Components.hint("登录票据 login_auth_ticket 由 YSL 自动添加；参数中的引号需要成对，不支持覆盖票据参数");
        form.add(argsHint, c);

        JPanel checks = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        checks.setOpaque(false);
        for (JCheckBox check : new JCheckBox[] { fullscreenCheck, borderlessCheck, exitAfterLaunchCheck })
        {
            check.setOpaque(false);
            check.setFont(Theme.font(12.5f));
            check.setForeground(Theme.TEXT);
            check.setFocusPainted(false);
            checks.add(check);
        }

        c.gridy = 3;
        c.gridx = 1;
        c.gridwidth = 2;
        c.insets = new java.awt.Insets(4, 0, 0, 0);
        form.add(checks, c);
        card.add(form, BorderLayout.CENTER);
        return card;
    }

    private static PillButton compactButton(String text, String icon, PillButton.Kind kind)
    {
        PillButton button = new PillButton(text, icon, kind);
        button.setButtonHeight(34);
        button.setHorizontalPadding(11);
        button.setFontSize(12f);
        button.setBold(false);
        return button;
    }

    private JComponent buildSecurityCard()
    {
        AccountStore store = ctx.accounts();
        boolean encrypted = store.isEncrypted();
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10));
        card.setRadius(16);
        card.setFill(Theme.CARD);
        card.setBorderColor(Theme.BORDER);
        card.setBorder(new EmptyBorder(18, 20, 16, 20));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        RoundedPanel badge = new RoundedPanel(new BorderLayout(), encrypted ? Theme.SUCCESS_SOFT : Theme.WARNING_SOFT, 12);
        badge.setPreferredSize(new Dimension(42, 42));
        JLabel icon = new JLabel(Icons.of(encrypted ? "lock" : "unlock", 20, encrypted ? Theme.SUCCESS : Theme.WARNING));
        icon.setHorizontalAlignment(SwingConstants.CENTER);
        badge.add(icon, BorderLayout.CENTER);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = Components.sectionTitle(encrypted ? "账户文件已使用密码加密" : "账户文件未加密");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = Components.hint(encrypted
            ? "文件：.ysl/accounts.enc · AES-256-GCM · PBKDF2-HMAC-SHA256"
            : "文件：.ysl/accounts.json · 明文 JSON，可直接读取其中的 token");
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(subtitle);

        JPanel left = new JPanel(new BorderLayout(12, 0));
        left.setOpaque(false);
        left.add(badge, BorderLayout.WEST);
        left.add(titles, BorderLayout.CENTER);
        header.add(left, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.setOpaque(false);
        if (encrypted)
        {
            PillButton change = compactButton("修改密码", null, PillButton.Kind.SECONDARY);
            change.addActionListener(e -> changePassword());
            PillButton disable = compactButton("关闭密码保护", "unlock", PillButton.Kind.DANGER);
            disable.addActionListener(e -> disableEncryption());
            buttons.add(change);
            buttons.add(disable);
        }
        else
        {
            PillButton enable = compactButton("启用密码保护", "lock", PillButton.Kind.PRIMARY);
            enable.addActionListener(e -> enableEncryption());
            buttons.add(enable);
        }

        header.add(buttons, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        String description = encrypted
            ? "启动 YSL 时需要输入密码解锁账户文件。密码只用于本地加密，忘记密码后无法恢复，只能删除 .ysl/accounts.enc 后重新登录。"
                + "\n密码只防直接拷贝文件，无法防御能读取进程内存或记录键盘的恶意软件。"
            : "启用密码后，账户凭据改存为加密的 accounts.enc，启动时需要输入密码解锁；明文 accounts.json 会被删除。"
                + "\n密码只防直接拷贝文件，无法防御恶意软件；忘记密码后无法恢复，只能删除 .ysl/accounts.enc 后重新登录。";
        javax.swing.JTextArea area = Components.wrappedText(description, 620, 12f, Theme.MUTED);
        card.add(area, BorderLayout.CENTER);
        return card;
    }

    private void rebuildSecurity()
    {
        securityHost.removeAll();
        securityHost.add(buildSecurityCard(), BorderLayout.CENTER);
        securityHost.revalidate();
        securityHost.repaint();
    }

    private JComponent buildDataCard()
    {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 8));
        card.setRadius(16);
        card.setFill(Theme.CARD);
        card.setBorderColor(Theme.BORDER);
        card.setBorder(new EmptyBorder(18, 20, 16, 20));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = Components.sectionTitle("数据目录");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        dataDirLabel.setFont(Theme.font(12f));
        dataDirLabel.setForeground(Theme.TEXT);
        dataDirLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(title);
        titles.add(Box.createVerticalStrut(4));
        titles.add(dataDirLabel);
        header.add(titles, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.setOpaque(false);
        PillButton openDir = compactButton("打开数据目录", "folder", PillButton.Kind.SECONDARY);
        openDir.addActionListener(e -> openFolder(ctx.paths().dataDir()));
        PillButton openLogs = compactButton("打开日志目录", "list", PillButton.Kind.SECONDARY);
        openLogs.addActionListener(e -> openFolder(ctx.paths().logsDir()));
        buttons.add(openDir);
        buttons.add(openLogs);
        header.add(buttons, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        dataHintLabel.setText("config.json（启动器设置） · accounts.json / accounts.enc（账户凭据） · gacha/<UID>.json（抽卡记录） · logs/ysl.log（日志）");
        dataHintLabel.setFont(Theme.font(11.5f));
        dataHintLabel.setForeground(Theme.FAINT);
        card.add(dataHintLabel, BorderLayout.CENTER);
        return card;
    }

    private void openFolder(Path folder)
    {
        if (!Os.openDirectory(folder))
        {
            Dialogs.error(frame, "无法打开目录", "未能打开目录：\n" + folder);
        }
    }

    @Override
    public void refresh()
    {
        AppConfig config = ctx.config();
        gamePathField.setText(config.gamePath == null ? "" : config.gamePath);
        extraArgsField.setText(config.extraArgs == null ? "" : config.extraArgs);
        fullscreenCheck.setSelected(config.fullscreen);
        borderlessCheck.setSelected(config.borderless);
        exitAfterLaunchCheck.setSelected(config.exitAfterLaunch);
        dataDirLabel.setText(ctx.paths().dataDir().toString());
        rebuildSecurity();
    }

    private void saveSettings()
    {
        String path = gamePathField.getText() == null ? "" : gamePathField.getText().trim();
        if (!path.isEmpty() && !Files.isRegularFile(Path.of(path)))
        {
            Dialogs.error(frame, "游戏路径无效", "找不到游戏程序：\n" + path + "\n\n请重新选择 YuanShen.exe 或 GenshinImpact.exe。");
            gamePathField.requestFocusInWindow();
            return;
        }

        String args = extraArgsField.getText() == null ? "" : extraArgsField.getText().trim();
        try
        {
            GameLauncher.splitCommandLine(args);
        }
        catch (Exception ex)
        {
            Dialogs.error(frame, "附加参数无效", ex.getMessage());
            extraArgsField.requestFocusInWindow();
            return;
        }

        AppConfig config = ctx.config();
        config.gamePath = path;
        config.extraArgs = args;
        config.fullscreen = fullscreenCheck.isSelected();
        config.borderless = borderlessCheck.isSelected();
        config.exitAfterLaunch = exitAfterLaunchCheck.isSelected();
        ctx.saveConfig();
        ctx.notifyChanged();
        frame.setStatus("设置已保存");
    }

    private void detectGame()
    {
        Path found = GameLocator.detectPath();
        if (found == null)
        {
            Dialogs.info(frame, "未找到游戏", "没有在常见安装目录或 Unity 日志中找到原神客户端，请手动浏览选择。");
            return;
        }

        gamePathField.setText(found.toString());
        frame.setStatus("已检测到游戏，点击“保存设置”后生效：" + found);
    }

    private void browseGame()
    {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择原神客户端程序");
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        chooser.setFileFilter(new FileNameExtensionFilter("原神客户端 (*.exe)", "exe"));
        String current = gamePathField.getText() == null ? "" : gamePathField.getText().trim();
        if (!current.isEmpty())
        {
            File file = new File(current);
            chooser.setCurrentDirectory(file.getParentFile());
            chooser.setSelectedFile(file);
        }

        if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION && chooser.getSelectedFile() != null)
        {
            gamePathField.setText(chooser.getSelectedFile().getAbsolutePath());
            frame.setStatus("已选择游戏程序，点击“保存设置”后生效");
        }
    }

    private void enableEncryption()
    {
        char[] password = PasswordDialog.askNew(frame, "启用密码保护",
            "为账户文件设置一个密码（至少 4 位）。\n"
                + "忘记密码将无法恢复账户，只能删除 .ysl/accounts.enc 后重新登录；密码只防直接拷贝文件，不防恶意软件。",
            4);
        if (password == null)
        {
            return;
        }

        try
        {
            ctx.accounts().enableEncryption(password);
            rebuildSecurity();
            frame.setStatus("已启用账户密码保护（AES-256-GCM）");
            Dialogs.info(frame, "已启用密码保护", "账户凭据已加密保存到 .ysl/accounts.enc。\n下次启动 YSL 时需要输入密码解锁。\n\n请记住密码：忘记后无法恢复。");
        }
        catch (Exception ex)
        {
            Log.error("启用账户加密失败", ex);
            Dialogs.error(frame, "启用失败", ex);
        }
        finally
        {
            Arrays.fill(password, '\0');
        }
    }

    private void changePassword()
    {
        char[] password = PasswordDialog.askNew(frame, "修改密码",
            "输入新的账户文件密码（至少 4 位）。\n忘记密码将无法恢复账户文件。", 4);
        if (password == null)
        {
            return;
        }

        try
        {
            ctx.accounts().changePassword(password);
            rebuildSecurity();
            frame.setStatus("账户文件密码已修改");
            Dialogs.info(frame, "密码已修改", "下次启动 YSL 时请使用新密码解锁。");
        }
        catch (Exception ex)
        {
            Log.error("修改账户密码失败", ex);
            Dialogs.error(frame, "修改失败", ex);
        }
        finally
        {
            Arrays.fill(password, '\0');
        }
    }

    private void disableEncryption()
    {
        boolean confirmed = Dialogs.confirm(frame, "关闭密码保护",
            "关闭后账户文件会以明文保存为 .ysl/accounts.json，任何能访问该目录的人都能读取其中的 token。\n\n确定要关闭吗？");
        if (!confirmed)
        {
            return;
        }

        try
        {
            ctx.accounts().disableEncryption();
            rebuildSecurity();
            frame.setStatus("已关闭账户密码保护，账户文件当前为明文");
        }
        catch (Exception ex)
        {
            Log.error("关闭账户密码保护失败", ex);
            Dialogs.error(frame, "关闭失败", ex);
        }
    }
}
