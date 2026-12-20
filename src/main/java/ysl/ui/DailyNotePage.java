// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.api.GameRecordApi;
import ysl.model.Account;
import ysl.model.DailyNote;
import ysl.model.SignInfo;
import ysl.service.AccountService;
import ysl.service.AppContext;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.concurrent.ExecutionException;

/** Real-time notes + community check-in page for the CN server. */
public final class DailyNotePage extends Page
{
    private static final String[] NOTE_TITLES = {
        "原粹树脂", "每日委托", "洞天宝钱", "周本折扣", "参量质变仪", "探索派遣"
    };

    private final JLabel noteSubtitle = new JLabel(" ");
    private final PillButton signButton = new PillButton("签到", "check", PillButton.Kind.SECONDARY);
    private final PillButton refreshNoteButton = new PillButton("刷新", "refresh", PillButton.Kind.GHOST);
    private final CardLayout noteBodyLayout = new CardLayout();
    private final JPanel noteBody = new JPanel(noteBodyLayout);
    private final JLabel noteEmptyLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JPanel tilesPanel = new JPanel(new GridLayout(1, NOTE_TITLES.length, 8, 0));
    private final JLabel[] noteValues = new JLabel[NOTE_TITLES.length];
    private final JLabel[] noteSubs = new JLabel[NOTE_TITLES.length];

    private boolean noteLoading = false;
    private boolean noteDataLoaded = false;
    private String lastNoteAccountId = "";
    private String lastNoteUid = "";
    private long lastNoteFetchAt = 0L;
    private SignInfo currentSignInfo;
    private SwingWorker<NoteResult, Void> noteWorker;

    public DailyNotePage(AppContext ctx, AppFrame frame)
    {
        super(ctx, frame);
        JPanel content = Components.scrollColumn();
        content.setLayout(new GridBagLayout());
        content.setBorder(new EmptyBorder(18, 28, 22, 28));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.gridy = 0;
        c.insets = new java.awt.Insets(0, 0, 16, 0);
        content.add(buildNoteCard(), c);
        c.gridy = 1;
        c.insets = new java.awt.Insets(0, 0, 0, 0);
        content.add(buildInfoCard(), c);
        c.gridy = 2;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        content.add(Box.createVerticalGlue(), c);
        add(Components.scrollPane(content, false), BorderLayout.CENTER);
    }

