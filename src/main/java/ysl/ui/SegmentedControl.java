// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** A compact pill-style segmented selector (used for gacha banner filters). */
public class SegmentedControl extends JPanel
{
    private final List<SegmentButton> buttons = new ArrayList<>();
    private final ButtonGroup group = new ButtonGroup();
    private final List<IntConsumer> listeners = new ArrayList<>();
    private int selectedIndex = 0;

    public SegmentedControl(String[] labels)
    {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
        setBorder(new EmptyBorder(3, 3, 3, 3));
        for (int i = 0; i < labels.length; i++)
        {
            int index = i;
            SegmentButton button = new SegmentButton(labels[i]);
            button.addActionListener((ActionEvent e) -> select(index, true));
            group.add(button);
            buttons.add(button);
            add(button);
        }

        if (!buttons.isEmpty())
        {
            buttons.get(0).setSelected(true);
        }
    }

    public void addChangeListener(IntConsumer listener)
    {
        if (listener != null)
        {
            listeners.add(listener);
        }
    }

    public int getSelectedIndex()
    {
        return selectedIndex;
    }

    public void setSelectedIndex(int index)
    {
        select(index, false);
    }

    private void select(int index, boolean fire)
    {
        if (index < 0 || index >= buttons.size())
        {
            return;
        }

        boolean changed = selectedIndex != index;
        selectedIndex = index;
        buttons.get(index).setSelected(true);
        for (SegmentButton button : buttons)
        {
            button.repaint();
        }

        if (fire && changed)
        {
            for (IntConsumer listener : listeners)
            {
                listener.accept(index);
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        Graphics2D g2 = (Graphics2D) g.create();
        try
        {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0x16, 0x1A, 0x24));
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
        }
        finally
        {
            g2.dispose();
        }
    }

    @Override
    public Dimension getPreferredSize()
    {
        int width = 6;
        int height = 34;
        for (SegmentButton button : buttons)
        {
            width += button.getPreferredSize().width;
        }

        return new Dimension(width, height);
    }

    @Override
    public Dimension getMaximumSize()
    {
        return getPreferredSize();
    }

    private static final class SegmentButton extends JToggleButton
    {
        SegmentButton(String text)
        {
            super(text);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(null);
            setFont(Theme.font(12.5f));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
        }

        @Override
        public Dimension getPreferredSize()
        {
            FontMetrics metrics = getFontMetrics(getFont());
            return new Dimension(metrics.stringWidth(getText()) + 22, 28);
        }

        @Override
        public Dimension getMaximumSize()
        {
            return getPreferredSize();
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
                if (isSelected())
                {
                    g2.setColor(new Color(0x34, 0x3A, 0x50));
                    g2.fill(new RoundRectangle2D.Float(0, 0, width, height, 9, 9));
                    g2.setColor(new Color(0x45, 0x4C, 0x66));
                    g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, width - 1f, height - 1f, 9, 9));
                }
                else if (getModel().isRollover())
                {
                    g2.setColor(new Color(0x24, 0x2A, 0x3A));
                    g2.fill(new RoundRectangle2D.Float(0, 0, width, height, 9, 9));
                }

                g2.setFont(Theme.font(isSelected() ? Font.BOLD : Font.PLAIN, 12.5f));
                g2.setColor(isSelected() ? Theme.ACCENT_LIGHT : Theme.MUTED);
                FontMetrics metrics = g2.getFontMetrics();
                int x = (width - metrics.stringWidth(getText())) / 2;
                int y = (height - metrics.getHeight()) / 2 + metrics.getAscent();
                g2.drawString(getText(), x, y);
            }
            finally
            {
                g2.dispose();
            }
        }
    }
}

