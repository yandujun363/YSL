// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/** A JPanel that paints a rounded rectangle background (solid or vertical/horizontal gradient). */
public class RoundedPanel extends JPanel
{
    private int radius = 16;
    private Color fill = Theme.CARD;
    private Color gradientEnd = null;
    private Color borderColor = Theme.BORDER;
    private float borderWidth = 1f;

    public RoundedPanel()
    {
        this(null);
    }

    public RoundedPanel(LayoutManager layout)
    {
        super(layout);
        setOpaque(false);
    }

    public RoundedPanel(LayoutManager layout, Color fill, int radius)
    {
        super(layout);
        setOpaque(false);
        this.fill = fill;
        this.radius = radius;
        this.borderColor = null;
    }

    public void setFill(Color fill)
    {
        this.fill = fill;
        repaint();
    }

    public Color getFill()
    {
        return fill;
    }

    public void setGradient(Color start, Color end)
    {
        this.fill = start;
        this.gradientEnd = end;
        repaint();
    }

    public void setBorderColor(Color borderColor)
    {
        this.borderColor = borderColor;
        repaint();
    }

    public void setRadius(int radius)
    {
        this.radius = radius;
        repaint();
    }

    public int radius()
    {
        return radius;
    }

    public void setBorderWidth(float borderWidth)
    {
        this.borderWidth = borderWidth;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        Graphics2D g2 = (Graphics2D) g.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            if (width <= 0 || height <= 0)
            {
                return;
            }

            RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, width, height, radius, radius);
            if (gradientEnd != null)
            {
                g2.setPaint(new GradientPaint(0, 0, fill, width, height, gradientEnd));
            }
            else if (fill != null)
            {
                g2.setColor(fill);
            }

            if (fill != null)
            {
                g2.fill(shape);
            }

            if (borderColor != null && borderWidth > 0)
            {
                g2.setColor(borderColor);
                g2.setStroke(new java.awt.BasicStroke(borderWidth));
                float inset = borderWidth / 2f;
                g2.draw(new RoundRectangle2D.Float(inset, inset, width - borderWidth, height - borderWidth, radius, radius));
            }
        }
        finally
        {
            g2.dispose();
        }
    }
}

