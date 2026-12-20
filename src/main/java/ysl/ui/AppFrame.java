// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.core.Version;
import ysl.model.Account;
import ysl.service.AppContext;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Main window styled after HMCL 3.17 (blue.css / RootPage / MainPage / Decorator):
 * custom 40px indigo title bar, translucent dark left sidebar, full-bleed wallpaper on the
 * home page with a bottom-right launch pane, and a dark content surface for feature pages.
 */
public final class AppFrame extends JFrame
{
    public enum PageId
    {
        HOME, NOTES, GACHA, ACCOUNTS, SETTINGS, ABOUT
    }

    private final AppContext ctx;
    private final CardLayout mainLayout = new CardLayout();
    private final JPanel mainArea = new JPanel(mainLayout);
    private final CardLayout cardsLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardsLayout);
    private final Map<PageId, Page> pages = new EnumMap<>(PageId.class);
    private final SidebarPanel sidebar;
    private final TitleBar titleBar;
    private final JPanel homeHolder = new JPanel(new BorderLayout());
    private final JPanel contentSurface = new JPanel(new BorderLayout());
    private final RoundedPanel toast = new RoundedPanel(new BorderLayout());
    private final JLabel toastLabel = new JLabel(" ");
    private final Timer toastTimer;
    private final WindowResizer resizer;
    private PageId currentPageId = PageId.HOME;

    public AppFrame(AppContext ctx)
    {
        super(Version.APP_NAME + " - " + Version.APP_LONG_NAME);
        this.ctx = ctx;
        setUndecorated(true);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1180, 760);
        setMinimumSize(new Dimension(1040, 680));
        setLocationRelativeTo(null);
        setIconImages(List.of(Icons.appIcon(16), Icons.appIcon(32), Icons.appIcon(64), Icons.appIcon(128)));
        setBackground(Theme.BG);

        titleBar = new TitleBar(this::showHome, () -> showPage(PageId.ACCOUNTS), () -> showPage(PageId.ABOUT));
        sidebar = new SidebarPanel(ctx, this::showPage);

        pages.put(PageId.HOME, new HomePage(ctx, this));
        pages.put(PageId.NOTES, new DailyNotePage(ctx, this));
        pages.put(PageId.GACHA, new GachaPage(ctx, this));
        pages.put(PageId.ACCOUNTS, new AccountsPage(ctx, this));
        pages.put(PageId.SETTINGS, new SettingsPage(ctx, this));
        pages.put(PageId.ABOUT, new AboutPage(ctx, this));

        cardsLayout.setVgap(0);
        cards.setOpaque(false);
        for (Map.Entry<PageId, Page> entry : pages.entrySet())
        {
            if (entry.getKey() != PageId.HOME)
            {
                cards.add(entry.getValue(), entry.getKey().name());
            }
        }

        contentSurface.setOpaque(true);
        contentSurface.setBackground(new Color(0x15, 0x18, 0x21, 244));
        contentSurface.add(cards, BorderLayout.CENTER);
        homeHolder.setOpaque(false);
        homeHolder.add(pages.get(PageId.HOME), BorderLayout.CENTER);
        mainArea.setOpaque(false);
        mainArea.add(homeHolder, "home");
        mainArea.add(contentSurface, "content");

        BackgroundPanel body = new BackgroundPanel(new BorderLayout());
        body.add(sidebar, BorderLayout.WEST);
        body.add(mainArea, BorderLayout.CENTER);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(titleBar, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);

        buildToast();
        toastTimer = new Timer(4500, (ActionEvent e) -> toast.setVisible(false));
        toastTimer.setRepeats(false);

        ctx.addListener(this::refreshChrome);
        addComponentListener(new ComponentAdapter()
        {
            @Override
            public void componentResized(ComponentEvent e)
            {
                positionToast();
            }
        });
        addWindowListener(new WindowAdapter()
        {
            @Override
            public void windowClosing(WindowEvent e)
            {
                if (resizer != null)
                {
                    resizer.dispose();
                }

                ctx.saveConfig();
                dispose();
                System.exit(0);
            }

            @Override
            public void windowClosed(WindowEvent e)
            {
                if (resizer != null)
                {
                    resizer.dispose();
                }
            }
        });
        getRootPane().registerKeyboardAction(e -> closeWindow(),
            javax.swing.KeyStroke.getKeyStroke(KeyEvent.VK_F4, InputEvent.ALT_DOWN_MASK),
            javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);

        resizer = new WindowResizer(this);
        showPage(PageId.HOME);
        refreshChrome();
    }

    private void buildToast()
    {
        toast.setFill(new Color(0x0D, 0x11, 0x1B, 225));
        toast.setRadius(14);
        toast.setBorderColor(new Color(255, 255, 255, 34));
        toast.setBorder(new EmptyBorder(8, 15, 8, 15));
        toastLabel.setFont(Theme.font(12.5f));
        toastLabel.setForeground(new Color(0xF2, 0xF4, 0xFA));
        toast.add(toastLabel, BorderLayout.CENTER);
        toast.setVisible(false);
        getLayeredPane().add(toast, JLayeredPane.POPUP_LAYER);
    }

    public AppContext context()
    {
        return ctx;
    }

    private void showHome()
    {
        showPage(PageId.HOME);
    }

    private void closeWindow()
    {
        dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING));
    }

    public void showPage(PageId id)
    {
        Page page = pages.get(id);
        if (page == null)
        {
            return;
        }

        currentPageId = id;
        if (id == PageId.HOME)
        {
            mainLayout.show(mainArea, "home");
            titleBar.setPage(Version.APP_NAME + " - " + Version.APP_LONG_NAME, false);
        }
        else
        {
            mainLayout.show(mainArea, "content");
            cardsLayout.show(cards, id.name());
            titleBar.setPage(pageTitle(id) + " - " + Version.APP_NAME, true);
        }

        sidebar.setSelected(id);
        page.onShow();
    }

    private static String pageTitle(PageId id)
    {
        return switch (id)
        {
            case NOTES -> "实时便笺";
            case GACHA -> "抽卡分析";
            case ACCOUNTS -> "账户";
            case SETTINGS -> "设置";
            case ABOUT -> "关于";
            case HOME -> Version.APP_LONG_NAME;
        };
    }

    public PageId currentPageId()
    {
        return currentPageId;
    }

    public Page currentPage()
    {
        return pages.get(currentPageId);
    }

    /** Shows a transient toast above the content (HMCL uses snackbars for the same purpose). */
    public void setStatus(String text)
    {
        Runnable update = () -> {
            toastLabel.setText(text == null || text.isBlank() ? " " : text);
            toast.setVisible(true);
            toast.revalidate();
            positionToast();
            toastTimer.restart();
        };
        if (SwingUtilities.isEventDispatchThread())
        {
            update.run();
        }
        else
        {
            SwingUtilities.invokeLater(update);
        }
    }

    private void positionToast()
    {
        if (toast == null || getLayeredPane() == null)
        {
            return;
        }

        Dimension preferred = toast.getPreferredSize();
        int layeredWidth = getLayeredPane().getWidth();
        int maxWidth = Math.max(180, layeredWidth - SidebarPanel.WIDTH - 48);
        int width = Math.min(preferred.width, maxWidth);
        int x = SidebarPanel.WIDTH + 22;
        int y = Math.max(52, getLayeredPane().getHeight() - 24 - preferred.height);
        toast.setBounds(x, y, width, preferred.height);
    }

    private void refreshChrome()
    {
        Account account = ctx.selectedAccount();
        sidebar.refresh(account);
    }
}

