// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.core.Version;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Custom title bar in the style of HMCL's decorator: indigo bar, title at the left and
 * task/help/minimize/close buttons at the right. Also implements window dragging.
 */
public final class TitleBar extends JPanel
{
    private final JLabel titleLabel = new JLabel(Version.APP_NAME + " - " + Version.APP_LONG_NAME);
    private final TitleButton backButton;
    private Point dragStart;
    private Point windowStart;

    public TitleBar(Runnable onBack, Runnable onAccounts, Runnable onHelp)
    {
        super(new BorderLayout());
        setBackground(Theme.TITLE_BAR);
        setPreferredSize(new Dimension(100, 40));
        setBorder(new EmptyBorder(0, 4, 0, 0));

        // BoxLayout (unlike FlowLayout) honours alignmentY, so the title/logo sit on the
        // vertical centre line of the 40px bar instead of hugging its top edge.
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
        left.setOpaque(false);
        backButton = new TitleButton("arrowLeft", "返回主页", onBack);
        backButton.setVisible(false);
        backButton.setAlignmentY(Component.CENTER_ALIGNMENT);
        left.add(backButton);
        JLabel logo = new JLabel(new ImageIcon(Icons.appIcon(20)));
        logo.setBorder(new EmptyBorder(0, 6, 0, 0));
        logo.setAlignmentY(Component.CENTER_ALIGNMENT);
        left.add(logo);
        titleLabel.setFont(Theme.bold(14f));
        titleLabel.setForeground(new Color(0xF8, 0xF6, 0xFF));
        titleLabel.setBorder(new EmptyBorder(0, 8, 0, 0));
        titleLabel.setAlignmentY(Component.CENTER_ALIGNMENT);
        left.add(titleLabel);
        add(left, BorderLayout.WEST);

        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.X_AXIS));
        right.setOpaque(false);
        addTitleButton(right, new TitleButton("list", "账户管理", onAccounts));
        addTitleButton(right, new TitleButton("help", "关于 YSL", onHelp));
        addTitleButton(right, new TitleButton("minus", "最小化", this::minimize));
        addTitleButton(right, new TitleButton("close", "关闭", this::close));
        add(right, BorderLayout.EAST);

        installDrag(this);
        installDrag(left);
        installDrag(logo);
        installDrag(titleLabel);
    }

    private void installDrag(Component component)
    {
        MouseAdapter adapter = new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                if (e.isConsumed() || e.getButton() != MouseEvent.BUTTON1)
                {
                    return;
                }

                dragStart = e.getPoint();
                SwingUtilities.convertPointToScreen(dragStart, component);
                Window window = SwingUtilities.getWindowAncestor(TitleBar.this);
                windowStart = window == null ? null : window.getLocation();
            }

            @Override
            public void mouseDragged(MouseEvent e)
            {
                if (e.isConsumed() || dragStart == null || windowStart == null)
                {
                    return;
                }

                Window window = SwingUtilities.getWindowAncestor(TitleBar.this);
                if (window == null)
                {
                    return;
                }

                if (window instanceof Frame frame && (frame.getExtendedState() & Frame.MAXIMIZED_BOTH) != 0)
                {
                    return;
                }

                Point now = e.getPoint();
                SwingUtilities.convertPointToScreen(now, component);
                window.setLocation(windowStart.x + now.x - dragStart.x, windowStart.y + now.y - dragStart.y);
            }

            @Override
            public void mouseClicked(MouseEvent e)
            {
                if (e.getButton() == MouseEvent.BUTTON1 && e.getClickCount() == 2)
                {
                    toggleMaximize();
                }
            }
        };
        component.addMouseListener(adapter);
        component.addMouseMotionListener(adapter);
    }

    private static void addTitleButton(JPanel panel, TitleButton button)
    {
        button.setAlignmentY(Component.CENTER_ALIGNMENT);
        panel.add(button);
    }

    public void setPage(String title, boolean showBack)
    {
        titleLabel.setText(title == null ? Version.APP_NAME : title);
        backButton.setVisible(showBack);
        revalidate();
        repaint();
    }

    private void minimize()
    {
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window instanceof Frame frame)
        {
            frame.setExtendedState(frame.getExtendedState() | Frame.ICONIFIED);
        }
    }

    private void close()
    {
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window != null)
        {
            window.dispatchEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSING));
        }
    }

    private void toggleMaximize()
    {
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window instanceof Frame frame)
        {
            int state = frame.getExtendedState();
            frame.setExtendedState((state & Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH
                ? (state & ~Frame.MAXIMIZED_BOTH) : (state | Frame.MAXIMIZED_BOTH));
        }
    }

    private static final class TitleButton extends JButton
    {
        private final String iconName;
        private boolean hover;

        TitleButton(String iconName, String tooltip, Runnable action)
        {
            super();
            this.iconName = iconName;
            setToolTipText(tooltip);
            setPreferredSize(new Dimension(40, 40));
            setMinimumSize(new Dimension(40, 40));
            setMaximumSize(new Dimension(40, 40));
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(null);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(e -> action.run());
            addMouseListener(new MouseAdapter()
            {
                @Override
                public void mouseEntered(MouseEvent e)
                {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e)
                {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g)
        {
            Graphics2D g2 = (Graphics2D) g.create();
            try
            {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (hover)
                {
                    g2.setColor(new Color(255, 255, 255, getModel().isPressed() ? 46 : 28));
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 0, 0));
                }

                int iconSize = 18;
                Icons.paint(g2, iconName, (getWidth() - iconSize) / 2, (getHeight() - iconSize) / 2,
                    iconSize, new Color(0xF8, 0xF6, 0xFF));
            }
            finally
            {
                g2.dispose();
            }
        }
    }
}
