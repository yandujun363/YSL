// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Paints the generated wallpaper scaled to cover the whole panel (cropping if necessary). */
public final class BackgroundPanel extends JPanel
{
    public BackgroundPanel(LayoutManager layout)
    {
        super(layout);
        setOpaque(true);
        setBackground(Theme.BG);
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        super.paintComponent(g);
        BufferedImage image = BackgroundArt.image();
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0)
        {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            double scale = Math.max(width / (double) BackgroundArt.WIDTH, height / (double) BackgroundArt.HEIGHT);
            int drawWidth = (int) Math.ceil(BackgroundArt.WIDTH * scale);
            int drawHeight = (int) Math.ceil(BackgroundArt.HEIGHT * scale);
            int x = (width - drawWidth) / 2;
            int y = (height - drawHeight) / 2;
            g2.drawImage(image, x, y, drawWidth, drawHeight, null);
            // Subtle top/bottom contrast so the title bar and launch button stay readable.
            g2.setColor(new Color(0, 0, 0, 20));
            g2.fillRect(0, 0, width, height);
        }
        finally
        {
            g2.dispose();
        }
    }
}

