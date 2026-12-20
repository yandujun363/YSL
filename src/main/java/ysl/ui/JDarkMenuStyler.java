// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.border.EmptyBorder;
import java.awt.Color;

/** Applies the launcher's dark surface colors to popup menus. */
public final class JDarkMenuStyler
{
    private JDarkMenuStyler()
    {
    }

    public static void style(JPopupMenu menu)
    {
        menu.setBackground(new Color(0x23, 0x27, 0x35));
        menu.setForeground(Theme.TEXT);
        menu.setBorder(javax.swing.BorderFactory.createCompoundBorder(
            javax.swing.BorderFactory.createLineBorder(Theme.BORDER),
            new EmptyBorder(5, 4, 5, 4)));
        for (java.awt.Component component : menu.getComponents())
        {
            if (component instanceof JMenuItem item)
            {
                item.setFont(Theme.font(13f));
                item.setForeground(Theme.TEXT);
                item.setBackground(new Color(0x23, 0x27, 0x35));
            }
        }
    }
}

