// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;

/** Summary metric card with a tinted icon badge. */
public class StatCard extends RoundedPanel
{
    private final JLabel valueLabel = new JLabel("—");
    private final JLabel subLabel = new JLabel(" ");
    private final RoundedPanel badge;
    private final JLabel iconLabel;
    private final String iconName;
    private Color accent = Theme.ACCENT;

    public StatCard(String title, String iconName)
    {
        super(new BorderLayout(12, 0));
        setFill(Theme.CARD);
        setRadius(14);
        setBorderColor(Theme.BORDER);
        setBorder(new EmptyBorder(14, 16, 14, 16));
        setPreferredSize(new Dimension(150, 94));
        this.iconName = iconName;

        badge = new RoundedPanel(new BorderLayout(), tint(Theme.ACCENT), 12);
        badge.setPreferredSize(new Dimension(42, 42));
        iconLabel = new JLabel(Icons.of(iconName, 20, Theme.ACCENT));
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        badge.add(iconLabel, BorderLayout.CENTER);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.font(12f));
        titleLabel.setForeground(Theme.MUTED);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        valueLabel.setFont(Theme.bold(21f));
        valueLabel.setForeground(Theme.TEXT);
        valueLabel.setAlignmentX(LEFT_ALIGNMENT);
        subLabel.setFont(Theme.font(11f));
        subLabel.setForeground(Theme.FAINT);
        subLabel.setAlignmentX(LEFT_ALIGNMENT);
        text.add(titleLabel);
        text.add(valueLabel);
        text.add(subLabel);

        add(badge, BorderLayout.WEST);
        add(text, BorderLayout.CENTER);
    }

    public void setAccent(Color accent)
    {
        this.accent = accent;
        badge.setFill(tint(accent));
        iconLabel.setIcon(Icons.of(iconName, 20, accent));
        repaint();
    }

    public void setData(String value, String sub)
    {
        valueLabel.setText(value == null || value.isBlank() ? "—" : value);
        subLabel.setText(sub == null || sub.isBlank() ? " " : sub);
    }

    private static Color tint(Color color)
    {
        double mix = 0.24;
        Color base = Theme.CARD;
        int r = (int) Math.round(base.getRed() * (1 - mix) + color.getRed() * mix);
        int g = (int) Math.round(base.getGreen() * (1 - mix) + color.getGreen() * mix);
        int b = (int) Math.round(base.getBlue() * (1 - mix) + color.getBlue() * mix);
        return new Color(Math.min(255, r), Math.min(255, g), Math.min(255, b));
    }
}

