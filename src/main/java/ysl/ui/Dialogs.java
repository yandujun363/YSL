// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.api.ApiException;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.io.IOException;

/** Small common dialogs with wrapped text and Chinese button labels. */
public final class Dialogs
{
    private Dialogs()
    {
    }

    public static String friendly(Throwable throwable)
    {
        if (throwable == null)
        {
            return "未知错误";
        }

        if (throwable instanceof ApiException api)
        {
            return api.getMessage();
        }

        if (throwable instanceof IOException || throwable instanceof IllegalArgumentException)
        {
            String message = throwable.getMessage();
            return message == null || message.isBlank() ? throwable.getClass().getSimpleName() : message;
        }

        if (throwable instanceof InterruptedException)
        {
            return "操作已取消";
        }

        String message = throwable.getMessage();
        return "发生未预期的错误：" + (message == null || message.isBlank()
            ? throwable.getClass().getSimpleName() : message);
    }

    public static void info(Component owner, String title, String message)
    {
        show(owner, title, message, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component owner, String title, String message)
    {
        show(owner, title, message, JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component owner, String title, String message)
    {
        show(owner, title, message, JOptionPane.ERROR_MESSAGE);
    }

    public static void error(Component owner, String title, Throwable throwable)
    {
        error(owner, title, friendly(throwable));
    }

    public static boolean confirm(Component owner, String title, String message)
    {
        if (message == null)
        {
            message = "";
        }

        int result = JOptionPane.showOptionDialog(owner, messagePanel(message), title,
            JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null,
            new Object[] { "确定", "取消" }, "确定");
        return result == JOptionPane.YES_OPTION;
    }

    public static String input(Component owner, String title, String message, String initial)
    {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        panel.add(messagePanel(message), BorderLayout.CENTER);
        JTextField field = Components.textField("");
        field.setText(initial == null ? "" : initial);
        field.setPreferredSize(new Dimension(320, 34));
        panel.add(field, BorderLayout.SOUTH);

        int result = JOptionPane.showOptionDialog(owner, panel, title,
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE, null,
            new Object[] { "确定", "取消" }, "确定");
        return result == JOptionPane.OK_OPTION ? field.getText() : null;
    }

    private static void show(Component owner, String title, String message, int type)
    {
        JTextArea area = messagePanel(message);
        JOptionPane.showMessageDialog(owner, area, title, type);
    }

    private static JTextArea messagePanel(String message)
    {
        JTextArea area = new JTextArea(message == null ? "" : message);
        area.setEditable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.font(13f));
        area.setForeground(Theme.TEXT);
        area.setBorder(new EmptyBorder(0, 0, 0, 0));
        area.setColumns(44);
        int lines = 0;
        for (String line : (message == null ? "" : message).split("\n", -1))
        {
            lines += Math.max(1, (int) Math.ceil(line.length() / 44.0));
        }

        area.setRows(Math.max(1, Math.min(16, lines)));
        return area;
    }
}

