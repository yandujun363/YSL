// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/** Centered icon + title + description used when a list or chart has no data. */
public class EmptyState extends JPanel
{
    public EmptyState(String iconName, String title, String description, Component action)
    {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new EmptyBorder(18, 18, 18, 18));

        RoundedPanel circle = new RoundedPanel(new BorderLayout(), new Color(0x26, 0x2B, 0x3A), 28);
        circle.setPreferredSize(new Dimension(56, 56));
        circle.setMinimumSize(new Dimension(56, 56));
        circle.setMaximumSize(new Dimension(56, 56));
        circle.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel icon = new JLabel(Icons.of(iconName, 26, Theme.FAINT));
        icon.setHorizontalAlignment(SwingConstants.CENTER);
        circle.add(icon, BorderLayout.CENTER);

        JLabel titleLabel = new JLabel(title == null ? "" : title);
        titleLabel.setFont(Theme.bold(14f));
        titleLabel.setForeground(Theme.TEXT);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel descLabel = new JLabel(description == null ? "" : description);
        descLabel.setFont(Theme.font(12f));
        descLabel.setForeground(Theme.MUTED);
        descLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        descLabel.setHorizontalAlignment(SwingConstants.CENTER);

        add(Box.createVerticalGlue());
        add(circle);
        add(Box.createVerticalStrut(12));
        add(titleLabel);
        if (description != null && !description.isBlank())
        {
            add(Box.createVerticalStrut(4));
            add(descLabel);
        }

        if (action != null)
        {
            add(Box.createVerticalStrut(14));
            action.setFont(Theme.font(Font.PLAIN, 13f));
            if (action instanceof javax.swing.JComponent component)
            {
                component.setAlignmentX(Component.CENTER_ALIGNMENT);
            }

            add(action);
        }

        add(Box.createVerticalGlue());
    }
}

