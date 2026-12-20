// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/** Small vector icons drawn with Java2D so the launcher has no image asset dependency. */
public final class Icons
{
    private Icons()
    {
    }

    public static Icon of(String name, int size, Color color)
    {
        return new Icon()
        {
            @Override
            public void paintIcon(java.awt.Component c, Graphics g, int x, int y)
            {
                paint(g, name, x, y, size, color);
            }

            @Override
            public int getIconWidth()
            {
                return size;
            }

            @Override
            public int getIconHeight()
            {
                return size;
            }
        };
    }

    public static void paint(Graphics graphics, String name, int x, int y, int size, Color color)
    {
        if (graphics == null || name == null || size <= 0)
        {
            return;
        }

        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.translate(x, y);
            g.scale(size / 24.0, size / 24.0);
            g.setColor(color);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            draw(g, name);
        }
        finally
        {
            g.dispose();
        }
    }

    private static void draw(Graphics2D g, String name)
    {
        switch (name)
        {
            case "launch" ->
            {
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                Path2D play = new Path2D.Double();
                play.moveTo(10, 8.2);
                play.lineTo(17, 12);
                play.lineTo(10, 15.8);
                play.closePath();
                g.fill(play);
            }
            case "play" ->
            {
                Path2D play = new Path2D.Double();
                play.moveTo(7, 4.5);
                play.lineTo(19.5, 12);
                play.lineTo(7, 19.5);
                play.closePath();
                g.fill(play);
            }
            case "sparkles" ->
            {
                g.fill(star4(10.5, 9.5, 6.2));
                g.fill(star4(17.2, 16.8, 3.0));
                g.fill(new Ellipse2D.Double(5.2, 16.3, 2.4, 2.4));
            }
            case "user" ->
            {
                g.draw(new Ellipse2D.Double(8.2, 4.2, 7.6, 7.6));
                Path2D body = new Path2D.Double();
                body.moveTo(4.2, 20);
                body.curveTo(4.2, 15.6, 7.4, 13.6, 12, 13.6);
                body.curveTo(16.6, 13.6, 19.8, 15.6, 19.8, 20);
                g.draw(body);
            }
            case "settings" ->
            {
                g.draw(new Ellipse2D.Double(7.4, 7.4, 9.2, 9.2));
                g.draw(new Ellipse2D.Double(10.3, 10.3, 3.4, 3.4));
                for (int i = 0; i < 8; i++)
                {
                    double angle = Math.PI * i / 4.0;
                    double x1 = 12 + Math.cos(angle) * 6.6;
                    double y1 = 12 + Math.sin(angle) * 6.6;
                    double x2 = 12 + Math.cos(angle) * 9.1;
                    double y2 = 12 + Math.sin(angle) * 9.1;
                    g.draw(new java.awt.geom.Line2D.Double(x1, y1, x2, y2));
                }
            }
            case "info" ->
            {
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(new java.awt.geom.Line2D.Double(12, 11, 12, 17));
                g.fill(new Ellipse2D.Double(10.9, 7.0, 2.2, 2.2));
            }
            case "alert" ->
            {
                Path2D triangle = new Path2D.Double();
                triangle.moveTo(12, 3.5);
                triangle.lineTo(21.5, 20.2);
                triangle.lineTo(2.5, 20.2);
                triangle.closePath();
                g.draw(triangle);
                g.draw(new java.awt.geom.Line2D.Double(12, 9, 12, 14));
                g.fill(new Ellipse2D.Double(10.9, 16.2, 2.2, 2.2));
            }
            case "refresh" ->
            {
                g.draw(new Arc2D.Double(4, 4, 16, 16, 55, 285, Arc2D.OPEN));
                Path2D head = new Path2D.Double();
                head.moveTo(16.1, 4.3);
                head.lineTo(11.6, 5.3);
                head.moveTo(16.1, 4.3);
                head.lineTo(17.6, 8.7);
                g.draw(head);
            }
            case "folder" ->
            {
                Path2D folder = new Path2D.Double();
                folder.moveTo(3, 7);
                folder.lineTo(9, 7);
                folder.lineTo(11, 9.2);
                folder.lineTo(21, 9.2);
                folder.lineTo(21, 19.2);
                folder.lineTo(3, 19.2);
                folder.closePath();
                g.draw(folder);
            }
            case "download" ->
            {
                g.draw(new java.awt.geom.Line2D.Double(12, 4, 12, 15));
                Path2D head = new Path2D.Double();
                head.moveTo(7.3, 10.4);
                head.lineTo(12, 15);
                head.lineTo(16.7, 10.4);
                g.draw(head);
                g.draw(new java.awt.geom.Line2D.Double(4.5, 19.5, 19.5, 19.5));
            }
            case "upload" ->
            {
                g.draw(new java.awt.geom.Line2D.Double(12, 15, 12, 4));
                Path2D head = new Path2D.Double();
                head.moveTo(7.3, 8.6);
                head.lineTo(12, 4);
                head.lineTo(16.7, 8.6);
                g.draw(head);
                g.draw(new java.awt.geom.Line2D.Double(4.5, 19.5, 19.5, 19.5));
            }
            case "link" ->
            {
                Graphics2D left = (Graphics2D) g.create();
                left.translate(9.2, 14.5);
                left.rotate(-Math.PI / 4);
                left.draw(new RoundRectangle2D.Double(-5.5, -2.5, 11, 5, 5, 5));
                left.dispose();
                Graphics2D right = (Graphics2D) g.create();
                right.translate(14.8, 9.5);
                right.rotate(-Math.PI / 4);
                right.draw(new RoundRectangle2D.Double(-5.5, -2.5, 11, 5, 5, 5));
                right.dispose();
            }
            case "plus" ->
            {
                g.draw(new java.awt.geom.Line2D.Double(12, 5, 12, 19));
                g.draw(new java.awt.geom.Line2D.Double(5, 12, 19, 12));
            }
            case "trash" ->
            {
                g.draw(new java.awt.geom.Line2D.Double(4.5, 7, 19.5, 7));
                g.draw(new java.awt.geom.Line2D.Double(9, 7, 9, 4.5));
                g.draw(new java.awt.geom.Line2D.Double(9, 4.5, 15, 4.5));
                g.draw(new java.awt.geom.Line2D.Double(15, 4.5, 15, 7));
                Path2D can = new Path2D.Double();
                can.moveTo(6.5, 7);
                can.lineTo(7.5, 20);
                can.lineTo(16.5, 20);
                can.lineTo(17.5, 7);
                g.draw(can);
                g.draw(new java.awt.geom.Line2D.Double(10.2, 11, 10.5, 16.5));
                g.draw(new java.awt.geom.Line2D.Double(13.8, 11, 13.5, 16.5));
            }
            case "lock" ->
            {
                g.draw(new RoundRectangle2D.Double(5, 10.5, 14, 9.5, 3, 3));
                g.draw(new Arc2D.Double(8, 4, 8, 10, 0, 180, Arc2D.OPEN));
                g.draw(new java.awt.geom.Line2D.Double(8, 9, 8, 10.5));
                g.draw(new java.awt.geom.Line2D.Double(16, 9, 16, 10.5));
                g.fill(new Ellipse2D.Double(10.9, 13.9, 2.2, 2.2));
            }
            case "unlock" ->
            {
                g.draw(new RoundRectangle2D.Double(5, 10.5, 14, 9.5, 3, 3));
                g.draw(new Arc2D.Double(8, 4, 8, 10, 0, 180, Arc2D.OPEN));
                g.draw(new java.awt.geom.Line2D.Double(16, 9, 16, 10.5));
                g.fill(new Ellipse2D.Double(10.9, 13.9, 2.2, 2.2));
            }
            case "check" ->
            {
                Path2D check = new Path2D.Double();
                check.moveTo(4.5, 12.5);
                check.lineTo(9.6, 17.4);
                check.lineTo(19.5, 6.8);
                g.draw(check);
            }
            case "close" ->
            {
                g.draw(new java.awt.geom.Line2D.Double(6, 6, 18, 18));
                g.draw(new java.awt.geom.Line2D.Double(18, 6, 6, 18));
            }
            case "minus" ->
            {
                g.draw(new java.awt.geom.Line2D.Double(6, 12, 18, 12));
            }
            case "help" ->
            {
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                java.awt.Font oldFont = g.getFont();
                g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 15));
                java.awt.FontMetrics metrics = g.getFontMetrics();
                String mark = "?";
                g.drawString(mark, (24 - metrics.stringWidth(mark)) / 2f, (24 - metrics.getHeight()) / 2f + metrics.getAscent());
                g.setFont(oldFont);
            }
            case "arrowLeft", "chevronLeft" ->
            {
                Path2D path = new Path2D.Double();
                if ("arrowLeft".equals(name))
                {
                    path.moveTo(19, 12);
                    path.lineTo(5, 12);
                    path.moveTo(10.5, 6.5);
                    path.lineTo(5, 12);
                    path.lineTo(10.5, 17.5);
                }
                else
                {
                    path.moveTo(15, 5.5);
                    path.lineTo(8.5, 12);
                    path.lineTo(15, 18.5);
                }
                g.draw(path);
            }
            case "chevronRight" ->
            {
                Path2D path = new Path2D.Double();
                path.moveTo(9, 5.5);
                path.lineTo(15.5, 12);
                path.lineTo(9, 18.5);
                g.draw(path);
            }
            case "chevronDown" ->
            {
                Path2D path = new Path2D.Double();
                path.moveTo(5.5, 9);
                path.lineTo(12, 15.5);
                path.lineTo(18.5, 9);
                g.draw(path);
            }
            case "copy" ->
            {
                g.draw(new RoundRectangle2D.Double(8.5, 8.5, 11, 12, 2.5, 2.5));
                Path2D front = new Path2D.Double();
                front.moveTo(15.5, 8.5);
                front.lineTo(15.5, 5.5);
                front.quadTo(15.5, 4.5, 14.5, 4.5);
                front.lineTo(6, 4.5);
                front.quadTo(5, 4.5, 5, 5.5);
                front.lineTo(5, 14);
                front.quadTo(5, 15, 6, 15);
                front.lineTo(8.5, 15);
                g.draw(front);
            }
            case "star" -> g.fill(star5(12, 12, 9.2, 4.2));
            case "starOutline" -> g.draw(star5(12, 12, 9.2, 4.2));
            case "clock" ->
            {
                g.draw(new Ellipse2D.Double(3.5, 3.5, 17, 17));
                g.draw(new java.awt.geom.Line2D.Double(12, 7.5, 12, 12));
                g.draw(new java.awt.geom.Line2D.Double(12, 12, 15.3, 14.2));
            }
            case "target" ->
            {
                g.draw(new Ellipse2D.Double(3.5, 3.5, 17, 17));
                g.draw(new Ellipse2D.Double(8.2, 8.2, 7.6, 7.6));
                g.fill(new Ellipse2D.Double(10.6, 10.6, 2.8, 2.8));
            }
            case "list" ->
            {
                for (int row = 0; row < 3; row++)
                {
                    double y = 6.5 + row * 5.5;
                    g.fill(new Ellipse2D.Double(4.2, y - 1.1, 2.2, 2.2));
                    g.draw(new java.awt.geom.Line2D.Double(9.5, y, 19.5, y));
                }
            }
            case "qr" ->
            {
                g.draw(new RoundRectangle2D.Double(3.5, 3.5, 6.5, 6.5, 1.5, 1.5));
                g.draw(new RoundRectangle2D.Double(14, 3.5, 6.5, 6.5, 1.5, 1.5));
                g.draw(new RoundRectangle2D.Double(3.5, 14, 6.5, 6.5, 1.5, 1.5));
                g.fill(new Rectangle2D.Double(14.2, 14.2, 2.4, 2.4));
                g.fill(new Rectangle2D.Double(18.1, 14.2, 2.4, 2.4));
                g.fill(new Rectangle2D.Double(14.2, 18.1, 2.4, 2.4));
                g.fill(new Rectangle2D.Double(18.1, 18.1, 2.4, 2.4));
            }
            case "key" ->
            {
                g.draw(new Ellipse2D.Double(4, 7, 9, 9));
                g.draw(new java.awt.geom.Line2D.Double(12.2, 13.2, 20, 21));
                g.draw(new java.awt.geom.Line2D.Double(16.2, 17.2, 18.6, 14.8));
                g.draw(new java.awt.geom.Line2D.Double(18.4, 19.4, 20.4, 17.4));
            }
            case "shield" ->
            {
                Path2D shield = new Path2D.Double();
                shield.moveTo(12, 3.5);
                shield.lineTo(19.5, 6.5);
                shield.lineTo(19.5, 12.2);
                shield.curveTo(19.5, 16.6, 16.2, 19.5, 12, 21);
                shield.curveTo(7.8, 19.5, 4.5, 16.6, 4.5, 12.2);
                shield.lineTo(4.5, 6.5);
                shield.closePath();
                g.draw(shield);
                Path2D check = new Path2D.Double();
                check.moveTo(8.5, 12);
                check.lineTo(11, 14.5);
                check.lineTo(15.6, 9.6);
                g.draw(check);
            }
            case "external" ->
            {
                Path2D box = new Path2D.Double();
                box.moveTo(13, 5);
                box.lineTo(5, 5);
                box.lineTo(5, 19);
                box.lineTo(19, 19);
                box.lineTo(19, 11);
                g.draw(box);
                g.draw(new java.awt.geom.Line2D.Double(12, 12, 20, 4));
                Path2D head = new Path2D.Double();
                head.moveTo(14, 4);
                head.lineTo(20, 4);
                head.lineTo(20, 10);
                g.draw(head);
            }
            default -> g.draw(new Ellipse2D.Double(4, 4, 16, 16));
        }
    }

    private static Path2D star4(double cx, double cy, double radius)
    {
        Path2D path = new Path2D.Double();
        path.moveTo(cx, cy - radius);
        path.quadTo(cx, cy, cx + radius, cy);
        path.quadTo(cx, cy, cx, cy + radius);
        path.quadTo(cx, cy, cx - radius, cy);
        path.quadTo(cx, cy, cx, cy - radius);
        path.closePath();
        return path;
    }

    private static Path2D star5(double cx, double cy, double outer, double inner)
    {
        Path2D path = new Path2D.Double();
        for (int i = 0; i < 10; i++)
        {
            double radius = i % 2 == 0 ? outer : inner;
            double angle = -Math.PI / 2 + i * Math.PI / 5;
            double x = cx + Math.cos(angle) * radius;
            double y = cy + Math.sin(angle) * radius;
            if (i == 0)
            {
                path.moveTo(x, y);
            }
            else
            {
                path.lineTo(x, y);
            }
        }

        path.closePath();
        return path;
    }

    /** 16..256 px application icon, used for the window and the sidebar brand. */
    public static BufferedImage appIcon(int size)
    {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            float arc = size * 0.28f;
            RoundRectangle2D round = new RoundRectangle2D.Float(0, 0, size, size, arc, arc);
            g.setPaint(new GradientPaint(0, 0, new Color(0x3D, 0x6E, 0xF7),
                size, size, new Color(0x78, 0x56, 0xF5)));
            g.fill(round);
            g.setClip(round);
            g.setColor(new Color(255, 255, 255, 28));
            g.fill(new Ellipse2D.Double(size * 0.52, -size * 0.12, size * 0.66, size * 0.66));
            g.setColor(new Color(255, 255, 255, 20));
            g.fill(new Ellipse2D.Double(-size * 0.18, size * 0.62, size * 0.55, size * 0.55));
            g.setClip(null);

            String letter = "Y";
            g.setFont(new Font(Theme.family(), Font.BOLD, Math.max(8, Math.round(size * 0.56f))));
            FontMetrics metrics = g.getFontMetrics();
            int textX = (size - metrics.stringWidth(letter)) / 2;
            int textY = (size - metrics.getHeight()) / 2 + metrics.getAscent();
            g.setColor(Color.WHITE);
            g.drawString(letter, textX, textY);

            double spark = size * 0.135;
            g.setColor(new Color(255, 255, 255, 235));
            g.fill(star4(size * 0.765, size * 0.235, spark));
        }
        finally
        {
            g.dispose();
        }

        return image;
    }
}

