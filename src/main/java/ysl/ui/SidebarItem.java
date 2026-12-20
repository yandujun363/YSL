// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.model.Account;

import javax.swing.JComponent;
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

/**
 * HMCL AdvancedListItem-style sidebar entry: optional 32px avatar or 24px icon, a title,
 * and a subtitle. Selected rows use the secondary-container tint, hovering adds white alpha.
 */
public class SidebarItem extends JComponent
{
    private final String iconName;
    private final Avatar avatar;
    private String title;
    private String subtitle;
    private final Runnable onClick;
    private boolean selected;
    private boolean hover;
    private Account account;

    public SidebarItem(String iconName, String title, String subtitle, Runnable onClick)
    {
        this.iconName = iconName;
        this.avatar = null;
        this.title = title == null ? "" : title;
        this.subtitle = subtitle == null ? "" : subtitle;
        this.onClick = onClick;
        init();
    }

    public SidebarItem(String title, String subtitle, Runnable onClick)
    {
        this.iconName = null;
        this.avatar = new Avatar("?", 32);
        this.title = title == null ? "" : title;
        this.subtitle = subtitle == null ? "" : subtitle;
        this.onClick = onClick;
        init();
    }

    private void init()
    {
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter()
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
                if (e.getButton() == MouseEvent.BUTTON1 && onClick != null)
                {
                    onClick.run();
                }
            }
        });
    }

    public void setAccount(Account account)
    {
        this.account = account;
        if (account == null)
        {
            title = "未登录";
            subtitle = "点击添加账户";
            avatar.setName("?");
        }
        else
        {
            title = account.displayName();
            subtitle = account.regionLabel() + " · " + account.displayUid();
            avatar.setName(account.displayName());
        }

        repaint();
    }

    public void setSelected(boolean selected)
    {
        this.selected = selected;
        repaint();
    }

    @Override
    public Dimension getPreferredSize()
    {
        return new Dimension(230, 58);
    }

    @Override
    public Dimension getMaximumSize()
    {
        return new Dimension(Integer.MAX_VALUE, 58);
    }

    @Override
    public Dimension getMinimumSize()
    {
        return new Dimension(160, 58);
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
            int height = getHeight();
            if (selected)
            {
                g.setColor(new Color(0xD0, 0xD5, 0xFD, 52));
                g.fillRect(0, 0, width, height);
            }
            else if (hover)
            {
                g.setColor(new Color(255, 255, 255, 18));
                g.fillRect(0, 0, width, height);
            }

            if (avatar != null)
            {
                avatar.setBounds(16, (height - 32) / 2, 32, 32);
                Graphics2D ag = (Graphics2D) g.create();
                ag.translate(16, (height - 32) / 2);
                avatar.paint(ag);
                ag.dispose();
            }
            else
            {
                Icons.paint(g, iconName, 20, (height - 24) / 2, 24,
                    selected ? Color.WHITE : new Color(0xEC, 0xEE, 0xF7));
            }

            int textX = 62;
            g.setFont(Theme.font(selected ? Font.BOLD : Font.PLAIN, 14.5f));
            FontMetrics titleMetrics = g.getFontMetrics();
            boolean hasSubtitle = subtitle != null && !subtitle.isBlank();
            int titleBaseline;
            if (hasSubtitle)
            {
                titleBaseline = height / 2 - 2;
            }
            else
            {
                titleBaseline = (height - titleMetrics.getHeight()) / 2 + titleMetrics.getAscent();
            }

            g.setColor(new Color(0xF4, 0xF5, 0xFA));
            g.drawString(elide(title, titleMetrics, Math.max(20, width - textX - 12)), textX, titleBaseline);

            if (hasSubtitle)
            {
                g.setFont(Theme.font(11.5f));
                FontMetrics subtitleMetrics = g.getFontMetrics();
                g.setColor(new Color(0xAD, 0xB5, 0xC8));
                g.drawString(elide(subtitle, subtitleMetrics, Math.max(20, width - textX - 12)), textX,
                    height / 2 + subtitleMetrics.getAscent() + 1);
            }
        }
        finally
        {
            g.dispose();
        }
    }

    private static String elide(String value, FontMetrics metrics, int maxWidth)
    {
        if (value == null)
        {
            return "";
        }

        if (metrics.stringWidth(value) <= maxWidth)
        {
            return value;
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

