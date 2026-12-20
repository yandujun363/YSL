// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import com.formdev.flatlaf.FlatDarkLaf;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Colors, fonts and FlatLaf defaults. The layout is inspired by HMCL's clean sidebar style. */
public final class Theme
{
    // Dark palette aligned with HMCL's default blue theme (title bar / launch #5C6BC0).
    public static final Color BG = new Color(0x15, 0x18, 0x21);
    public static final Color SIDEBAR = new Color(0x1C, 0x20, 0x2A);
    public static final Color CARD = new Color(0x20, 0x23, 0x30);
    public static final Color INPUT = new Color(0x15, 0x18, 0x21);
    public static final Color BORDER = new Color(0x30, 0x35, 0x46);
    public static final Color BORDER_STRONG = new Color(0x3D, 0x43, 0x59);
    public static final Color TEXT = new Color(0xEE, 0xF1, 0xF9);
    public static final Color MUTED = new Color(0xA7, 0xAE, 0xC0);
    public static final Color FAINT = new Color(0x7C, 0x84, 0x98);
    public static final Color ACCENT = new Color(0x5C, 0x6B, 0xC0);
    public static final Color ACCENT_DARK = new Color(0x4C, 0x5A, 0xB0);
    public static final Color ACCENT_LIGHT = new Color(0x9D, 0xAA, 0xFF);
    public static final Color ACCENT_SOFT = new Color(0x2B, 0x32, 0x5C);
    public static final Color ACCENT_SOFT_2 = new Color(0x36, 0x40, 0x77);
    public static final Color SUCCESS = new Color(0x4F, 0xD1, 0xA5);
    public static final Color SUCCESS_SOFT = new Color(0x1D, 0x3A, 0x32);
    public static final Color WARNING = new Color(0xF0, 0xB4, 0x4C);
    public static final Color WARNING_SOFT = new Color(0x3D, 0x32, 0x20);
    public static final Color DANGER = new Color(0xFF, 0x85, 0x85);
    public static final Color DANGER_SOFT = new Color(0x3F, 0x26, 0x2A);
    public static final Color PURPLE = new Color(0xA7, 0x8B, 0xFA);
    public static final Color TEAL = new Color(0x4D, 0xD0, 0xE1);
    public static final Color TITLE_BAR = new Color(0x5C, 0x6B, 0xC0);
    public static final Color SIDEBAR_OVERLAY = new Color(0x1B, 0x1E, 0x27, 0x9E);

    private static final String[] FONT_CANDIDATES = {
        "Microsoft YaHei UI", "Microsoft YaHei", "PingFang SC", "Noto Sans CJK SC",
        "Source Han Sans SC", "WenQuanYi Micro Hei", "Segoe UI", "SansSerif"
    };
    private static final String[] MONO_CANDIDATES = {
        "JetBrains Mono", "Cascadia Mono", "Consolas", "DejaVu Sans Mono", "Monospaced"
    };

    private static String family;
    private static String monoFamily;

    private Theme()
    {
    }

    public static void install()
    {
        FlatDarkLaf.setup();
        UIManager.put("defaultFont", font(Font.PLAIN, 13f));
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("ProgressBar.arc", 10);
        UIManager.put("CheckBox.arc", 5);
        UIManager.put("RadioButton.arc", 10);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.trackArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.showButtons", false);
        UIManager.put("ScrollPane.border", null);
        UIManager.put("Component.borderColor", BORDER);
        UIManager.put("Component.disabledBorderColor", new Color(0x28, 0x2C, 0x3A));
        UIManager.put("Component.focusedBorderColor", ACCENT_LIGHT);
        UIManager.put("Component.focusColor", ACCENT);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 1);
        UIManager.put("TextField.background", INPUT);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.inactiveBackground", INPUT);
        UIManager.put("PasswordField.background", INPUT);
        UIManager.put("PasswordField.foreground", TEXT);
        UIManager.put("FormattedTextField.background", INPUT);
        UIManager.put("TextArea.background", INPUT);
        UIManager.put("TextPane.background", INPUT);
        UIManager.put("EditorPane.background", INPUT);
        UIManager.put("ComboBox.background", INPUT);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", ACCENT_SOFT_2);
        UIManager.put("ComboBox.selectionForeground", TEXT);
        UIManager.put("PopupMenu.background", CARD);
        UIManager.put("MenuItem.background", CARD);
        UIManager.put("MenuItem.foreground", TEXT);
        UIManager.put("MenuItem.selectionBackground", ACCENT_SOFT_2);
        UIManager.put("MenuItem.selectionForeground", TEXT);
        UIManager.put("Separator.foreground", BORDER);
        UIManager.put("Table.background", CARD);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", ACCENT_SOFT_2);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 0));
        UIManager.put("Table.rowHeight", 34);
        UIManager.put("TableHeader.background", CARD);
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("TableHeader.separatorColor", BORDER);
        UIManager.put("TableHeader.height", 34);
        UIManager.put("List.background", CARD);
        UIManager.put("List.foreground", TEXT);
        UIManager.put("List.selectionBackground", ACCENT_SOFT_2);
        UIManager.put("List.selectionForeground", TEXT);
        UIManager.put("ToolTip.background", new Color(0x2A, 0x2F, 0x41));
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("OptionPane.background", CARD);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.buttonFont", font(Font.PLAIN, 13f));
        UIManager.put("Button.background", new Color(0x2B, 0x30, 0x41));
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("Button.hoverBackground", new Color(0x35, 0x3B, 0x50));
        UIManager.put("Button.pressedBackground", new Color(0x24, 0x29, 0x38));
        UIManager.put("FileChooser.readOnly", Boolean.TRUE);
        UIManager.put("CheckBox.foreground", TEXT);
        UIManager.put("RadioButton.foreground", TEXT);
        UIManager.put("Label.foreground", TEXT);
    }

    public static Font font(float size)
    {
        return font(Font.PLAIN, size);
    }

    public static Font font(int style, float size)
    {
        return new Font(family(), style, 12).deriveFont(size);
    }

    public static Font bold(float size)
    {
        return font(Font.BOLD, size);
    }

    public static String family()
    {
        if (family == null)
        {
            family = pick(FONT_CANDIDATES, "SansSerif");
        }

        return family;
    }

    public static String monoFamily()
    {
        if (monoFamily == null)
        {
            monoFamily = pick(MONO_CANDIDATES, "Monospaced");
        }

        return monoFamily;
    }

    private static String pick(String[] candidates, String fallback)
    {
        try
        {
            Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            for (String candidate : candidates)
            {
                if (available.contains(candidate))
                {
                    return candidate;
                }
            }
        }
        catch (RuntimeException | Error ignored)
        {
            // Headless environments may not expose font lists; keep the logical fallback.
        }

        return fallback;
    }
}

