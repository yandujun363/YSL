// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Procedurally painted launcher wallpaper (original artwork, no third-party image assets).
 * The composition is a bright sky, distant mountains, a lake and a small floating island,
 * loosely inspired by open-world fantasy key art.
 */
public final class BackgroundArt
{
    public static final int WIDTH = 1920;
    public static final int HEIGHT = 1080;
    private static volatile BufferedImage image;

    private BackgroundArt()
    {
    }

    public static BufferedImage image()
    {
        BufferedImage local = image;
        if (local == null)
        {
            synchronized (BackgroundArt.class)
            {
                local = image;
                if (local == null)
                {
                    local = paint();
                    image = local;
                }
            }
        }

        return local;
    }

    private static BufferedImage paint()
    {
        BufferedImage img = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            drawSky(g);
            drawClouds(g);
            drawFarMountains(g);
            drawMidMountains(g);
            drawFloatingIsland(g);
            drawLake(g);
            drawForeground(g);
            drawBirds(g);
            drawVignette(g);
        }
        finally
        {
            g.dispose();
        }

        return img;
    }

    private static void drawSky(Graphics2D g)
    {
        LinearGradientPaint sky = new LinearGradientPaint(
            new Point2D.Float(0, 0), new Point2D.Float(0, 650),
            new float[] { 0f, 0.42f, 0.78f, 1f },
            new Color[] {
                new Color(0x2E, 0x6C, 0xD8),
                new Color(0x5C, 0x9F, 0xE8),
                new Color(0xAE, 0xD6, 0xF7),
                new Color(0xF6, 0xE6, 0xC8)
            });
        g.setPaint(sky);
        g.fillRect(0, 0, WIDTH, 650);

        // Warm sun glow behind the clouds.
        RadialGradientPaint sun = new RadialGradientPaint(
            new Point2D.Float(1430, 230), 330f,
            new float[] { 0f, 0.25f, 0.65f, 1f },
            new Color[] {
                new Color(255, 248, 222, 235),
                new Color(255, 242, 200, 140),
                new Color(255, 236, 190, 45),
                new Color(255, 236, 190, 0)
            });
        g.setPaint(sun);
        g.fill(new Ellipse2D.Double(1100, -100, 660, 660));
    }

    private static void drawClouds(Graphics2D g)
    {
        Composite old = g.getComposite();
        drawCloud(g, 320, 190, 1.35, 150);
        drawCloud(g, 820, 130, 1.0, 120);
        drawCloud(g, 1210, 300, 1.45, 150);
        drawCloud(g, 1680, 180, 1.15, 130);
        drawCloud(g, 1920, 390, 1.6, 110);
        drawCloud(g, 610, 430, 0.85, 80);
        drawCloud(g, 1500, 470, 0.75, 75);
        g.setComposite(old);

        // Long thin cloud streaks close to the horizon.
        for (int i = 0; i < 8; i++)
        {
            double x = 80 + i * 245 + (i % 2) * 70;
            double y = 510 + (i % 3) * 28;
            g.setColor(new Color(255, 255, 255, 34 + (i % 3) * 10));
            g.fill(new RoundRectangle2D.Double(x, y, 280 + (i % 2) * 110, 12, 12, 12));
        }
    }

    private static void drawCloud(Graphics2D g, double cx, double cy, double scale, int alpha)
    {
        double[][] puffs = {
            {-120, 8, 110}, {-45, -28, 135}, {50, -38, 150}, {140, -8, 115}, {215, 18, 78},
            {-10, 34, 120}, {95, 38, 125}, {-185, 32, 70}
        };
        for (double[] puff : puffs)
        {
            float x = (float) (cx + puff[0] * scale);
            float y = (float) (cy + puff[1] * scale);
            float r = (float) (puff[2] * scale);
            RadialGradientPaint paint = new RadialGradientPaint(
                new Point2D.Float(x, y - r * 0.18f), r,
                new float[] { 0f, 0.55f, 1f },
                new Color[] {
                    new Color(255, 255, 255, Math.min(255, alpha + 45)),
                    new Color(252, 253, 255, Math.max(0, alpha - 30)),
                    new Color(245, 250, 255, 0)
                });
            g.setPaint(paint);
            g.fill(new Ellipse2D.Double(x - r, y - r * 0.72, r * 2, r * 1.44));
        }

        // Cooler underside shadow.
        RadialGradientPaint shadow = new RadialGradientPaint(
            new Point2D.Float((float) cx + 20, (float) cy + 54 * (float) scale),
            (float) (180 * scale),
            new float[] { 0f, 1f },
            new Color[] { new Color(105, 140, 190, Math.max(0, alpha / 2)), new Color(105, 140, 190, 0) });
        g.setPaint(shadow);
        g.fill(new Ellipse2D.Double(cx - 170 * scale, cy + 8 * scale, 360 * scale, 100 * scale));
    }

    private static void drawFarMountains(Graphics2D g)
    {
        Path2D far = new Path2D.Double();
        far.moveTo(0, 610);
        far.lineTo(0, 520);
        far.lineTo(150, 430);
        far.lineTo(280, 480);
        far.lineTo(430, 360);
        far.lineTo(560, 450);
        far.lineTo(700, 390);
        far.lineTo(850, 500);
        far.lineTo(980, 465);
        far.lineTo(1120, 540);
        far.lineTo(1270, 470);
        far.lineTo(1400, 390);
        far.lineTo(1510, 445);
        far.lineTo(1640, 350);
        far.lineTo(1770, 430);
        far.lineTo(1920, 380);
        far.lineTo(1920, 610);
        far.closePath();
        g.setColor(new Color(122, 154, 198, 205));
        g.fill(far);

        // Snow caps on the taller peaks.
        g.setColor(new Color(240, 247, 255, 185));
        snowCap(g, 430, 360, 80, 56);
        snowCap(g, 1640, 350, 92, 66);
        snowCap(g, 1400, 390, 68, 46);

        // Atmospheric haze band.
        LinearGradientPaint haze = new LinearGradientPaint(
            new Point2D.Float(0, 440), new Point2D.Float(0, 620),
            new float[] { 0f, 1f },
            new Color[] { new Color(235, 245, 255, 0), new Color(235, 245, 255, 120) });
        g.setPaint(haze);
        g.fillRect(0, 430, WIDTH, 190);
    }

    private static void snowCap(Graphics2D g, double peakX, double peakY, double halfWidth, double height)
    {
        Path2D snow = new Path2D.Double();
        snow.moveTo(peakX, peakY);
        snow.lineTo(peakX + halfWidth, peakY + height);
        snow.lineTo(peakX + halfWidth * 0.45, peakY + height * 0.62);
        snow.lineTo(peakX + halfWidth * 0.18, peakY + height * 0.92);
        snow.lineTo(peakX - halfWidth * 0.12, peakY + height * 0.58);
        snow.lineTo(peakX - halfWidth * 0.5, peakY + height * 0.98);
        snow.closePath();
        g.fill(snow);
    }

    private static void drawMidMountains(Graphics2D g)
    {
        Path2D mid = new Path2D.Double();
        mid.moveTo(0, 625);
        mid.lineTo(0, 570);
        mid.curveTo(120, 520, 220, 560, 330, 545);
        mid.curveTo(470, 515, 560, 585, 700, 580);
        mid.curveTo(830, 560, 930, 585, 1060, 600);
        mid.curveTo(1190, 545, 1300, 570, 1410, 560);
        mid.curveTo(1560, 528, 1690, 550, 1810, 575);
        mid.curveTo(1860, 580, 1890, 590, 1920, 590);
        mid.lineTo(1920, 625);
        mid.closePath();
        g.setColor(new Color(70, 111, 148, 235));
        g.fill(mid);

        // A warmer, closer ridge.
        Path2D near = new Path2D.Double();
        near.moveTo(0, 640);
        near.curveTo(220, 600, 380, 628, 560, 605);
        near.curveTo(690, 590, 790, 630, 900, 625);
        near.curveTo(1020, 600, 1100, 620, 1220, 630);
        near.curveTo(1390, 605, 1520, 625, 1670, 615);
        near.curveTo(1800, 600, 1880, 610, 1920, 620);
        near.lineTo(1920, 650);
        near.closePath();
        g.setColor(new Color(49, 95, 105, 235));
        g.fill(near);

        // Tiny distant tree line.
        g.setColor(new Color(37, 80, 80, 200));
        for (int i = 0; i < 70; i++)
        {
            int x = 40 + i * 27 + (i % 3) * 5;
            int treeH = 16 + (i * 7) % 16;
            g.fill(new Ellipse2D.Double(x, 622 - treeH, 14, treeH * 1.3));
        }
    }

    private static void drawFloatingIsland(Graphics2D g)
    {
        double cx = 1120;
        double top = 322;
        // Rock underside.
        Path2D rock = new Path2D.Double();
        rock.moveTo(cx - 170, top + 32);
        rock.curveTo(cx - 120, top + 95, cx - 70, top + 150, cx + 10, top + 205);
        rock.curveTo(cx + 75, top + 150, cx + 125, top + 100, cx + 170, top + 42);
        rock.closePath();
        g.setColor(new Color(67, 85, 116, 235));
        g.fill(rock);

        // Rock highlight / grass base.
        Path2D lit = new Path2D.Double();
        lit.moveTo(cx - 155, top + 36);
        lit.curveTo(cx - 90, top + 105, cx - 25, top + 135, cx + 5, top + 190);
        lit.curveTo(cx + 10, top + 120, cx + 55, top + 80, cx + 100, top + 50);
        lit.closePath();
        g.setColor(new Color(90, 110, 143, 190));
        g.fill(lit);

        // Grassy top.
        Path2D grassTop = new Path2D.Double();
        grassTop.moveTo(cx - 185, top + 38);
        grassTop.curveTo(cx - 120, top - 8, cx - 40, top - 25, cx + 30, top - 10);
        grassTop.curveTo(cx + 95, top - 30, cx + 150, top - 8, cx + 190, top + 42);
        grassTop.curveTo(cx + 95, top + 64, cx - 90, top + 62, cx - 185, top + 38);
        grassTop.closePath();
        g.setColor(new Color(91, 160, 113, 245));
        g.fill(grassTop);
        g.setColor(new Color(125, 190, 132, 170));
        g.fill(new Ellipse2D.Double(cx - 110, top - 12, 170, 28));

        // Small tower silhouette on the island.
        g.setColor(new Color(233, 238, 247, 215));
        g.fill(new RoundRectangle2D.Double(cx - 34, top - 112, 26, 104, 4, 4));
        g.fill(new RoundRectangle2D.Double(cx + 8, top - 88, 20, 82, 4, 4));
        g.setColor(new Color(64, 82, 112, 225));
        Path2D roof = new Path2D.Double();
        roof.moveTo(cx - 45, top - 110);
        roof.lineTo(cx - 21, top - 168);
        roof.lineTo(cx + 3, top - 110);
        roof.closePath();
        g.fill(roof);
        Path2D roof2 = new Path2D.Double();
        roof2.moveTo(cx + 2, top - 86);
        roof2.lineTo(cx + 18, top - 126);
        roof2.lineTo(cx + 34, top - 86);
        roof2.closePath();
        g.fill(roof2);
        g.setColor(new Color(255, 235, 173, 220));
        g.fill(new RoundRectangle2D.Double(cx - 25, top - 88, 8, 12, 3, 3));

        // Waterfall from the island rim into the lake.
        LinearGradientPaint fall = new LinearGradientPaint(
            new Point2D.Double(cx + 62, top + 28), new Point2D.Double(cx + 70, 840),
            new float[] { 0f, 0.5f, 1f },
            new Color[] { new Color(205, 236, 255, 200), new Color(190, 228, 252, 120), new Color(220, 242, 255, 0) });
        g.setPaint(fall);
        g.fill(new RoundRectangle2D.Double(cx + 55, top + 26, 20, 520, 14, 14));
        g.setColor(new Color(255, 255, 255, 80));
        g.fill(new RoundRectangle2D.Double(cx + 61, top + 36, 5, 420, 5, 5));

        // Hanging vines / roots.
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(72, 115, 96, 210));
        for (int i = 0; i < 7; i++)
        {
            double x = cx - 125 + i * 43;
            g.draw(new java.awt.geom.Line2D.Double(x, top + 46, x + 6, top + 88 + (i % 3) * 18));
        }

        // Faint glow under the island.
        RadialGradientPaint glow = new RadialGradientPaint(
            new Point2D.Float((float) cx, 620), 280f,
            new float[] { 0f, 1f },
            new Color[] { new Color(228, 244, 255, 35), new Color(228, 244, 255, 0) });
        g.setPaint(glow);
        g.fill(new Ellipse2D.Double(cx - 280, 420, 560, 400));
    }

    private static void drawLake(Graphics2D g)
    {
        LinearGradientPaint water = new LinearGradientPaint(
            new Point2D.Float(0, 630), new Point2D.Float(0, HEIGHT),
            new float[] { 0f, 0.3f, 0.72f, 1f },
            new Color[] {
                new Color(112, 170, 210),
                new Color(66, 132, 172),
                new Color(33, 88, 123),
                new Color(18, 53, 80)
            });
        g.setPaint(water);
        g.fillRect(0, 630, WIDTH, HEIGHT - 630);

        // Sun reflection path.
        LinearGradientPaint reflection = new LinearGradientPaint(
            new Point2D.Float(1380, 630), new Point2D.Float(1250, HEIGHT),
            new float[] { 0f, 0.55f, 1f },
            new Color[] { new Color(255, 241, 205, 120), new Color(255, 232, 185, 45), new Color(255, 232, 185, 0) });
        g.setPaint(reflection);
        Path2D glowPath = new Path2D.Double();
        glowPath.moveTo(1250, 632);
        glowPath.lineTo(1520, 632);
        glowPath.lineTo(1720, HEIGHT);
        glowPath.lineTo(980, HEIGHT);
        glowPath.closePath();
        g.fill(glowPath);

        Random random = new Random(20261220);
        for (int i = 0; i < 130; i++)
        {
            int y = 650 + random.nextInt(HEIGHT - 660);
            double t = (y - 630.0) / (HEIGHT - 630.0);
            int length = 30 + (int) (t * 180) + random.nextInt(70);
            int x = random.nextInt(WIDTH + 200) - 100;
            int alpha = 12 + (int) (t * 38) + random.nextInt(14);
            g.setColor(new Color(190, 228, 250, Math.min(90, alpha)));
            g.fill(new RoundRectangle2D.Double(x, y, length, 2 + t * 4, 8, 8));
        }

        // Soft reflected island/waterfall shimmer.
        for (int i = 0; i < 24; i++)
        {
            g.setColor(new Color(210, 238, 255, 22 + random.nextInt(22)));
            g.fill(new RoundRectangle2D.Double(1150 + random.nextInt(90) - 45, 648 + i * 14, 60 + random.nextInt(80), 4, 6, 6));
        }
    }

    private static void drawForeground(Graphics2D g)
    {
        // Right cliff with a large tree silhouette.
        Path2D cliff = new Path2D.Double();
        cliff.moveTo(1540, HEIGHT);
        cliff.curveTo(1620, 900, 1720, 820, 1810, 800);
        cliff.curveTo(1870, 790, 1900, 780, 1920, 780);
        cliff.lineTo(1920, HEIGHT);
        cliff.closePath();
        g.setColor(new Color(24, 54, 55));
        g.fill(cliff);

        Path2D cliffGrass = new Path2D.Double();
        cliffGrass.moveTo(1600, 930);
        cliffGrass.curveTo(1680, 855, 1760, 812, 1920, 786);
        cliffGrass.lineTo(1920, 818);
        cliffGrass.curveTo(1810, 838, 1730, 878, 1660, 950);
        cliffGrass.closePath();
        g.setColor(new Color(52, 104, 72));
        g.fill(cliffGrass);

        // Tree trunk and canopy.
        g.setColor(new Color(40, 45, 38));
        g.fill(new RoundRectangle2D.Double(1775, 610, 38, 220, 16, 16));
        Path2D branch = new Path2D.Double();
        branch.moveTo(1794, 710);
        branch.curveTo(1750, 660, 1720, 640, 1700, 610);
        branch.lineTo(1712, 600);
        branch.curveTo(1738, 632, 1768, 650, 1800, 680);
        branch.closePath();
        g.fill(branch);
        g.setColor(new Color(36, 78, 62));
        drawFoliage(g, 1760, 540, 170, 115);
        drawFoliage(g, 1875, 600, 135, 95);
        drawFoliage(g, 1680, 610, 110, 80);
        g.setColor(new Color(62, 124, 84, 180));
        drawFoliage(g, 1735, 505, 95, 60);
        drawFoliage(g, 1840, 565, 85, 55);

        // Left foreground slope (mostly behind the sidebar, but visible at the bottom).
        Path2D leftSlope = new Path2D.Double();
        leftSlope.moveTo(0, HEIGHT);
        leftSlope.lineTo(0, 880);
        leftSlope.curveTo(180, 860, 300, 900, 460, 960);
        leftSlope.curveTo(570, 1000, 650, 1035, 720, HEIGHT);
        leftSlope.closePath();
        g.setColor(new Color(27, 62, 58));
        g.fill(leftSlope);
        g.setColor(new Color(54, 110, 78, 190));
        g.fill(new Ellipse2D.Double(-80, 880, 620, 90));

        // Bushes at the bottom.
        Random random = new Random(77);
        for (int i = 0; i < 28; i++)
        {
            double x = random.nextInt(WIDTH + 200) - 100;
            double y = HEIGHT - 10 - random.nextInt(70);
            double w = 80 + random.nextInt(150);
            double h = 40 + random.nextInt(60);
            g.setColor(new Color(22 + random.nextInt(16), 55 + random.nextInt(26), 46 + random.nextInt(20), 205));
            g.fill(new Ellipse2D.Double(x, y, w, h));
        }

        // Wind-blown petals / leaves.
        for (int i = 0; i < 36; i++)
        {
            double x = random.nextInt(WIDTH);
            double y = 200 + random.nextInt(750);
            double size = 4 + random.nextInt(6);
            g.setColor(new Color(255, 228, 240, 80 + random.nextInt(80)));
            g.fill(new Ellipse2D.Double(x, y, size * 1.6, size));
        }
    }

    private static void drawFoliage(Graphics2D g, double cx, double cy, double rx, double ry)
    {
        g.fill(new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2));
        g.fill(new Ellipse2D.Double(cx - rx * 1.35, cy - ry * 0.2, rx * 1.4, ry * 1.3));
        g.fill(new Ellipse2D.Double(cx + rx * 0.1, cy - ry * 0.35, rx * 1.45, ry * 1.35));
        g.fill(new Ellipse2D.Double(cx - rx * 0.6, cy - ry * 1.05, rx * 1.2, ry * 0.95));
    }

    private static void drawBirds(Graphics2D g)
    {
        g.setColor(new Color(40, 63, 88, 160));
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int[][] birds = { { 1320, 360, 18 }, { 1370, 335, 12 }, { 1260, 395, 10 }, { 690, 275, 14 }, { 740, 255, 9 } };
        for (int[] bird : birds)
        {
            int x = bird[0];
            int y = bird[1];
            int s = bird[2];
            g.draw(new java.awt.geom.QuadCurve2D.Double(x - s, y, x - s * 0.4, y - s * 0.55, x, y));
            g.draw(new java.awt.geom.QuadCurve2D.Double(x, y, x + s * 0.4, y - s * 0.55, x + s, y));
        }
    }

    private static void drawVignette(Graphics2D g)
    {
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver);
        // Darken left and bottom slightly for the sidebar / launch button contrast.
        LinearGradientPaint left = new LinearGradientPaint(
            new Point2D.Float(0, 0), new Point2D.Float(520, 0),
            new float[] { 0f, 1f },
            new Color[] { new Color(8, 12, 22, 115), new Color(8, 12, 22, 0) });
        g.setPaint(left);
        g.fillRect(0, 0, 520, HEIGHT);
        LinearGradientPaint bottom = new LinearGradientPaint(
            new Point2D.Float(0, HEIGHT - 260), new Point2D.Float(0, HEIGHT),
            new float[] { 0f, 1f },
            new Color[] { new Color(6, 10, 18, 0), new Color(6, 10, 18, 100) });
        g.setPaint(bottom);
        g.fillRect(0, HEIGHT - 260, WIDTH, 260);
        g.setComposite(old);
    }
}

