// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.service.AppContext;

import javax.swing.JPanel;
import java.awt.BorderLayout;

/** Base for pages shown in the AppFrame CardLayout. */
public abstract class Page extends JPanel
{
    protected final AppContext ctx;
    protected final AppFrame frame;

    protected Page(AppContext ctx, AppFrame frame)
    {
        super(new BorderLayout());
        this.ctx = ctx;
        this.frame = frame;
        setOpaque(false);
    }

    public void onShow()
    {
        refresh();
    }

    public abstract void refresh();
}

