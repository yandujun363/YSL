// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.Arrays;

/** Modal password dialog used for unlocking accounts and setting/changing a password. */
public final class PasswordDialog extends JDialog
{
    private final JPasswordField first = Components.passwordField("输入密码");
    private final JPasswordField second = Components.passwordField("再次输入密码");
    private final JLabel errorLabel = new JLabel(" ");
    private final boolean confirm;
    private final int minLength;
    private char[] result;

    private PasswordDialog(Component owner, String title, String description, boolean confirm, int minLength)
    {
        super(owner == null ? null : SwingUtilities.getWindowAncestor(owner), title, ModalityType.APPLICATION_MODAL);
        this.confirm = confirm;
        this.minLength = minLength;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setIconImages(java.util.List.of(Icons.appIcon(32), Icons.appIcon(64)));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.CARD);
        root.setBorder(new EmptyBorder(24, 26, 20, 26));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.bold(18f));
        titleLabel.setForeground(Theme.TEXT);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(titleLabel);
        top.add(Box.createVerticalStrut(8));
        if (description != null && !description.isBlank())
        {
            javax.swing.JTextArea desc = Components.wrappedText(description, 360, 12.5f, Theme.MUTED);
            desc.setAlignmentX(Component.LEFT_ALIGNMENT);
            top.add(desc);
        }

        top.add(Box.createVerticalStrut(16));
        top.add(fieldLabel("密码"));
        first.setPreferredSize(new Dimension(360, 36));
        first.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        first.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(first);
        if (confirm)
        {
            top.add(Box.createVerticalStrut(12));
            top.add(fieldLabel("确认密码"));
            second.setPreferredSize(new Dimension(360, 36));
            second.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            second.setAlignmentX(Component.LEFT_ALIGNMENT);
            top.add(second);
        }

        errorLabel.setFont(Theme.font(12f));
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setBorder(new EmptyBorder(10, 0, 0, 0));
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(errorLabel);
        root.add(top, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        PillButton cancel = new PillButton("取消", PillButton.Kind.GHOST);
        cancel.addActionListener(e -> {
            result = null;
            dispose();
        });
        PillButton ok = new PillButton(confirm ? "保存" : "解锁", PillButton.Kind.PRIMARY);
        ok.addActionListener(e -> submit());
        buttons.add(cancel);
        buttons.add(ok);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(ok);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancel");
        getRootPane().getActionMap().put("cancel", new AbstractAction()
        {
            @Override
            public void actionPerformed(ActionEvent e)
            {
                result = null;
                dispose();
            }
        });
        pack();
        setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(first::requestFocusInWindow);
    }

    private JLabel fieldLabel(String text)
    {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 12.5f));
        label.setForeground(Theme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(new EmptyBorder(0, 0, 5, 0));
        return label;
    }

    private void submit()
    {
        char[] value = first.getPassword();
        if (value.length == 0)
        {
            errorLabel.setText("请输入密码");
            Arrays.fill(value, '\0');
            return;
        }

        if (confirm)
        {
            char[] again = second.getPassword();
            if (value.length < minLength)
            {
                errorLabel.setText("密码至少需要 " + minLength + " 位");
                Arrays.fill(value, '\0');
                Arrays.fill(again, '\0');
                return;
            }

            if (!Arrays.equals(value, again))
            {
                errorLabel.setText("两次输入的密码不一致");
                Arrays.fill(value, '\0');
                Arrays.fill(again, '\0');
                return;
            }

            Arrays.fill(again, '\0');
        }

        result = value;
        dispose();
    }

    /** Returns the entered password (caller must clear it) or null when cancelled. */
    public static char[] ask(Component owner, String title, String description)
    {
        PasswordDialog dialog = new PasswordDialog(owner, title, description, false, 0);
        dialog.setVisible(true);
        return dialog.result;
    }

    /** Asks for a new password twice and validates length + equality. */
    public static char[] askNew(Component owner, String title, String description, int minLength)
    {
        PasswordDialog dialog = new PasswordDialog(owner, title, description, true, Math.max(1, minLength));
        dialog.setVisible(true);
        return dialog.result;
    }
}

