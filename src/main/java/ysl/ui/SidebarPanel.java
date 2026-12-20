// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.core.Version;
import ysl.model.Account;
import ysl.service.AppContext;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * HMCL-style translucent navigation rail: category headers with underlines, an account
 * entry at the top, two-line items and a compact version label at the bottom.
 */
public final class SidebarPanel extends JPanel
{
    public static final int WIDTH = 270;
    private final Map<AppFrame.PageId, SidebarItem> navItems = new EnumMap<>(AppFrame.PageId.class);
    private final SidebarItem accountItem;

    public SidebarPanel(AppContext ctx, Consumer<AppFrame.PageId> onNavigate)
    {
        super(new BorderLayout());
        setOpaque(false);
        setPreferredSize(new Dimension(WIDTH, 100));

        accountItem = new SidebarItem("未登录", "点击添加账户", () -> onNavigate.accept(AppFrame.PageId.ACCOUNTS));
        accountItem.setAccount(ctx.selectedAccount());

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(12, 0, 8, 0));
        addCategory(content, "账户");
        addItem(content, accountItem, null);
        content.add(Box.createVerticalStrut(8));
        addCategory(content, "游戏");
        addItem(content, makeItem(AppFrame.PageId.NOTES, "clock", "实时便笺", "树脂 · 委托 · 签到", onNavigate), AppFrame.PageId.NOTES);
        addItem(content, makeItem(AppFrame.PageId.GACHA, "sparkles", "抽卡分析", "祈愿记录与保底统计", onNavigate), AppFrame.PageId.GACHA);
        content.add(Box.createVerticalStrut(8));
        addCategory(content, "通用");
        addItem(content, makeItem(AppFrame.PageId.SETTINGS, "settings", "设置", "启动参数与账户安全", onNavigate), AppFrame.PageId.SETTINGS);
        addItem(content, makeItem(AppFrame.PageId.ABOUT, "info", "关于", "参考、许可证与声明", onNavigate), AppFrame.PageId.ABOUT);
        content.add(Box.createVerticalGlue());
        add(content, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(6, 18, 14, 16));
        JLabel version = new JLabel(Version.APP_NAME + " " + Version.VERSION + " · " + Version.LICENSE);
        version.setFont(Theme.font(10.5f));
        version.setForeground(new Color(255, 255, 255, 135));
        bottom.add(version, BorderLayout.WEST);
        add(bottom, BorderLayout.SOUTH);
    }

    private SidebarItem makeItem(AppFrame.PageId id, String icon, String title, String subtitle,
                                 Consumer<AppFrame.PageId> onNavigate)
    {
        return new SidebarItem(icon, title, subtitle, () -> onNavigate.accept(id));
    }

    private void addCategory(JPanel content, String text)
    {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.PLAIN, 12.5f));
        label.setForeground(new Color(0xE6, 0xE8, 0xF2));
        label.setBorder(javax.swing.BorderFactory.createCompoundBorder(
            javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(255, 255, 255, 95)),
            new EmptyBorder(8, 16, 8, 16)));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        content.add(label);
    }

    private void addItem(JPanel content, SidebarItem item, AppFrame.PageId id)
    {
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(item);
        if (id != null)
        {
            navItems.put(id, item);
        }
    }

    public void setSelected(AppFrame.PageId selected)
    {
        accountItem.setSelected(selected == AppFrame.PageId.ACCOUNTS);
        for (Map.Entry<AppFrame.PageId, SidebarItem> entry : navItems.entrySet())
        {
            entry.getValue().setSelected(entry.getKey() == selected);
        }
    }

    public void refresh(Account selectedAccount)
    {
        accountItem.setAccount(selectedAccount);
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        Graphics2D g2 = (Graphics2D) g.create();
        try
        {
            g2.setColor(Theme.SIDEBAR_OVERLAY);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(new Color(255, 255, 255, 18));
            g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
        }
        finally
        {
            g2.dispose();
        }
    }
}

