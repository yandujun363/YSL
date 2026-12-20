// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import ysl.api.ApiException;
import ysl.api.PassportApi;
import ysl.core.Log;
import ysl.model.Account;
import ysl.service.AccountService;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Modal QR login dialog for the Chinese miHoYo community app. */
public final class QrLoginDialog extends JDialog
{
    private static final int QR_DISPLAY = 224;
    private final Consumer<Account> onAccount;
    private final JLabel qrLabel = new JLabel("正在生成二维码…", SwingConstants.CENTER);
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);
    private final PillButton refreshButton = new PillButton("刷新二维码", "refresh", PillButton.Kind.SECONDARY);
    private final PillButton cancelButton = new PillButton("取消", PillButton.Kind.GHOST);
    private final Timer pollTimer;
    private SwingWorker<PassportApi.QrTicket, Void> createWorker;
    private SwingWorker<PassportApi.QrStatus, Void> queryWorker;
    private volatile String ticket = "";
    private volatile boolean closed = false;

    private QrLoginDialog(Component owner, Consumer<Account> onAccount)
    {
        super(owner == null ? null : javax.swing.SwingUtilities.getWindowAncestor(owner), "米游社扫码登录",
            ModalityType.APPLICATION_MODAL);
        this.onAccount = onAccount;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setResizable(false);
        setIconImages(java.util.List.of(Icons.appIcon(32), Icons.appIcon(64)));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(22, 26, 20, 26));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("米游社扫码登录");
        title.setFont(Theme.bold(19f));
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel subtitle = new JLabel("使用米游社 App 扫一扫，并在手机上确认登录");
        subtitle.setFont(Theme.font(12f));
        subtitle.setForeground(Theme.MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        top.add(title);
        top.add(Box.createVerticalStrut(5));
        top.add(subtitle);
        root.add(top, BorderLayout.NORTH);

        RoundedPanel qrCard = new RoundedPanel(new BorderLayout(0, 12));
        qrCard.setRadius(18);
        qrCard.setFill(Color.WHITE);
        qrCard.setBorderColor(Theme.BORDER);
        qrCard.setBorder(new EmptyBorder(18, 18, 14, 18));
        qrLabel.setFont(Theme.font(12.5f));
        qrLabel.setForeground(Theme.MUTED);
        qrLabel.setPreferredSize(new Dimension(QR_DISPLAY + 8, QR_DISPLAY + 8));
        qrLabel.setHorizontalAlignment(SwingConstants.CENTER);
        qrCard.add(qrLabel, BorderLayout.CENTER);
        statusLabel.setFont(Theme.font(12.5f));
        statusLabel.setForeground(Theme.MUTED);
        qrCard.add(statusLabel, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(16, 0, 12, 0));
        center.add(qrCard, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        buttons.setOpaque(false);
        refreshButton.setButtonHeight(34);
        refreshButton.addActionListener(e -> startNewQr());
        cancelButton.setButtonHeight(34);
        cancelButton.addActionListener(e -> closeDialog());
        buttons.add(refreshButton);
        buttons.add(cancelButton);
        root.add(buttons, BorderLayout.SOUTH);

        pollTimer = new Timer(1800, e -> poll());
        pollTimer.setRepeats(true);
        setContentPane(root);
        pack();
        setLocationRelativeTo(owner);
        addWindowListener(new WindowAdapter()
        {
            @Override
            public void windowClosing(WindowEvent e)
            {
                closeDialog();
            }

            @Override
            public void windowClosed(WindowEvent e)
            {
                stopWork();
            }
        });
    }

    /** Shows the dialog and invokes {@code onAccount} on the EDT after a confirmed scan. */
    public static void show(Component owner, Consumer<Account> onAccount)
    {
        QrLoginDialog dialog = new QrLoginDialog(owner, onAccount);
        dialog.startNewQr();
        dialog.setVisible(true);
    }

    private void closeDialog()
    {
        closed = true;
        stopWork();
        dispose();
    }

    private void stopWork()
    {
        pollTimer.stop();
        ticket = "";
        if (createWorker != null)
        {
            createWorker.cancel(true);
            createWorker = null;
        }

        if (queryWorker != null)
        {
            queryWorker.cancel(true);
            queryWorker = null;
        }
    }

    private void startNewQr()
    {
        if (closed)
        {
            return;
        }

        pollTimer.stop();
        ticket = "";
        if (queryWorker != null)
        {
            queryWorker.cancel(true);
            queryWorker = null;
        }

        refreshButton.setEnabled(false);
        qrLabel.setIcon(null);
        qrLabel.setText("正在生成二维码…");
        statusLabel.setText(" ");
        statusLabel.setForeground(Theme.MUTED);

        SwingWorker<PassportApi.QrTicket, Void> worker = new SwingWorker<>()
        {
            @Override
            protected PassportApi.QrTicket doInBackground() throws Exception
            {
                return PassportApi.createQrLogin();
            }

            @Override
            protected void done()
            {
                if (closed || createWorker != this)
                {
                    return;
                }

                refreshButton.setEnabled(true);
                try
                {
                    PassportApi.QrTicket result = get();
                    ticket = result.ticket;
                    qrLabel.setText(null);
                    qrLabel.setIcon(new ImageIcon(renderQr(result.url)));
                    statusLabel.setForeground(Theme.MUTED);
                    statusLabel.setText("请使用米游社 App 扫码并确认");
                    pollTimer.start();
                }
                catch (CancellationException ignored)
                {
                    // Dialog was closed or refreshed.
                }
                catch (InterruptedException ex)
                {
                    Thread.currentThread().interrupt();
                }
                catch (ExecutionException ex)
                {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    Log.warn("创建登录二维码失败：" + cause.getClass().getSimpleName());
                    qrLabel.setText("二维码生成失败");
                    statusLabel.setForeground(Theme.DANGER);
                    statusLabel.setText(Dialogs.friendly(cause));
                }
                catch (WriterException ex)
                {
                    Log.warn("生成二维码图片失败：" + ex.getMessage());
                    qrLabel.setText("二维码生成失败");
                    statusLabel.setForeground(Theme.DANGER);
                    statusLabel.setText("二维码图片生成失败，请点击刷新重试");
                }
            }
        };
        createWorker = worker;
        worker.execute();
    }

    private void poll()
    {
        if (closed || ticket.isBlank() || queryWorker != null)
        {
            return;
        }

        final String currentTicket = ticket;
        SwingWorker<PassportApi.QrStatus, Void> worker = new SwingWorker<>()
        {
            @Override
            protected PassportApi.QrStatus doInBackground() throws Exception
            {
                return PassportApi.queryQrLogin(currentTicket);
            }

            @Override
            protected void done()
            {
                if (closed || queryWorker != this)
                {
                    return;
                }

                queryWorker = null;
                try
                {
                    PassportApi.QrStatus status = get();
                    String value = status.status == null ? "" : status.status;
                    if (status.confirmed())
                    {
                        pollTimer.stop();
                        ticket = "";
                        statusLabel.setForeground(Theme.SUCCESS);
                        statusLabel.setText("登录成功，正在保存账户…");
                        try
                        {
                            Account account = AccountService.fromQrStatus(status);
                            closed = true;
                            stopWork();
                            dispose();
                            if (onAccount != null)
                            {
                                onAccount.accept(account);
                            }
                        }
                        catch (Exception ex)
                        {
                            statusLabel.setForeground(Theme.DANGER);
                            statusLabel.setText(Dialogs.friendly(ex));
                            startNewQr();
                        }
                    }
                    else if ("Scanned".equalsIgnoreCase(value))
                    {
                        statusLabel.setForeground(Theme.ACCENT);
                        statusLabel.setText("已扫码，请在手机上确认");
                    }
                    else if ("Canceled".equalsIgnoreCase(value) || "Expired".equalsIgnoreCase(value))
                    {
                        pollTimer.stop();
                        statusLabel.setForeground(Theme.WARNING);
                        statusLabel.setText("二维码已失效，请点击“刷新二维码”");
                    }
                    else
                    {
                        statusLabel.setForeground(Theme.MUTED);
                        statusLabel.setText("等待扫码…");
                    }
                }
                catch (CancellationException ignored)
                {
                    // Dialog closed.
                }
                catch (InterruptedException ex)
                {
                    Thread.currentThread().interrupt();
                }
                catch (ExecutionException ex)
                {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    if (cause instanceof ApiException api && api.retcode == -3501)
                    {
                        pollTimer.stop();
                        statusLabel.setForeground(Theme.WARNING);
                        statusLabel.setText("二维码已过期，请点击“刷新二维码”");
                    }
                    else
                    {
                        statusLabel.setForeground(Theme.WARNING);
                        statusLabel.setText("网络异常，正在重试…");
                        Log.warn("查询扫码状态失败：" + cause.getClass().getSimpleName());
                    }
                }
            }
        };
        queryWorker = worker;
        worker.execute();
    }

    private static BufferedImage renderQr(String text) throws WriterException
    {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.MARGIN, 1);
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        BitMatrix matrix = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 480, 480, hints);
        int source = matrix.getWidth();
        BufferedImage raw = new BufferedImage(source, source, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < source; y++)
        {
            for (int x = 0; x < source; x++)
            {
                raw.setRGB(x, y, matrix.get(x, y) ? 0xFF1D2636 : 0xFFFFFFFF);
            }
        }

        BufferedImage scaled = new BufferedImage(QR_DISPLAY, QR_DISPLAY, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = scaled.createGraphics();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, QR_DISPLAY, QR_DISPLAY);
            g.drawImage(raw, 0, 0, QR_DISPLAY, QR_DISPLAY, null);
        }
        finally
        {
            g.dispose();
        }

        return scaled;
    }
}

