// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.model.Account;
import ysl.service.AppContext;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JSeparator;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * The HMCL-style launch pane: a 200px launch button plus a 30px account menu segment in
 * the bottom-right corner of the home page. Colors follow the default HMCL blue theme.
 */
public final class LaunchPane extends javax.swing.JComponent
{
    private static final int MAIN_WIDTH = 200;
    private static final int TOTAL_WIDTH = 230;
    private static final int HEIGHT = 55;
    private final AppContext ctx;
    private final Runnable onLaunch;
    private final Runnable onManageAccounts;
    private boolean launching;
    private boolean hover;
    private String subtitle = "";
    private String mainLabel = "启动游戏";

    public LaunchPane(AppContext ctx, Runnable onLaunch, Runnable onManageAccounts)
    {
        this.ctx = ctx;
        this.onLaunch = onLaunch;
        this.onManageAccounts = onManageAccounts;
        setOpaque(false);
        setPreferredSize(new Dimension(TOTAL_WIDTH, HEIGHT));
        setMinimumSize(new Dimension(TOTAL_WIDTH, HEIGHT));
        setMaximumSize(new Dimension(TOTAL_WIDTH, HEIGHT));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("使用当前账户的登录票据启动游戏（login_auth_ticket）");
        MouseAdapter mouse = new MouseAdapter()
        {
            @Override
            public void mouseEntered(MouseEvent e)
            {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
                hover = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e)
            {
                if (e.getButton() != MouseEvent.BUTTON1)
                {
                    return;
                }

                if (e.getX() >= MAIN_WIDTH)
                {
                    showAccountsMenu();
                }
                else if (onLaunch != null)
                {
                    onLaunch.run();
                }
            }
        };
        addMouseListener(mouse);
    }

    public void update(Account account)
    {
        if (account == null)
        {
            mainLabel = "添加账户";
            subtitle = "还未登录米游社 / HoYoLAB";
        }
        else
        {
            mainLabel = "启动游戏";
            subtitle = account.displayName() + " · " + account.displayUid();
        }

        repaint();
    }

    public void setLaunching(boolean launching)
    {
        this.launching = launching;
        repaint();
    }

    private void showAccountsMenu()
    {
        JPopupMenu menu = new JPopupMenu();
        List<Account> accounts = ctx.accounts().accounts();
        String selectedId = ctx.config().selectedAccountId;
        for (Account account : accounts)
        {
            boolean selected = account.id.equals(selectedId);
            JMenuItem item = new JMenuItem((selected ? "✓  " : "    ") + account.displayName()
                + "  ·  " + account.displayUid());
            item.setFont(Theme.font(selected ? Font.BOLD : Font.PLAIN, 13f));
            item.addActionListener(e -> ctx.selectAccount(account.id));
            menu.add(item);
        }

        if (accounts.isEmpty())
        {
            JMenuItem empty = new JMenuItem("还没有账户");
            empty.setEnabled(false);
            menu.add(empty);
        }

        JDarkMenuStyler.style(menu);
        menu.add(new JSeparator());
        JMenuItem manage = new JMenuItem("管理账户…");
        manage.setFont(Theme.font(13f));
        manage.addActionListener(e -> {
            if (onManageAccounts != null)
            {
                onManageAccounts.run();
            }
        });
        menu.add(manage);
        Dimension preferred = menu.getPreferredSize();
        menu.show(this, Math.max(0, TOTAL_WIDTH - preferred.width), -preferred.height - 6);
    }

    @Override
    protected void paintComponent(Graphics graphics)
    {
        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int width = getWidth();
            Color background = launching ? new Color(0x4A, 0x58, 0xA8)
                : hover ? new Color(0x69, 0x78, 0xCF) : new Color(0x5C, 0x6B, 0xC0);
            g.setColor(background);
            g.fill(new RoundRectangle2D.Float(0, 0, width, getHeight(), 6, 6));
            if (!launching)
            {
                g.setColor(new Color(255, 255, 255, 36));
                g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, width - 1f, getHeight() - 1f, 6, 6));
            }

            // Divider between the launch action and the account menu.
            g.setColor(new Color(0xFF, 0xFF, 0xFF, 78));
            g.drawLine(MAIN_WIDTH, 12, MAIN_WIDTH, getHeight() - 12);

            Color text = new Color(0xF8, 0xF6, 0xFF);
            g.setColor(text);
            Font mainFont = Theme.font(Font.PLAIN, 16f);
            g.setFont(mainFont);
            FontMetrics mainMetrics = g.getFontMetrics();
            String label = launching ? "正在启动…" : mainLabel;
            g.drawString(label, (MAIN_WIDTH - mainMetrics.stringWidth(label)) / 2, 24);
            if (subtitle != null && !subtitle.isBlank())
            {
                g.setFont(Theme.font(11.5f));
                FontMetrics subMetrics = g.getFontMetrics();
                g.setColor(new Color(0xF8, 0xF6, 0xFF, 220));
                String shown = elide(subtitle, subMetrics, MAIN_WIDTH - 24);
                g.drawString(shown, (MAIN_WIDTH - subMetrics.stringWidth(shown)) / 2, 42);
            }

            // Up-pointing caret for the account menu, like HMCL's launch pane.
            g.setColor(new Color(0xF8, 0xF6, 0xFF));
            Path2D caret = new Path2D.Double();
            double centerX = MAIN_WIDTH + (width - MAIN_WIDTH) / 2.0;
            double centerY = getHeight() / 2.0 - 1;
            caret.moveTo(centerX - 5.5, centerY + 3.5);
            caret.lineTo(centerX, centerY - 3.0);
            caret.lineTo(centerX + 5.5, centerY + 3.5);
            caret.closePath();
            g.fill(caret);
        }
        finally
        {
            g.dispose();
        }
    }

    private static String elide(String value, FontMetrics metrics, int maxWidth)
    {
        if (value == null || metrics.stringWidth(value) <= maxWidth)
        {
            return value == null ? "" : value;
        }

        String ellipsis = "…";
        int end = value.length();
        while (end > 0 && metrics.stringWidth(value.substring(0, end) + ellipsis) > maxWidth)
        {
            end--;
        }

        return value.substring(0, end) + ellipsis;
    }
}

