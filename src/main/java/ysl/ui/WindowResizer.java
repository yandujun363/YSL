// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import javax.swing.SwingUtilities;
import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Frame;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.AWTEventListener;
import java.awt.event.MouseEvent;

/** Edge resizing for an undecorated JFrame using a global mouse event listener. */
public final class WindowResizer
{
    private static final int BORDER = 6;
    private static final int N = 1;
    private static final int S = 2;
    private static final int W = 4;
    private static final int E = 8;

    private final java.awt.Window window;
    private final AWTEventListener listener;
    private int edges;
    private Point startPoint;
    private Rectangle startBounds;

    public WindowResizer(java.awt.Window window)
    {
        this.window = window;
        listener = this::onEvent;
        Toolkit.getDefaultToolkit().addAWTEventListener(listener,
            AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
    }

    public void dispose()
    {
        Toolkit.getDefaultToolkit().removeAWTEventListener(listener);
    }

    private void onEvent(AWTEvent raw)
    {
        if (!(raw instanceof MouseEvent event))
        {
            return;
        }

        if (!window.isShowing() || (window instanceof Frame frame && (frame.getExtendedState() & Frame.MAXIMIZED_BOTH) != 0))
        {
            edges = 0;
            return;
        }

        Object source = event.getSource();
        if (!(source instanceof Component component) || SwingUtilities.getWindowAncestor(component) != window)
        {
            return;
        }

        switch (event.getID())
        {
            case MouseEvent.MOUSE_MOVED ->
            {
                int hoverEdges = edgesAt(event.getXOnScreen(), event.getYOnScreen());
                if (hoverEdges != 0)
                {
                    component.setCursor(Cursor.getPredefinedCursor(cursorFor(hoverEdges)));
                }
                else if (isResizeCursor(component.getCursor()))
                {
                    component.setCursor(Cursor.getDefaultCursor());
                }
            }
            case MouseEvent.MOUSE_PRESSED ->
            {
                int pressedEdges = edgesAt(event.getXOnScreen(), event.getYOnScreen());
                if (event.getButton() == MouseEvent.BUTTON1 && pressedEdges != 0)
                {
                    edges = pressedEdges;
                    startPoint = event.getPoint();
                    SwingUtilities.convertPointToScreen(startPoint, component);
                    startBounds = window.getBounds();
                    event.consume();
                }
            }
            case MouseEvent.MOUSE_DRAGGED ->
            {
                if (edges == 0 || startBounds == null)
                {
                    return;
                }

                Point now = event.getPoint();
                SwingUtilities.convertPointToScreen(now, component);
                int dx = now.x - startPoint.x;
                int dy = now.y - startPoint.y;
                Rectangle bounds = new Rectangle(startBounds);
                int minWidth = Math.max(640, window.getMinimumSize().width);
                int minHeight = Math.max(480, window.getMinimumSize().height);
                if ((edges & E) != 0)
                {
                    bounds.width = Math.max(minWidth, startBounds.width + dx);
                }

                if ((edges & S) != 0)
                {
                    bounds.height = Math.max(minHeight, startBounds.height + dy);
                }

                if ((edges & W) != 0)
                {
                    int newX = Math.min(startBounds.x + dx, startBounds.x + startBounds.width - minWidth);
                    bounds.x = newX;
                    bounds.width = startBounds.x + startBounds.width - newX;
                }

                if ((edges & N) != 0)
                {
                    int newY = Math.min(startBounds.y + dy, startBounds.y + startBounds.height - minHeight);
                    bounds.y = newY;
                    bounds.height = startBounds.y + startBounds.height - newY;
                }

                window.setBounds(bounds);
                event.consume();
            }
            case MouseEvent.MOUSE_RELEASED ->
            {
                if (edges != 0)
                {
                    edges = 0;
                    event.consume();
                }
            }
            default -> { }
        }
    }

    private int edgesAt(int x, int y)
    {
        Rectangle bounds = window.getBounds();
        int result = 0;
        if (x >= bounds.x && x < bounds.x + bounds.width && y >= bounds.y && y < bounds.y + bounds.height)
        {
            if (x - bounds.x < BORDER)
            {
                result |= W;
            }

            if (bounds.x + bounds.width - x <= BORDER)
            {
                result |= E;
            }

            if (y - bounds.y < BORDER)
            {
                result |= N;
            }

            if (bounds.y + bounds.height - y <= BORDER)
            {
                result |= S;
            }
        }

        return result;
    }

    private static boolean isResizeCursor(Cursor cursor)
    {
        if (cursor == null || cursor.getType() == Cursor.DEFAULT_CURSOR)
        {
            return false;
        }

        int type = cursor.getType();
        return type == Cursor.N_RESIZE_CURSOR || type == Cursor.S_RESIZE_CURSOR
            || type == Cursor.E_RESIZE_CURSOR || type == Cursor.W_RESIZE_CURSOR
            || type == Cursor.NE_RESIZE_CURSOR || type == Cursor.NW_RESIZE_CURSOR
            || type == Cursor.SE_RESIZE_CURSOR || type == Cursor.SW_RESIZE_CURSOR;
    }

    private static int cursorFor(int edges)
    {
        if ((edges & N) != 0 && (edges & W) != 0)
        {
            return Cursor.NW_RESIZE_CURSOR;
        }

        if ((edges & N) != 0 && (edges & E) != 0)
        {
            return Cursor.NE_RESIZE_CURSOR;
        }

        if ((edges & S) != 0 && (edges & W) != 0)
        {
            return Cursor.SW_RESIZE_CURSOR;
        }

        if ((edges & S) != 0 && (edges & E) != 0)
        {
            return Cursor.SE_RESIZE_CURSOR;
        }

        if ((edges & N) != 0)
        {
            return Cursor.N_RESIZE_CURSOR;
        }

        if ((edges & S) != 0)
        {
            return Cursor.S_RESIZE_CURSOR;
        }

        if ((edges & W) != 0)
        {
            return Cursor.W_RESIZE_CURSOR;
        }

        return Cursor.E_RESIZE_CURSOR;
    }
}

