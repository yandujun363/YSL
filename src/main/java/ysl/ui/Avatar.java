// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;

/** Round initial avatar with a stable gradient based on the display name. */
public class Avatar extends JComponent
{
    private static final Color[][] PALETTES = {
        { new Color(0x3D, 0x6E, 0xF7), new Color(0x78, 0x56, 0xF5) },
        { new Color(0x1E, 0xA8, 0x74), new Color(0x39, 0xB8, 0xA0) },
        { new Color(0xE8, 0x8B, 0x3A), new Color(0xE0, 0x5F, 0x6B) },
        { new Color(0x2B, 0xA8, 0xB8), new Color(0x3C, 0x77, 0xE0) },
        { new Color(0x7A, 0x5A, 0xF0), new Color(0xB5, 0x5C, 0xE0) }
    };

    private String name;
    private final int size;

    public Avatar(String name, int size)
    {
        this.name = name == null ? "" : name;
        this.size = size;
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
        setOpaque(false);
    }

    public void setName(String name)
    {
        this.name = name == null ? "" : name;
        repaint();
    }

    @Override
    public Dimension getPreferredSize()
    {
        return new Dimension(size, size);
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        Graphics2D g2 = (Graphics2D) g.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Color[] palette = PALETTES[Math.floorMod(name.hashCode(), PALETTES.length)];
            g2.setPaint(new GradientPaint(0, 0, palette[0], size, size, palette[1]));
            g2.fill(new Ellipse2D.Float(0, 0, size, size));
            String initial = name.isBlank() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.bold(Math.round(size * 0.42f)));
            FontMetrics metrics = g2.getFontMetrics();
            int x = (size - metrics.stringWidth(initial)) / 2;
            int y = (size - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.drawString(initial, x, y);
        }
        finally
        {
            g2.dispose();
        }
    }
}

