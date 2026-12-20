// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Factory methods for the recurring small UI pieces. */
public final class Components
{
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        .withZone(ZoneId.systemDefault());

    private Components()
    {
    }

    public static JLabel label(String text, float size, int style, Color color)
    {
        JLabel label = new JLabel(text == null ? "" : text);
        label.setFont(Theme.font(style, size));
        label.setForeground(color);
        return label;
    }

    public static JLabel muted(String text)
    {
        return label(text, 12f, Font.PLAIN, Theme.MUTED);
    }

    public static JLabel hint(String text)
    {
        return label(text, 11.5f, Font.PLAIN, Theme.FAINT);
    }

    public static JLabel sectionTitle(String text)
    {
        return label(text, 15f, Font.BOLD, Theme.TEXT);
    }

    public static JTextField textField(String placeholder)
    {
        JTextField field = new JTextField();
        field.setFont(Theme.font(13f));
        field.setForeground(Theme.TEXT);
        field.putClientProperty("JTextField.placeholderText", placeholder == null ? "" : placeholder);
        field.putClientProperty("JComponent.roundRect", Boolean.TRUE);
        return field;
    }

    public static JPasswordField passwordField(String placeholder)
    {
        JPasswordField field = new JPasswordField();
        field.setFont(Theme.font(13f));
        field.putClientProperty("JTextField.placeholderText", placeholder == null ? "" : placeholder);
        field.putClientProperty("JComponent.roundRect", Boolean.TRUE);
        return field;
    }

    public static JPanel transparent(LayoutManager layout)
    {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    public static JPanel row(Component... components)
    {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);
        for (Component component : components)
        {
            panel.add(component);
        }

        return panel;
    }

    public static JPanel vertical(Component... components)
    {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (Component component : components)
        {
            if (component instanceof JComponent jc)
            {
                jc.setAlignmentX(Component.LEFT_ALIGNMENT);
            }

            panel.add(component);
        }

        return panel;
    }

    public static Component vgap(int height)
    {
        return Box.createVerticalStrut(height);
    }

    public static Component hgap(int width)
    {
        return Box.createHorizontalStrut(width);
    }

    public static JSeparator divider()
    {
        JSeparator separator = new JSeparator(SwingConstants.HORIZONTAL);
        separator.setForeground(Theme.BORDER);
        separator.setBackground(Theme.BORDER);
        separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return separator;
    }


    /** A vertical page container that always follows the viewport width inside a JScrollPane. */
    public static JPanel scrollColumn()
    {
        return new ScrollablePanel();
    }

    public static final class ScrollablePanel extends JPanel implements Scrollable
    {
        public ScrollablePanel()
        {
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize()
        {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction)
        {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction)
        {
            return Math.max(40, visibleRect.height - 40);
        }

        @Override
        public boolean getScrollableTracksViewportWidth()
        {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight()
        {
            return false;
        }
    }

    public static JScrollPane scrollPane(Component view, boolean horizontal)
    {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(horizontal
            ? ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED
            : ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        JScrollBar vertical = scroll.getVerticalScrollBar();
        vertical.setOpaque(false);
        return scroll;
    }

    public static JTextArea wrappedText(String text, int width, float size, Color color)
    {
        JTextArea area = new JTextArea(text == null ? "" : text);
        area.setEditable(false);
        area.setFocusable(true);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.font(size));
        area.setForeground(color);
        area.setBorder(null);
        area.setMargin(new java.awt.Insets(0, 0, 0, 0));
        area.setSize(new Dimension(Math.max(120, width), Short.MAX_VALUE));
        Dimension preferred = area.getPreferredSize();
        area.setSize(preferred);
        area.setPreferredSize(new Dimension(width, preferred.height));
        area.setMaximumSize(new Dimension(Integer.MAX_VALUE, preferred.height));
        area.setMinimumSize(new Dimension(Math.min(width, 120), preferred.height));
        return area;
    }

    /** Header used on the top of every page. {@code right} may be null. */
    public static JPanel pageHeader(String title, String subtitle, JComponent right)
    {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(22, 28, 14, 28));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel titleLabel = label(title, 24f, Font.BOLD, Theme.TEXT);
        JLabel subtitleLabel = label(subtitle, 12.5f, Font.PLAIN, Theme.MUTED);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(titleLabel);
        text.add(Box.createVerticalStrut(5));
        text.add(subtitleLabel);
        header.add(text, BorderLayout.CENTER);
        if (right != null)
        {
            header.add(right, BorderLayout.EAST);
        }

        return header;
    }

    public static void styleTable(JTable table)
    {
        table.setFont(Theme.font(13f));
        table.setForeground(Theme.TEXT);
        table.setBackground(Theme.CARD);
        table.setShowHorizontalLines(false);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setRowHeight(34);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(Theme.ACCENT_SOFT);
        table.setSelectionForeground(Theme.TEXT);
        table.setFocusable(false);
        table.setRowSelectionAllowed(true);
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 12f));
        table.getTableHeader().setForeground(Theme.MUTED);
        table.getTableHeader().setBackground(Theme.CARD);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer()
        {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focused,
                                                           int row, int column)
            {
                JLabel label = (JLabel) super.getTableCellRendererComponent(t, value, selected, focused, row, column);
                label.setFont(Theme.font(Font.BOLD, 12f));
                label.setForeground(Theme.MUTED);
                label.setBackground(Theme.CARD);
                label.setBorder(new EmptyBorder(0, 8, 0, 8));
                label.setVerticalAlignment(SwingConstants.CENTER);
                return label;
            }
        });
        JTableHeader header = table.getTableHeader();
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
    }

    public static String formatDuration(long seconds)
    {
        if (seconds <= 0)
        {
            return "";
        }

        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        if (days > 0)
        {
            return days + " 天 " + hours + " 小时";
        }

        if (hours > 0)
        {
            return hours + " 小时 " + minutes + " 分";
        }

        if (minutes > 0)
        {
            return minutes + " 分 " + secs + " 秒";
        }

        return secs + " 秒";
    }

    public static String formatTimestamp(long millis)
    {
        if (millis <= 0)
        {
            return "从未";
        }

        return TIME.format(Instant.ofEpochMilli(millis));
    }
}

