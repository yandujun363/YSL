// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import javax.swing.JButton;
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
import java.awt.geom.RoundRectangle2D;

/** A rounded button with a small set of semantic styles; avoids platform L&F look differences. */
public class PillButton extends JButton
{
    public enum Kind
    {
        PRIMARY, SECONDARY, SOFT, GHOST, DANGER, WHITE
    }

    private Kind kind;
    private String iconName;
    private int buttonHeight = 36;
    private int hPadding = 16;
    private float fontSize = 13f;
    private boolean bold = true;
    private boolean hover;

    public PillButton(String text, Kind kind)
    {
        this(text, null, kind);
    }

    public PillButton(String text, String iconName, Kind kind)
    {
        super(text == null ? "" : text);
        this.iconName = iconName;
        this.kind = kind;
        setFont(Theme.font(Font.BOLD, fontSize));
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setBorder(null);
        setMargin(new java.awt.Insets(0, 0, 0, 0));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setRolloverEnabled(true);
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
        });
    }

    public void setKind(Kind kind)
    {
        this.kind = kind;
        repaint();
    }

    public Kind kind()
    {
        return kind;
    }

    public void setIconName(String iconName)
    {
        this.iconName = iconName;
        revalidate();
        repaint();
    }

    public void setButtonHeight(int buttonHeight)
    {
        this.buttonHeight = buttonHeight;
        revalidate();
    }

    public void setHorizontalPadding(int hPadding)
    {
        this.hPadding = hPadding;
        revalidate();
    }

    public void setFontSize(float fontSize)
    {
        this.fontSize = fontSize;
        setFont(Theme.font(bold ? Font.BOLD : Font.PLAIN, fontSize));
        revalidate();
    }

    public void setBold(boolean bold)
    {
        this.bold = bold;
        setFont(Theme.font(bold ? Font.BOLD : Font.PLAIN, fontSize));
        revalidate();
    }

    public boolean isHover()
    {
        return hover;
    }

    @Override
    public Dimension getPreferredSize()
    {
        Font font = getFont();
        FontMetrics metrics = getFontMetrics(font);
        String text = getText() == null ? "" : getText();
        int width = metrics.stringWidth(text);
        int iconSize = iconSize();
        if (iconSize > 0)
        {
            if (width > 0)
            {
                width += iconSize + 7;
            }
            else
            {
                width += iconSize;
            }
        }

        return new Dimension(width + hPadding * 2, buttonHeight);
    }

    @Override
    public Dimension getMinimumSize()
    {
        return getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize()
    {
        return getPreferredSize();
    }

    private int iconSize()
    {
        if (iconName == null || iconName.isBlank())
        {
            return 0;
        }

        return Math.round(fontSize + 4);
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        Graphics2D g2 = (Graphics2D) g.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            boolean enabled = isEnabled();
            boolean pressed = getModel().isPressed();
            boolean rollover = hover || getModel().isRollover();

            Colors colors = colors(pressed, rollover, enabled);
            if (colors.background != null)
            {
                g2.setColor(colors.background);
                g2.fill(new RoundRectangle2D.Float(0, 0, width, height, 12, 12));
            }

            if (colors.border != null)
            {
                g2.setColor(colors.border);
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, width - 1f, height - 1f, 12, 12));
            }

            if (isFocusOwner() && enabled)
            {
                g2.setColor(new Color(Theme.ACCENT_LIGHT.getRed(), Theme.ACCENT_LIGHT.getGreen(), Theme.ACCENT_LIGHT.getBlue(), 115));
                g2.draw(new RoundRectangle2D.Float(2.5f, 2.5f, width - 5f, height - 5f, 9, 9));
            }

            Font font = getFont();
            g2.setFont(font);
            FontMetrics metrics = g2.getFontMetrics();
            String text = getText() == null ? "" : getText();
            int textWidth = metrics.stringWidth(text);
            int iconSize = iconSize();
            int gap = iconSize > 0 && textWidth > 0 ? 7 : 0;
            int contentWidth = iconSize + gap + textWidth;
            int x = (width - contentWidth) / 2;
            int centerY = height / 2;
            if (iconSize > 0)
            {
                Icons.paint(g2, iconName, x, centerY - iconSize / 2, iconSize, colors.foreground);
                x += iconSize + gap;
            }

            if (!text.isEmpty())
            {
                g2.setColor(colors.foreground);
                int baseline = centerY + (metrics.getAscent() - metrics.getDescent()) / 2;
                g2.drawString(text, x, baseline);
            }
        }
        finally
        {
            g2.dispose();
        }
    }

    private Colors colors(boolean pressed, boolean rollover, boolean enabled)
    {
        if (!enabled)
        {
            return switch (kind)
            {
                case PRIMARY, WHITE -> new Colors(new Color(0x33, 0x39, 0x55), null, new Color(0x7E, 0x86, 0x9D));
                case SECONDARY -> new Colors(new Color(0x1B, 0x1E, 0x29), new Color(0x2A, 0x2F, 0x3E), new Color(0x5F, 0x67, 0x80));
                case SOFT -> new Colors(new Color(0x23, 0x28, 0x40), null, new Color(0x6F, 0x78, 0x95));
                case GHOST -> new Colors(null, null, new Color(0x5F, 0x67, 0x80));
                case DANGER -> new Colors(new Color(0x32, 0x24, 0x29), null, new Color(0x9A, 0x6A, 0x6E));
            };
        }

        return switch (kind)
        {
            case PRIMARY -> new Colors(pressed ? new Color(0x4B, 0x59, 0xAE)
                : rollover ? new Color(0x6A, 0x79, 0xCF) : Theme.ACCENT, null, new Color(0xF8, 0xF6, 0xFF));
            case SECONDARY -> new Colors(pressed ? new Color(0x25, 0x2A, 0x39)
                : rollover ? new Color(0x34, 0x3A, 0x4D) : new Color(0x2B, 0x30, 0x41), Theme.BORDER, Theme.TEXT);
            case SOFT -> new Colors(pressed ? new Color(0x25, 0x2C, 0x50)
                : rollover ? new Color(0x34, 0x3C, 0x6E) : Theme.ACCENT_SOFT, null, Theme.ACCENT_LIGHT);
            case GHOST -> new Colors(pressed ? new Color(0x2A, 0x2F, 0x40)
                : rollover ? new Color(0x24, 0x29, 0x38) : null, null, Theme.MUTED);
            case DANGER -> new Colors(pressed ? new Color(0x39, 0x22, 0x27)
                : rollover ? new Color(0x4B, 0x2D, 0x33) : Theme.DANGER_SOFT, null, Theme.DANGER);
            case WHITE -> new Colors(pressed ? new Color(0xE0, 0xE6, 0xF5)
                : rollover ? new Color(0xF0, 0xF3, 0xFB) : Color.WHITE, null, Theme.ACCENT);
        };
    }

    private static final class Colors
    {
        final Color background;
        final Color border;
        final Color foreground;

        Colors(Color background, Color border, Color foreground)
        {
            this.background = background;
            this.border = border;
            this.foreground = foreground;
        }
    }
}

