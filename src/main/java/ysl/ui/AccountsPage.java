// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.core.Log;
import ysl.model.Account;
import ysl.model.GameRole;
import ysl.service.AccountService;
import ysl.service.AppContext;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Account list + details, with QR / cookie import and CN credential refresh. */
public final class AccountsPage extends Page
{
    private final JPanel listContainer = new JPanel();
    private final CardLayout listLayout = new CardLayout();
    private final JPanel listBody = new JPanel(listLayout);
    private final JLabel countLabel = Components.sectionTitle("本地账户");
    private final JPanel detailHost = new JPanel(new BorderLayout());
    private final PillButton addQrButton = new PillButton("扫码登录", "qr", PillButton.Kind.PRIMARY);
    private final PillButton addCookieButton = new PillButton("导入 Cookie", "key", PillButton.Kind.SECONDARY);
    private boolean refreshing = false;

    public AccountsPage(AppContext ctx, AppFrame frame)
    {
        super(ctx, frame);
        JPanel headerButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerButtons.setOpaque(false);
        addQrButton.setHorizontalPadding(15);
        addQrButton.addActionListener(e -> QrLoginDialog.show(frame, this::onAccountAdded));
        addCookieButton.setHorizontalPadding(15);
        addCookieButton.addActionListener(e -> CookieImportDialog.show(frame, this::onAccountAdded));
        headerButtons.add(addQrButton);
        headerButtons.add(addCookieButton);
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(new EmptyBorder(14, 28, 10, 28));
        topBar.add(Components.hint("点击账户即可切换当前启动账户；凭据只保存在本机 .ysl 目录"), BorderLayout.WEST);
        topBar.add(headerButtons, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(0, 28, 22, 28));

        JComponent listCard = buildListCard();
        detailHost.setOpaque(false);

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        c.gridx = 0;
        c.weightx = 0.38;
        c.insets = new java.awt.Insets(0, 0, 0, 8);
        content.add(listCard, c);
        c.gridx = 1;
        c.weightx = 0.62;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new java.awt.Insets(0, 8, 0, 0);
        content.add(detailHost, c);
        add(content, BorderLayout.CENTER);
    }