    private JComponent buildNoteCard()
    {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10));
        card.setRadius(16);
        card.setBorder(new EmptyBorder(17, 20, 15, 20));
        card.setBorderColor(Theme.BORDER);
        card.setFill(Theme.CARD);

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = Components.sectionTitle("米游社实时便笺");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        noteSubtitle.setFont(Theme.font(11.5f));
        noteSubtitle.setForeground(Theme.MUTED);
        noteSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(title);
        titles.add(Box.createVerticalStrut(3));
        titles.add(noteSubtitle);
        header.add(titles, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        signButton.setButtonHeight(32);
        signButton.setHorizontalPadding(12);
        signButton.setFontSize(12f);
        signButton.addActionListener(e -> onSign());
        refreshNoteButton.setButtonHeight(32);
        refreshNoteButton.setHorizontalPadding(11);
        refreshNoteButton.setFontSize(12f);
        refreshNoteButton.setBold(false);
        refreshNoteButton.addActionListener(e -> ensureNote(ctx.selectedAccount(), true));
        actions.add(signButton);
        actions.add(refreshNoteButton);
        header.add(actions, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        noteBody.setOpaque(false);
        tilesPanel.setOpaque(false);
        tilesPanel.setPreferredSize(new Dimension(100, 82));
        for (int i = 0; i < NOTE_TITLES.length; i++)
        {
            tilesPanel.add(buildNoteTile(i));
        }

        JPanel emptyPanel = new JPanel(new BorderLayout());
        emptyPanel.setOpaque(false);
        emptyPanel.setPreferredSize(new Dimension(100, 82));
        noteEmptyLabel.setFont(Theme.font(12.5f));
        noteEmptyLabel.setForeground(Theme.MUTED);
        emptyPanel.add(noteEmptyLabel, BorderLayout.CENTER);

        noteBody.add(tilesPanel, "tiles");
        noteBody.add(emptyPanel, "empty");
        card.add(noteBody, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildNoteTile(int index)
    {
        JPanel tile = new JPanel();
        tile.setOpaque(false);
        tile.setLayout(new BoxLayout(tile, BoxLayout.Y_AXIS));
        tile.setBorder(new EmptyBorder(9, 2, 3, 8));
        JLabel title = Components.label(NOTE_TITLES[index], 11.5f, Font.PLAIN, Theme.MUTED);
        JLabel value = Components.label("—", 18f, Font.BOLD, Theme.TEXT);
        JLabel sub = Components.label(" ", 10.5f, Font.PLAIN, Theme.FAINT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        noteValues[index] = value;
        noteSubs[index] = sub;
        tile.add(title);
        tile.add(Box.createVerticalStrut(5));
        tile.add(value);
        tile.add(Box.createVerticalStrut(4));
        tile.add(sub);
        return tile;
    }

    private JComponent buildInfoCard()
    {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 8));
        card.setRadius(16);
        card.setFill(Theme.CARD);
        card.setBorderColor(Theme.BORDER);
        card.setBorder(new EmptyBorder(16, 20, 15, 20));
        JLabel title = Components.sectionTitle("关于实时便笺");
        card.add(title, BorderLayout.NORTH);
        String text = "数据来源：米游社国服实时便笺与签到接口（请求格式参考 Snap.Hutao.Remastered 的 GameRecordClient / SignInClient，MIT）。\n"
            + "使用当前账户的 CookieToken 与 LToken；缺失时 YSL 会用 SToken 自动换取并保存回 .ysl 目录。\n"
            + "签到或便笺触发米游社风控 / 验证码时，YSL 不会自动绕过；请打开米游社 App 手动查看或签到。\n"
            + "国际服暂不支持实时便笺与米游社签到；可切换到国服账户使用。";
        JTextArea area = Components.wrappedText(text, 620, 12f, Theme.MUTED);
        card.add(area, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh()
    {
        ensureNote(ctx.selectedAccount(), false);
    }

    private boolean noteEligible(Account account)
    {
        return account != null && account.isCn() && !account.effectiveGameUid().isBlank();
    }

    private void ensureNote(Account account, boolean force)
    {
        if (!noteEligible(account))
        {
            currentSignInfo = null;
            noteDataLoaded = false;
            lastNoteAccountId = "";
            lastNoteUid = "";
            signButton.setEnabled(false);
            refreshNoteButton.setEnabled(account != null && account.isCn());
            if (account == null)
            {
                noteSubtitle.setText("登录国服账户后显示树脂、委托与探索派遣");
                showNoteEmpty("还没有账户。添加米游社账户并刷新角色后，这里会显示实时便笺。");
            }
            else if (!account.isCn())
            {
                noteSubtitle.setText("国际服账户");
                showNoteEmpty("实时便笺与米游社签到目前仅支持国服官服账户。");
            }
            else
            {
                noteSubtitle.setText("尚未获取游戏角色");
                showNoteEmpty("这个账户还没有绑定游戏角色。请到“账户”页点击“刷新登录状态”。");
            }
            return;
        }

        refreshNoteButton.setEnabled(!noteLoading);
        String uid = account.effectiveGameUid();
        boolean same = account.id.equals(lastNoteAccountId) && uid.equals(lastNoteUid);
        if (!force && same && noteDataLoaded && !noteLoading
            && System.currentTimeMillis() - lastNoteFetchAt < 120_000L)
        {
            return;
        }

        if (noteLoading)
        {
            return;
        }

        noteLoading = true;
        noteDataLoaded = false;
        refreshNoteButton.setEnabled(false);
        signButton.setEnabled(false);
        noteSubtitle.setText("UID " + uid + " · 正在刷新实时便笺…");
        if (frame != null)
        {
            frame.setStatus("正在刷新实时便笺…");
        }

        SwingWorker<NoteResult, Void> worker = new SwingWorker<>()
        {
            @Override
            protected NoteResult doInBackground() throws Exception
            {
                String oldLtoken = account.ltoken == null ? "" : account.ltoken;
                String oldCookie = account.cookieToken == null ? "" : account.cookieToken;
                String oldFp = account.deviceFp == null ? "" : account.deviceFp;
                long oldFpAt = account.fingerprintUpdatedAt;
                AccountService.ensureCnDerivedTokens(account);
                boolean tokensChanged = !oldLtoken.equals(account.ltoken)
                    || !oldCookie.equals(account.cookieToken)
                    || !oldFp.equals(account.deviceFp)
                    || oldFpAt != account.fingerprintUpdatedAt;
                DailyNote note = GameRecordApi.fetchCnDailyNote(account);
                SignInfo signInfo = null;
                String signError = null;
                try
                {
                    signInfo = GameRecordApi.fetchCnSignInfo(account);
                }
                catch (Exception ex)
                {
                    signError = Dialogs.friendly(ex);
                }

                return new NoteResult(note, signInfo, signError, tokensChanged);
            }

            @Override
            protected void done()
            {
                noteLoading = false;
                refreshNoteButton.setEnabled(true);
                if (noteWorker != this)
                {
                    return;
                }

                lastNoteAccountId = account.id;
                lastNoteUid = uid;
                lastNoteFetchAt = System.currentTimeMillis();
                try
                {
                    NoteResult result = get();
                    if (result.tokensChanged)
                    {
                        ctx.saveAccounts();
                    }

                    noteDataLoaded = true;
                    currentSignInfo = result.signInfo;
                    applyNote(account, result);
                }
                catch (InterruptedException ex)
                {
                    Thread.currentThread().interrupt();
                }
                catch (ExecutionException ex)
                {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    currentSignInfo = null;
                    noteDataLoaded = false;
                    noteSubtitle.setText("UID " + uid);
                    showNoteEmpty("获取实时便笺失败：" + Dialogs.friendly(cause));
                    if (frame != null)
                    {
                        frame.setStatus("实时便笺刷新失败：" + Dialogs.friendly(cause));
                    }
                }
            }
        };
        noteWorker = worker;
        worker.execute();
    }

    private void applyNote(Account account, NoteResult result)
    {
        DailyNote note = result.note;
        setTile(0, note.currentResin + "/" + note.maxResin,
            note.currentResin >= note.maxResin ? "已回满"
                : note.resinRecoverySeconds > 0 ? Components.formatDuration(note.resinRecoverySeconds) + "后回满" : "恢复中");
        setTile(1, note.finishedTasks + "/" + note.totalTasks,
            note.extraTaskRewardReceived ? "额外奖励已领取"
                : note.finishedTasks >= note.totalTasks ? "额外奖励待领取" : "尚未完成");
        if (note.maxHomeCoin <= 0)
        {
            setTile(2, "未开启", "完成洞天任务解锁");
        }
        else
        {
            setTile(2, note.currentHomeCoin + "/" + note.maxHomeCoin,
                note.currentHomeCoin >= note.maxHomeCoin ? "已满"
                    : note.homeCoinRecoverySeconds > 0 ? Components.formatDuration(note.homeCoinRecoverySeconds) + "后回满" : "恢复中");
        }

        if (note.resinDiscountNumLimit <= 0)
        {
            setTile(3, "—", "未开启");
        }
        else
        {
            setTile(3, note.usedResinDiscountNum() + "/" + note.resinDiscountNumLimit,
                "剩余 " + note.remainResinDiscountNum + " 次");
        }

        if (!note.transformerObtained)
        {
            setTile(4, "未获得", "完成世界任务解锁");
        }
        else if (note.transformerReached)
        {
            setTile(4, "已就绪", "可以使用");
        }
        else
        {
            setTile(4, "恢复中", note.transformerRemainingSeconds > 0
                ? "还需 " + Components.formatDuration(note.transformerRemainingSeconds) : "等待恢复");
        }

        if (note.currentExpeditionNum <= 0)
        {
            setTile(5, "0/0", "未派遣");
        }
        else
        {
            setTile(5, note.finishedExpeditions + "/" + note.currentExpeditionNum, "已完成 / 当前派遣");
        }

        String uid = account.effectiveGameUid();
        String signSummary;
        if (result.signInfo != null)
        {
            SignInfo info = result.signInfo;
            signSummary = (info.signed ? "今日已签到" : "今日未签到") + " · 本月累计 " + info.totalSignDay + " 天";
            signButton.setEnabled(!info.signed);
            signButton.setText(info.signed ? "已签到" : "签到");
        }
        else
        {
            signSummary = result.signError == null ? "" : "签到状态获取失败";
            signButton.setEnabled(false);
            signButton.setText("签到");
        }

        noteSubtitle.setText("UID " + uid + (signSummary.isBlank() ? "" : " · " + signSummary));
        noteBodyLayout.show(noteBody, "tiles");
        if (frame != null)
        {
            frame.setStatus("实时便笺已刷新");
        }
    }

    private void setTile(int index, String value, String sub)
    {
        noteValues[index].setText(value == null || value.isBlank() ? "—" : value);
        noteSubs[index].setText(sub == null || sub.isBlank() ? " " : sub);
    }

    private void showNoteEmpty(String message)
    {
        noteEmptyLabel.setText("<html><center>" + escape(message) + "</center></html>");
        noteBodyLayout.show(noteBody, "empty");
    }

    private static String escape(String message)
    {
        return message == null ? "" : message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void onSign()
    {
        Account account = ctx.selectedAccount();
        if (!noteEligible(account) || currentSignInfo == null || currentSignInfo.signed)
        {
            return;
        }

        signButton.setEnabled(false);
        signButton.setText("签到中…");
        if (frame != null)
        {
            frame.setStatus("正在米游社签到…");
        }

        Background.run(this, () -> {
            AccountService.ensureCnDerivedTokens(account);
            GameRecordApi.signCn(account);
            ctx.saveAccounts();
            return Boolean.TRUE;
        }, ok -> {
            if (frame != null)
            {
                frame.setStatus("米游社签到成功");
            }

            ensureNote(account, true);
        }, error -> {
            signButton.setEnabled(true);
            signButton.setText("签到");
            if (frame != null)
            {
                frame.setStatus("签到失败");
                Dialogs.error(frame, "签到失败", error);
            }

            ensureNote(account, true);
        });
    }

    /** Offscreen preview/test helper: applies a note without starting any network request. */
    void previewApply(Account account, DailyNote note, SignInfo signInfo)
    {
        currentSignInfo = signInfo;
        noteDataLoaded = true;
        lastNoteAccountId = account.id;
        lastNoteUid = account.effectiveGameUid();
        lastNoteFetchAt = System.currentTimeMillis();
        applyNote(account, new NoteResult(note, signInfo, null, false));
    }

    private static final class NoteResult
    {
        final DailyNote note;
        final SignInfo signInfo;
        final String signError;
        final boolean tokensChanged;

        NoteResult(DailyNote note, SignInfo signInfo, String signError, boolean tokensChanged)
        {
            this.note = note;
            this.signInfo = signInfo;
            this.signError = signError;
            this.tokensChanged = tokensChanged;
        }
    }
}

