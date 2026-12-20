// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.model.Account;
import ysl.service.AccountService;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.util.function.Consumer;

/** Modal dialog for adding an account by pasting a miHoYo / HoYoLAB cookie. */
public final class CookieImportDialog extends JDialog
{
    private final JTextArea cookieArea = new JTextArea(6, 48);
    private final JTextField labelField = Components.textField("备注名称（可选）");
    private final JRadioButton cnButton = new JRadioButton("国服官服（米游社）", true);
    private final JRadioButton globalButton = new JRadioButton("国际服（HoYoLAB）");
    private final JLabel hintLabel = new JLabel(" ");
    private final JLabel errorLabel = new JLabel(" ");
    private final Consumer<Account> onAccount;

    private CookieImportDialog(Component owner, Consumer<Account> onAccount)
    {
        super(owner == null ? null : SwingUtilities.getWindowAncestor(owner), "导入 Cookie / SToken",
            ModalityType.APPLICATION_MODAL);
        this.onAccount = onAccount;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        setIconImages(java.util.List.of(Icons.appIcon(32), Icons.appIcon(64)));

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(Theme.CARD);
        root.setBorder(new EmptyBorder(22, 24, 18, 24));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("导入 Cookie / SToken");
        title.setFont(Theme.bold(18f));
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = new JLabel("从米游社 App 或 HoYoLAB 的登录信息中复制完整 Cookie；凭据只保存在本机。");
        subtitle.setFont(Theme.font(12f));
        subtitle.setForeground(Theme.MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(title);
        top.add(Box.createVerticalStrut(5));
        top.add(subtitle);
        root.add(top, BorderLayout.NORTH);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JPanel regionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        regionRow.setOpaque(false);
        regionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        ButtonGroup group = new ButtonGroup();
        group.add(cnButton);
        group.add(globalButton);
        for (JRadioButton button : new JRadioButton[] { cnButton, globalButton })
        {
            button.setOpaque(false);
            button.setFont(Theme.font(13f));
            button.setForeground(Theme.TEXT);
            button.setFocusPainted(false);
            regionRow.add(button);
            regionRow.add(Box.createHorizontalStrut(16));
        }

        cnButton.addActionListener(e -> updateHint());
        globalButton.addActionListener(e -> updateHint());
        form.add(regionRow);
        form.add(Box.createVerticalStrut(5));
        hintLabel.setFont(Theme.font(11.5f));
        hintLabel.setForeground(Theme.FAINT);
        hintLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(hintLabel);
        form.add(Box.createVerticalStrut(12));

        JLabel cookieLabel = new JLabel("Cookie");
        cookieLabel.setFont(Theme.bold(12.5f));
        cookieLabel.setForeground(Theme.TEXT);
        cookieLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(cookieLabel);
        form.add(Box.createVerticalStrut(5));
        cookieArea.setFont(new Font(Theme.monoFamily(), Font.PLAIN, 12));
        cookieArea.setForeground(Theme.TEXT);
        cookieArea.setBackground(new Color(0x15, 0x18, 0x21));
        cookieArea.setLineWrap(true);
        cookieArea.setWrapStyleWord(false);
        cookieArea.setBorder(new EmptyBorder(8, 9, 8, 9));
        JScrollPane scroll = new JScrollPane(cookieArea);
        scroll.setBorder(javax.swing.BorderFactory.createLineBorder(Theme.BORDER));
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setPreferredSize(new Dimension(540, 130));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        form.add(scroll);
        form.add(Box.createVerticalStrut(10));

        labelField.setAlignmentX(Component.LEFT_ALIGNMENT);
        labelField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        labelField.setPreferredSize(new Dimension(540, 34));
        form.add(labelField);
        form.add(Box.createVerticalStrut(8));
        errorLabel.setFont(Theme.font(12f));
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(errorLabel);
        root.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        PillButton cancel = new PillButton("取消", PillButton.Kind.GHOST);
        cancel.addActionListener(e -> dispose());
        PillButton add = new PillButton("解析并添加", "plus", PillButton.Kind.PRIMARY);
        add.addActionListener(e -> submit());
        buttons.add(cancel);
        buttons.add(add);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(add);
        updateHint();
        pack();
        setLocationRelativeTo(owner);
    }

    private void updateHint()
    {
        if (cnButton.isSelected())
        {
            hintLabel.setText("国服需要 stuid（或 ltuid_v2）、mid（或 ltmid_v2）和 stoken；LToken 会自动换取");
        }
        else
        {
            hintLabel.setText("国际服需要 mid（或 ltmid_v2）和 stoken；目前不支持国际服扫码、便笺与签到");
        }
    }

    private void submit()
    {
        try
        {
            Account account = AccountService.fromCookie(cookieArea.getText(), cnButton.isSelected());
            account.label = labelField.getText() == null ? "" : labelField.getText().trim();
            dispose();
            if (onAccount != null)
            {
                onAccount.accept(account);
            }
        }
        catch (IOException | RuntimeException ex)
        {
            errorLabel.setText(ex.getMessage() == null ? "Cookie 无法解析" : ex.getMessage());
        }
    }

    public static void show(Component owner, Consumer<Account> onAccount)
    {
        new CookieImportDialog(owner, onAccount).setVisible(true);
    }


}