    private JComponent buildListCard()
    {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 8));
        card.setRadius(16);
        card.setFill(Theme.CARD);
        card.setBorderColor(Theme.BORDER);
        card.setBorder(new EmptyBorder(16, 14, 10, 14));
        card.setMinimumSize(new Dimension(240, 200));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        countLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel hint = Components.hint("点击账户即可切换为当前启动账户");
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setBorder(new EmptyBorder(0, 6, 0, 6));
        header.add(countLabel);
        header.add(Box.createVerticalStrut(2));
        header.add(hint);
        card.add(header, BorderLayout.NORTH);

        listContainer.setOpaque(false);
        listContainer.setLayout(new BoxLayout(listContainer, BoxLayout.Y_AXIS));
        listContainer.setBorder(new EmptyBorder(2, 2, 4, 2));
        JScrollPane listScroll = Components.scrollPane(listContainer, false);
        listBody.setOpaque(false);
        listBody.add(listScroll, "list");
        EmptyState emptyState = new EmptyState("user", "还没有账户",
            "点击右上角“扫码登录”或“导入 Cookie / SToken”添加账户", null);
        listBody.add(emptyState, "empty");
        card.add(listBody, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh()
    {
        ctx.ensureSelection();
        List<Account> accounts = ctx.accounts().accounts();
        Account selected = ctx.selectedAccount();
        countLabel.setText("本地账户（" + accounts.size() + "）");
        rebuildList(accounts, selected);
        rebuildDetail(selected);
        if (!accounts.isEmpty() && !ctx.config().selectedAccountId.equals(selected.id))
        {
            ctx.selectAccount(selected.id);
        }
    }

    private void rebuildList(List<Account> accounts, Account selected)
    {
        listContainer.removeAll();
        for (Account account : accounts)
        {
            listContainer.add(buildAccountRow(account, selected != null && account.id.equals(selected.id)));
            listContainer.add(Box.createVerticalStrut(6));
        }

        if (!accounts.isEmpty())
        {
            listContainer.add(Box.createVerticalGlue());
        }

        listContainer.revalidate();
        listContainer.repaint();
        listLayout.show(listBody, accounts.isEmpty() ? "empty" : "list");
    }

    private JComponent buildAccountRow(Account account, boolean selected)
    {
        RoundedPanel row = new RoundedPanel(new BorderLayout(10, 0));
        row.setRadius(12);
        row.setFill(selected ? Theme.ACCENT_SOFT : null);
        row.setBorderColor(selected ? Theme.ACCENT_SOFT_2 : null);
        row.setBorder(new EmptyBorder(9, 10, 9, 10));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setPreferredSize(new Dimension(220, 62));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        Avatar avatar = new Avatar(account.displayName(), 38);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel name = Components.label(elide(account.displayName(), 14), 13f, Font.BOLD, Theme.TEXT);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sub = Components.label(account.regionLabel() + " · " + account.displayUid(), 11f, Font.PLAIN, Theme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(name);
        text.add(Box.createVerticalStrut(3));
        text.add(sub);
        row.add(avatar, BorderLayout.WEST);
        row.add(text, BorderLayout.CENTER);

        if (selected)
        {
            JLabel current = Components.label("当前", 11f, Font.BOLD, Theme.ACCENT);
            row.add(current, BorderLayout.EAST);
        }
        else
        {
            JLabel arrow = new JLabel(Icons.of("chevronRight", 15, Theme.FAINT));
            row.add(arrow, BorderLayout.EAST);
        }

        Runnable action = () -> selectAccount(account);
        installClick(row, action);
        installClick(avatar, action);
        installClick(text, action);
        installClick(name, action);
        installClick(sub, action);
        for (Component child : row.getComponents())
        {
            if (child instanceof JLabel)
            {
                installClick(child, action);
            }
        }

        return row;
    }

    private static void installClick(Component component, Runnable action)
    {
        component.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseClicked(MouseEvent e)
            {
                if (e.getButton() == MouseEvent.BUTTON1)
                {
                    action.run();
                }
            }
        });
    }

    private void selectAccount(Account account)
    {
        if (account == null)
        {
            return;
        }

        if (account.id.equals(ctx.config().selectedAccountId))
        {
            return;
        }

        if (ctx.selectAccount(account.id))
        {
            frame.setStatus("当前账户：" + account.displayName());
            refresh();
        }
    }

    private void rebuildDetail(Account account)
    {
        detailHost.removeAll();
        if (account == null)
        {
            RoundedPanel card = new RoundedPanel(new BorderLayout());
            card.setRadius(16);
            card.setFill(Theme.CARD);
            card.setBorderColor(Theme.BORDER);
            card.add(new EmptyState("user", "选择或添加账户",
                "登录后可以管理角色、查看实时便笺并启动游戏", null), BorderLayout.CENTER);
            detailHost.add(card, BorderLayout.CENTER);
        }
        else
        {
            detailHost.add(buildDetailCard(account), BorderLayout.CENTER);
        }

        detailHost.revalidate();
        detailHost.repaint();
    }

    private JComponent buildDetailCard(Account account)
    {
        RoundedPanel card = new RoundedPanel(new BorderLayout());
        card.setRadius(16);
        card.setFill(Theme.CARD);
        card.setBorderColor(Theme.BORDER);
        card.setBorder(new EmptyBorder(20, 24, 18, 24));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        Avatar avatar = new Avatar(account.displayName(), 54);
        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        JLabel name = Components.label(elide(account.displayName(), 22), 19f, Font.BOLD, Theme.TEXT);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sub = Components.label(account.regionLabel() + " · " + account.displayUid(), 12f, Font.PLAIN, Theme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        names.add(name);
        names.add(Box.createVerticalStrut(3));
        names.add(sub);
        header.add(avatar, BorderLayout.WEST);
        header.add(names, BorderLayout.CENTER);

        RoundedPanel currentBadge = new RoundedPanel(new BorderLayout(), Theme.ACCENT_SOFT, 12);
        currentBadge.setBorder(new EmptyBorder(4, 10, 4, 10));
        JLabel currentText = Components.label("当前账户", 11f, Font.BOLD, Theme.ACCENT);
        currentBadge.add(currentText, BorderLayout.CENTER);
        JPanel badgeWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
        badgeWrap.setOpaque(false);
        badgeWrap.add(currentBadge);
        header.add(badgeWrap, BorderLayout.EAST);
        content.add(header);
        content.add(Box.createVerticalStrut(12));
        content.add(Components.divider());
        content.add(Box.createVerticalStrut(10));

        JPanel info = new JPanel(new GridBagLayout());
        info.setOpaque(false);
        info.setAlignmentX(Component.LEFT_ALIGNMENT);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        int row = 0;
        GameRole role = account.primaryRole();
        String roleText = account.nickname == null || account.nickname.isBlank()
            ? (role != null && role.nickname != null ? role.nickname : "未绑定")
            : account.nickname + (account.level > 0 ? " · Lv." + account.level : "");
        String uidText = account.effectiveGameUid().isBlank() ? "未绑定"
            : account.effectiveGameUid() + (account.effectiveGameRegion().isBlank() ? "" : "（" + regionLabel(account.effectiveGameRegion()) + "）");
        addInfoRow(info, c, row++, "服务器", account.regionLabel(), Theme.TEXT);
        addInfoRow(info, c, row++, "游戏角色", roleText, Theme.TEXT);
        addInfoRow(info, c, row++, "游戏 UID", uidText, Theme.TEXT);
        addInfoRow(info, c, row++, "账号 ID", account.aid == null || account.aid.isBlank() ? "—" : account.aid, Theme.TEXT);
        addInfoRow(info, c, row++, "SToken", account.stoken == null || account.stoken.isBlank() ? "缺失" : "已保存（隐藏）",
            account.stoken == null || account.stoken.isBlank() ? Theme.DANGER : Theme.SUCCESS);
        if (account.isCn())
        {
            addInfoRow(info, c, row++, "LToken", account.ltoken == null || account.ltoken.isBlank() ? "未获取（启动前自动换取）" : "已保存（隐藏）",
                account.ltoken == null || account.ltoken.isBlank() ? Theme.WARNING : Theme.SUCCESS);
            addInfoRow(info, c, row++, "CookieToken", account.cookieToken == null || account.cookieToken.isBlank() ? "未获取（便笺/签到前自动换取）" : "已保存（隐藏）",
                account.cookieToken == null || account.cookieToken.isBlank() ? Theme.WARNING : Theme.SUCCESS);
        }
        else
        {
            addInfoRow(info, c, row++, "LToken", account.ltoken == null || account.ltoken.isBlank() ? "未保存" : "已保存（国际服启动不使用）", Theme.MUTED);
            addInfoRow(info, c, row++, "CookieToken", account.cookieToken == null || account.cookieToken.isBlank() ? "未保存" : "已保存（国际服便笺/签到未实现）", Theme.MUTED);
        }
        addInfoRow(info, c, row++, "最近刷新", Components.formatTimestamp(account.updatedAt), Theme.MUTED);
        content.add(info);

        if (account.roles != null && account.roles.size() > 1)
        {
            content.add(Box.createVerticalStrut(8));
            JPanel roleRow = new JPanel(new BorderLayout(12, 0));
            roleRow.setOpaque(false);
            roleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            roleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            JLabel roleLabel = Components.label("主角色", 12f, Font.PLAIN, Theme.MUTED);
            roleLabel.setPreferredSize(new Dimension(92, 28));
            JComboBox<String> roleCombo = new JComboBox<>();
            roleCombo.setFont(Theme.font(12.5f));
            roleCombo.setPreferredSize(new Dimension(260, 32));
            int selectedIndex = 0;
            boolean[] guard = { true };
            for (int i = 0; i < account.roles.size(); i++)
            {
                GameRole item = account.roles.get(i);
                roleCombo.addItem(elide(item.nickname, 14) + " · " + item.gameUid + " · " + item.regionLabel());
                if (item.chosen || (role != null && role.gameUid.equals(item.gameUid) && !hasChosen(account)))
                {
                    selectedIndex = i;
                }
            }

            roleCombo.setSelectedIndex(selectedIndex);
            roleCombo.addActionListener(e -> {
                if (guard[0])
                {
                    return;
                }

                int index = roleCombo.getSelectedIndex();
                if (index < 0 || index >= account.roles.size())
                {
                    return;
                }

                for (int i = 0; i < account.roles.size(); i++)
                {
                    account.roles.get(i).chosen = i == index;
                }

                account.applyPrimaryRole(account.roles.get(index));
                account.updatedAt = System.currentTimeMillis();
                ctx.saveAccounts();
                ctx.notifyChanged();
                SwingUtilities.invokeLater(AccountsPage.this::refresh);
                frame.setStatus("已切换主角色：" + account.roles.get(index).nickname);
            });
            guard[0] = false;
            roleRow.add(roleLabel, BorderLayout.WEST);
            roleRow.add(roleCombo, BorderLayout.CENTER);
            content.add(roleRow);
        }

        content.add(Box.createVerticalStrut(12));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        PillButton refreshButton = new PillButton("刷新登录状态", "refresh", PillButton.Kind.SECONDARY);
        refreshButton.setButtonHeight(34);
        refreshButton.setHorizontalPadding(13);
        refreshButton.setFontSize(12.5f);
        refreshButton.setBold(false);
        refreshButton.addActionListener(e -> refreshAccount(account, refreshButton, false));
        if (!account.isCn())
        {
            refreshButton.setEnabled(false);
            refreshButton.setToolTipText("国际服暂不支持自动刷新角色；可直接使用已保存的凭据启动和拉取抽卡记录");
        }

        PillButton renameButton = new PillButton("重命名", null, PillButton.Kind.SECONDARY);
        renameButton.setButtonHeight(34);
        renameButton.setHorizontalPadding(13);
        renameButton.setFontSize(12.5f);
        renameButton.setBold(false);
        renameButton.addActionListener(e -> renameAccount(account));

        PillButton deleteButton = new PillButton("删除", "trash", PillButton.Kind.DANGER);
        deleteButton.setButtonHeight(34);
        deleteButton.setHorizontalPadding(13);
        deleteButton.setFontSize(12.5f);
        deleteButton.setBold(false);
        deleteButton.addActionListener(e -> deleteAccount(account));
        actions.add(refreshButton);
        actions.add(renameButton);
        actions.add(deleteButton);
        content.add(actions);
        content.add(Box.createVerticalStrut(10));

        String warning = "凭据文件保存在 .ysl 目录中。如果这台电脑不只你一个人使用，建议在“设置”里开启账户密码保护。"
            + "YSL 不会上传或同步任何 token；密码保护只防直接拷贝文件，不能防御恶意软件。";
        RoundedPanel notice = new RoundedPanel(new BorderLayout());
        notice.setRadius(12);
        notice.setFill(Theme.WARNING_SOFT);
        notice.setBorderColor(null);
        notice.setBorder(new EmptyBorder(9, 11, 9, 11));
        notice.setAlignmentX(Component.LEFT_ALIGNMENT);
        javax.swing.JTextArea noticeText = Components.wrappedText(warning, 355, 11.5f,
            new Color(0x8A, 0x5A, 0x12));
        notice.add(noticeText, BorderLayout.CENTER);
        content.add(notice);

        card.add(content, BorderLayout.NORTH);
        return card;
    }

    private static boolean hasChosen(Account account)
    {
        for (GameRole role : account.roles)
        {
            if (role.chosen)
            {
                return true;
            }
        }

        return false;
    }

    private void addInfoRow(JPanel panel, GridBagConstraints c, int row, String name, String value, Color color)
    {
        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        c.insets = new java.awt.Insets(0, 0, 5, 12);
        JLabel key = Components.label(name, 12f, Font.PLAIN, Theme.MUTED);
        key.setPreferredSize(new Dimension(86, 20));
        panel.add(key, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new java.awt.Insets(0, 0, 5, 0);
        JLabel val = Components.label(value == null ? "" : value, 12.5f, Font.PLAIN, color);
        panel.add(val, c);
    }

    private static String regionLabel(String region)
    {
        return switch (region == null ? "" : region)
        {
            case "cn_gf01" -> "天空岛";
            case "cn_qd01" -> "世界树";
            case "os_usa" -> "America";
            case "os_euro" -> "Europe";
            case "os_asia" -> "Asia";
            case "os_cht" -> "TW/HK/MO";
            default -> region == null ? "" : region;
        };
    }

    private void onAccountAdded(Account account)
    {
        ctx.accounts().put(account);
        if (!ctx.saveAccounts())
        {
            Dialogs.error(frame, "保存失败", "账户已添加到内存，但写入 .ysl 目录失败。请检查目录权限和日志。");
        }

        ctx.selectAccount(account.id);
        refresh();
        frame.setStatus("已添加账户：" + account.displayName());
        if (account.isCn())
        {
            refreshAccount(account, null, true);
        }
        else
        {
            frame.setStatus("已添加国际服账户；可直接用于启动和抽取记录拉取");
        }
    }

    private void refreshAccount(Account account, PillButton button, boolean afterAdd)
    {
        if (refreshing)
        {
            return;
        }

        if (!account.isCn())
        {
            if (!afterAdd)
            {
                Dialogs.info(frame, "国际服", "国际服暂不支持自动刷新角色和凭证。已保存的 SToken 可直接用于启动和抽卡记录拉取。");
            }

            return;
        }

        refreshing = true;
        final String originalText = button == null ? "刷新登录状态" : button.getText();
        if (button != null)
        {
            button.setEnabled(false);
            button.setText("刷新中…");
        }

        frame.setStatus("正在刷新登录状态并获取游戏角色…");
        Background.run(this, () -> {
            AccountService.refreshCnAccount(account);
            return Boolean.TRUE;
        }, ok -> {
            refreshing = false;
            ctx.saveAccounts();
            ctx.notifyChanged();
            refresh();
            frame.setStatus("登录状态已刷新：" + account.displayName());
        }, error -> {
            refreshing = false;
            if (button != null)
            {
                button.setEnabled(true);
                button.setText(originalText);
            }

            Log.warn("刷新账户失败：" + error.getClass().getSimpleName());
            if (afterAdd)
            {
                Dialogs.warn(frame, "账户已添加，但刷新失败",
                    "账户已保存，但获取 LToken / 角色失败：\n" + Dialogs.friendly(error)
                        + "\n\n请检查网络后，在账户页点击“刷新登录状态”重试。");
            }
            else
            {
                Dialogs.error(frame, "刷新登录状态失败", error);
            }

            refresh();
            frame.setStatus("刷新登录状态失败");
        });
    }

    private void renameAccount(Account account)
    {
        String value = Dialogs.input(frame, "重命名账户", "设置显示名称（留空则使用游戏角色昵称）：", account.label);
        if (value == null)
        {
            return;
        }

        account.label = value.trim();
        ctx.saveAccounts();
        ctx.notifyChanged();
        refresh();
        frame.setStatus("已重命名账户：" + account.displayName());
    }

    private void deleteAccount(Account account)
    {
        boolean confirmed = Dialogs.confirm(frame, "删除账户",
            "删除账户“" + account.displayName() + "”？\n"
                + "这只会删除 YSL 本机保存的登录凭据，不会影响米游社 / HoYoLAB 账号本身，也不会删除抽卡记录。");
        if (!confirmed)
        {
            return;
        }

        ctx.accounts().remove(account.id);
        if (account.id.equals(ctx.config().selectedAccountId))
        {
            ctx.config().selectedAccountId = "";
            ctx.ensureSelection();
        }

        ctx.saveAccounts();
        ctx.notifyChanged();
        refresh();
        frame.setStatus("已删除账户：" + account.displayName());
    }

    private static String elide(String value, int max)
    {
        if (value == null)
        {
            return "";
        }

        return value.length() <= max ? value : value.substring(0, max - 1) + "…";
    }
}

