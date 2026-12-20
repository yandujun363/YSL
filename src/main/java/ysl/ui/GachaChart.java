// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.model.GachaStats;

import javax.swing.JComponent;
import javax.swing.ToolTipManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Minimal rounded bar chart of five-star pity cost, drawn with Java2D. */
public final class GachaChart extends JComponent
{
    private static final int MAX_BARS = 24;
    private static final int MAX_PITY = 90;
    private final List<GachaStats.FiveStarEvent> events = new ArrayList<>();
    private final List<BarHit> hits = new ArrayList<>();
    private int hovered = -1;

    public GachaChart()
    {
        setOpaque(false);
        setPreferredSize(new Dimension(360, 220));
        setMinimumSize(new Dimension(200, 160));
        setToolTipText("");
        ToolTipManager.sharedInstance().registerComponent(this);
        MouseAdapter mouse = new MouseAdapter()
        {
            @Override
            public void mouseMoved(MouseEvent e)
            {
                int found = -1;
                for (int i = 0; i < hits.size(); i++)
                {
                    if (hits.get(i).rect.contains(e.getX(), e.getY()))
                    {
                        found = i;
                        break;
                    }
                }

                if (found != hovered)
                {
                    hovered = found;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
                if (hovered != -1)
                {
                    hovered = -1;
                    repaint();
                }
            }
        };
        addMouseMotionListener(mouse);
        addMouseListener(mouse);
    }

    /** Events should be in ascending time order; the chart keeps the newest {@code MAX_BARS}. */
    public void setEvents(List<GachaStats.FiveStarEvent> source)
    {
        events.clear();
        if (source != null)
        {
            int from = Math.max(0, source.size() - MAX_BARS);
            for (int i = from; i < source.size(); i++)
            {
                events.add(source.get(i));
            }
        }

        hovered = -1;
        repaint();
    }

    public static Color colorFor(String type)
    {
        return switch (type == null ? "" : type)
        {
            case "301" -> new Color(0x3D, 0x6E, 0xF7);
            case "302" -> new Color(0xE6, 0x8A, 0x35);
            case "200" -> new Color(0x2A, 0xA8, 0x86);
            case "100" -> new Color(0x8B, 0x6F, 0xE8);
            case "500" -> new Color(0x2B, 0xA8, 0xB8);
            default -> new Color(0x8A, 0x94, 0xA6);
        };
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
            hits.clear();
            if (width < 90 || height < 70)
            {
                return;
            }

            int left = 34;
            int right = 12;
            int top = 22;
            int bottom = 24;
            int chartWidth = width - left - right;
            int chartHeight = height - top - bottom;

            g2.setFont(Theme.font(10.5f));
            FontMetrics small = g2.getFontMetrics();
            g2.setColor(new Color(0x2A, 0x2F, 0x3F));
            g2.setStroke(new BasicStroke(1f));
            for (int value : new int[] { 0, 30, 60, 90 })
            {
                int y = top + chartHeight - Math.round(value / (float) MAX_PITY * chartHeight);
                g2.setColor(new Color(0x2F, 0x34, 0x45));
                g2.drawLine(left, y, width - right, y);
                g2.setColor(Theme.FAINT);
                String label = Integer.toString(value);
                g2.drawString(label, left - 8 - small.stringWidth(label), y + small.getAscent() / 2 - 1);
            }

            if (events.isEmpty())
            {
                g2.setFont(Theme.font(12f));
                g2.setColor(Theme.FAINT);
                String message = "暂无五星记录";
                FontMetrics metrics = g2.getFontMetrics();
                g2.drawString(message, left + (chartWidth - metrics.stringWidth(message)) / 2,
                    top + chartHeight / 2);
                return;
            }

            double average = 0;
            for (GachaStats.FiveStarEvent event : events)
            {
                average += event.cost;
            }

            average /= events.size();
            int avgY = top + chartHeight - (int) Math.round(Math.min(1.0, average / MAX_PITY) * chartHeight);
            g2.setColor(new Color(Theme.ACCENT_LIGHT.getRed(), Theme.ACCENT_LIGHT.getGreen(), Theme.ACCENT_LIGHT.getBlue(), 120));
            g2.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[] { 4f, 4f }, 0f));
            g2.drawLine(left, avgY, width - right, avgY);
            int count = events.size();
            float slot = chartWidth / (float) count;
            float barWidth = Math.max(4f, Math.min(20f, slot * 0.62f));
            for (int i = 0; i < count; i++)
            {
                GachaStats.FiveStarEvent event = events.get(i);
                int cost = Math.max(1, Math.min(MAX_PITY, event.cost));
                int barHeight = Math.max(2, Math.round(cost / (float) MAX_PITY * chartHeight));
                float x = left + i * slot + (slot - barWidth) / 2f;
                float y = top + chartHeight - barHeight;
                Color color = colorFor(event.type);
                if (i == hovered)
                {
                    color = color.darker();
                }

                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 235));
                g2.fill(new RoundRectangle2D.Float(x, y, barWidth, barHeight, Math.min(6f, barWidth), Math.min(6f, barWidth)));
                if (i == hovered)
                {
                    g2.setColor(Theme.TEXT);
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new RoundRectangle2D.Float(x, y, barWidth, barHeight, Math.min(6f, barWidth), Math.min(6f, barWidth)));
                }

                if (count <= 14 || barWidth >= 12)
                {
                    g2.setFont(Theme.font(9.5f));
                    String value = Integer.toString(event.cost);
                    int textWidth = g2.getFontMetrics().stringWidth(value);
                    if (textWidth < slot)
                    {
                        g2.setColor(Theme.MUTED);
                        g2.drawString(value, x + (barWidth - textWidth) / 2f, Math.max(top + 8, y - 4));
                    }
                }

                hits.add(new BarHit(new java.awt.Rectangle(Math.round(left + i * slot), top - 4,
                    Math.max(1, Math.round(slot)), chartHeight + 8), event));
            }

            g2.setColor(Theme.BORDER_STRONG);
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(left, top + chartHeight, width - right, top + chartHeight);
        }
        finally
        {
            g2.dispose();
        }
    }

    @Override
    public String getToolTipText(MouseEvent event)
    {
        if (event == null)
        {
            return null;
        }

        for (BarHit hit : hits)
        {
            if (hit.rect.contains(event.getX(), event.getY()))
            {
                GachaStats.FiveStarEvent item = hit.event;
                StringBuilder tip = new StringBuilder();
                tip.append(item.banner).append(" · ").append(item.name).append(" · ").append(item.cost).append(" 抽");
                if (item.time != null && !item.time.isBlank())
                {
                    tip.append(" · ").append(item.time);
                }

                return tip.toString();
            }
        }

        return null;
    }

    private static final class BarHit
    {
        final java.awt.Rectangle rect;
        final GachaStats.FiveStarEvent event;

        BarHit(java.awt.Rectangle rect, GachaStats.FiveStarEvent event)
        {
            this.rect = rect;
            this.event = event;
        }
    }
}

