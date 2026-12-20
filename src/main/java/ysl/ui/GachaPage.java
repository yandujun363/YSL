// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.api.GachaApi;
import ysl.core.FileOps;
import ysl.core.Log;
import ysl.model.Account;
import ysl.model.GachaRecord;
import ysl.model.GachaStats;
import ysl.service.AccountService;
import ysl.service.AppContext;
import ysl.service.GachaService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ListSelectionEvent;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

/** Gacha analysis page: fetch link, UIGF import/export, filters, chart and five-star table. */
public final class GachaPage extends Page
{
    private static final String[] POOL_LABELS = { "全部", "角色", "武器", "常驻", "新手", "集录" };
    private static final String[] POOL_TYPES = { "ALL", "301", "302", "200", "100", "500" };
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");

    private final JComboBox<String> uidCombo = new JComboBox<>();
    private final List<String> uids = new ArrayList<>();
    private final SegmentedControl poolControl = new SegmentedControl(POOL_LABELS);
    private final JLabel fetchHint = Components.hint(" ");
    private final PillButton fetchButton = new PillButton("从账户获取", "download", PillButton.Kind.PRIMARY);
    private final PillButton importButton = new PillButton("导入", "upload", PillButton.Kind.SECONDARY);
    private final PillButton exportButton = new PillButton("导出", "download", PillButton.Kind.SECONDARY);
    private final PillButton deleteButton = new PillButton("", "trash", PillButton.Kind.GHOST);
    private final StatCard[] statCards = new StatCard[4];
    private final GachaChart chart = new GachaChart();
    private final JLabel chartSubtitle = Components.label(" ", 11.5f, Font.PLAIN, Theme.MUTED);
    private final JLabel tableSubtitle = Components.label(" ", 11.5f, Font.PLAIN, Theme.MUTED);
    private final FiveStarTableModel tableModel = new FiveStarTableModel();
    private final JTable table = new JTable(tableModel);
    private final CardLayout tableBodyLayout = new CardLayout();
    private final JPanel tableBody = new JPanel(tableBodyLayout);
    private final JLabel tableEmptyLabel = new JLabel(" ", SwingConstants.CENTER);

    private final AtomicBoolean fetchCancel = new AtomicBoolean(false);
    private boolean fetching = false;
    private boolean updatingUid = false;
    private boolean updatingPool = false;
    private String selectedUid = "";
    private String lastAccountId = "";
    private List<GachaRecord> records = new ArrayList<>();
    private GachaStats stats = GachaService.analyze("", Collections.emptyList());
    private SwingWorker<FetchOutcome, String> fetchWorker;
    private boolean importing = false;
    private boolean exporting = false;

    public GachaPage(AppContext ctx, AppFrame frame)
    {
        super(ctx, frame);
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(18, 28, 20, 28));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;

        c.gridy = 0;
        c.insets = new java.awt.Insets(0, 0, 12, 0);
        content.add(buildFetchCard(), c);

        c.gridy = 1;
        c.insets = new java.awt.Insets(0, 0, 12, 0);
        content.add(buildToolbar(), c);

        c.gridy = 2;
        c.insets = new java.awt.Insets(0, 0, 14, 0);
        content.add(buildStats(), c);

        c.gridy = 3;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new java.awt.Insets(0, 0, 0, 0);
        content.add(buildBottom(), c);
        add(content, BorderLayout.CENTER);

        uidCombo.addActionListener(this::onUidChanged);
        poolControl.addChangeListener(index -> {
            if (updatingPool)
            {
                return;
            }

            updateView();
        });
    }

    private JComponent buildFetchCard()
    {
        RoundedPanel card = new RoundedPanel(new BorderLayout(12, 0));
        card.setRadius(15);
        card.setBorderColor(Theme.BORDER);
        card.setBorder(new EmptyBorder(12, 16, 12, 16));

        RoundedPanel badge = new RoundedPanel(new BorderLayout(), Theme.ACCENT_SOFT, 11);
        badge.setPreferredSize(new Dimension(40, 40));
        JLabel icon = new JLabel(Icons.of("key", 19, Theme.ACCENT_LIGHT));
        icon.setHorizontalAlignment(SwingConstants.CENTER);
        badge.add(icon, BorderLayout.CENTER);
        card.add(badge, BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = Components.label("从当前账户获取祈愿记录", 13.5f, Font.BOLD, Theme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        fetchHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(title);
        text.add(Box.createVerticalStrut(3));
        text.add(fetchHint);
        card.add(text, BorderLayout.CENTER);

        fetchButton.setButtonHeight(34);
        fetchButton.setHorizontalPadding(14);
        fetchButton.addActionListener(e -> onFetchClicked());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(fetchButton);
        card.add(right, BorderLayout.EAST);
        return card;
    }

    private JComponent buildToolbar()
    {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        left.setOpaque(false);
        JLabel uidLabel = Components.label("UID", 12f, Font.BOLD, Theme.MUTED);
        uidCombo.setFont(Theme.font(12.5f));
        uidCombo.setPreferredSize(new Dimension(138, 32));
        uidCombo.setMaximumRowCount(12);
        uidCombo.setRenderer(new DefaultListCellRenderer()
        {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus)
            {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
                label.setFont(Theme.font(12.5f));
                String text = value == null ? "" : value.toString();
                label.setText(text.isBlank() ? "暂无抽卡记录" : "UID " + text);
                label.setBorder(new EmptyBorder(4, 8, 4, 8));
                return label;
            }
        });
        left.add(uidLabel);
        left.add(uidCombo);
        left.add(Box.createHorizontalStrut(2));
        left.add(poolControl);
        bar.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);
        importButton.setButtonHeight(32);
        importButton.setHorizontalPadding(12);
        importButton.setFontSize(12f);
        importButton.setBold(false);
        importButton.setToolTipText("导入 UIGF 2.2 / 3.x / 4.x JSON 文件");
        importButton.addActionListener(e -> onImport());
        exportButton.setButtonHeight(32);
        exportButton.setHorizontalPadding(12);
        exportButton.setFontSize(12f);
        exportButton.setBold(false);
        exportButton.setToolTipText("导出当前 UID 的抽卡记录（UIGF 4.1）");
        exportButton.addActionListener(e -> onExport());
        deleteButton.setButtonHeight(32);
        deleteButton.setHorizontalPadding(9);
        deleteButton.setIconName("trash");
        deleteButton.setToolTipText("删除当前 UID 的本机抽卡记录");
        deleteButton.addActionListener(e -> onDelete());
        right.add(importButton);
        right.add(exportButton);
        right.add(deleteButton);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JComponent buildStats()
    {
        JPanel row = new JPanel(new GridLayout(1, 4, 12, 0));
        row.setOpaque(false);
        statCards[0] = new StatCard("总抽数", "list");
        statCards[0].setPreferredSize(new Dimension(150, 94));
        statCards[1] = new StatCard("五星数量", "star");
        statCards[1].setAccent(new Color(0xDF, 0x9E, 0x2E));
        statCards[2] = new StatCard("平均出金", "clock");
        statCards[2].setAccent(Theme.PURPLE);
        statCards[3] = new StatCard("当前垫抽", "target");
        statCards[3].setAccent(Theme.TEAL);
        for (StatCard card : statCards)
        {
            row.add(card);
        }

        return row;
    }

    private JComponent buildBottom()
    {
        JPanel bottom = new JPanel(new GridBagLayout());
        bottom.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        c.gridx = 0;
        c.weightx = 0.43;
        c.insets = new java.awt.Insets(0, 0, 0, 6);
        bottom.add(buildChartCard(), c);
        c.gridx = 1;
        c.weightx = 0.57;
        c.insets = new java.awt.Insets(0, 6, 0, 0);
        bottom.add(buildTableCard(), c);
        return bottom;
    }

    private JComponent buildChartCard()
    {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 8));
        card.setRadius(16);
        card.setFill(Theme.CARD);
        card.setBorderColor(Theme.BORDER);
        card.setBorder(new EmptyBorder(15, 18, 12, 14));
        card.setPreferredSize(new Dimension(300, 250));
        card.setMinimumSize(new Dimension(200, 190));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel title = Components.sectionTitle("五星出货曲线");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        chartSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(chartSubtitle);
        card.add(header, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildTableCard()
    {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 8));
        card.setRadius(16);
        card.setFill(Theme.CARD);
        card.setBorderColor(Theme.BORDER);
        card.setBorder(new EmptyBorder(15, 14, 10, 14));
        card.setPreferredSize(new Dimension(380, 250));
        card.setMinimumSize(new Dimension(280, 190));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel title = Components.sectionTitle("五星记录");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        tableSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(title);
        header.add(Box.createVerticalStrut(2));
        header.add(tableSubtitle);
        card.add(header, BorderLayout.NORTH);

        Components.styleTable(table);
        table.setAutoCreateRowSorter(true);
        table.getSelectionModel().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setRowSelectionAllowed(false);
        table.setFocusable(false);
        table.getColumnModel().getColumn(0).setPreferredWidth(132);
        table.getColumnModel().getColumn(1).setPreferredWidth(102);
        table.getColumnModel().getColumn(2).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setPreferredWidth(46);
        TableColumnModel columns = table.getColumnModel();
        columns.getColumn(3).setMaxWidth(64);
        columns.getColumn(3).setMinWidth(48);
        columns.getColumn(3).setCellRenderer(tableCellRenderer());
        columns.getColumn(2).setCellRenderer(tableCellRenderer());
        columns.getColumn(1).setCellRenderer(tableCellRenderer());
        columns.getColumn(0).setCellRenderer(tableCellRenderer());

        JScrollPane scroll = Components.scrollPane(table, false);
        scroll.setPreferredSize(new Dimension(320, 180));
        tableBody.setOpaque(false);
        tableBody.add(scroll, "table");
        tableEmptyLabel.setFont(Theme.font(12.5f));
        tableEmptyLabel.setForeground(Theme.MUTED);
        tableBody.add(tableEmptyLabel, "empty");
        card.add(tableBody, BorderLayout.CENTER);
        return card;
    }

    private DefaultTableCellRenderer tableCellRenderer()
    {
        return new DefaultTableCellRenderer()
        {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                                                           int row, int column)
            {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, focus, row, column);
                label.setBorder(new EmptyBorder(0, 8, 0, 8));
                label.setFont(Theme.font(column == 2 ? Font.BOLD : Font.PLAIN, 12.5f));
                label.setBackground(Theme.CARD);
                if (column == 3)
                {
                    label.setForeground(Theme.ACCENT);
                    label.setHorizontalAlignment(SwingConstants.CENTER);
                }
                else if (column == 1)
                {
                    label.setForeground(Theme.MUTED);
                    label.setHorizontalAlignment(SwingConstants.LEFT);
                }
                else
                {
                    label.setForeground(column == 2 ? Theme.TEXT : Theme.MUTED);
                    label.setHorizontalAlignment(SwingConstants.LEFT);
                }

                return label;
            }
        };
    }

    private void onUidChanged(ActionEvent event)
    {
        if (updatingUid)
        {
            return;
        }

        Object value = uidCombo.getSelectedItem();
        String uid = value == null ? "" : value.toString().trim();
        if (uid.isBlank() || !uids.contains(uid))
        {
            return;
        }

        selectedUid = uid;
        ctx.config().gachaUid = uid;
        ctx.saveConfig();
        loadRecords();
    }

    @Override
    public void refresh()
    {
        reloadUids();
        if (!fetching)
        {
            updateFetchHint();
        }
    }

    private void reloadUids()
    {
        List<String> latest;
        try
        {
            latest = ctx.gacha().listUids();
        }
        catch (Exception ex)
        {
            Log.error("读取抽卡记录列表失败", ex);
            latest = new ArrayList<>();
        }

        uids.clear();
        uids.addAll(latest);
        String accountId = ctx.selectedAccount() == null ? "" : ctx.selectedAccount().id;
        String accountUid = ctx.selectedAccount() == null ? "" : ctx.selectedAccount().effectiveGameUid();
        boolean accountChanged = !accountId.equals(lastAccountId);
        lastAccountId = accountId;

        String prefer = selectedUid;
        if (uids.isEmpty())
        {
            prefer = "";
        }
        else if (accountChanged && uids.contains(accountUid))
        {
            prefer = accountUid;
        }
        else if (!uids.contains(prefer))
        {
            if (uids.contains(accountUid))
            {
                prefer = accountUid;
            }
            else if (uids.contains(ctx.config().gachaUid))
            {
                prefer = ctx.config().gachaUid;
            }
            else
            {
                prefer = uids.get(0);
            }
        }

        updatingUid = true;
        uidCombo.removeAllItems();
        if (uids.isEmpty())
        {
            uidCombo.addItem("");
        }
        else
        {
            for (String uid : uids)
            {
                uidCombo.addItem(uid);
            }

            uidCombo.setSelectedItem(prefer);
        }

        updatingUid = false;
        uidCombo.setEnabled(!uids.isEmpty());
        selectedUid = prefer;
        if (!prefer.isBlank() && !prefer.equals(ctx.config().gachaUid))
        {
            ctx.config().gachaUid = prefer;
            ctx.saveConfig();
        }

        loadRecords();
    }

    private void loadRecords()
    {
        if (selectedUid.isBlank())
        {
            records = new ArrayList<>();
        }
        else
        {
            try
            {
                records = ctx.gacha().load(selectedUid);
            }
            catch (Exception ex)
            {
                records = new ArrayList<>();
                Dialogs.error(frame, "读取抽卡记录失败", ex);
            }
        }

        stats = GachaService.analyze(selectedUid, records);
        updateView();
    }

    private void updateView()
    {
        int poolIndex = Math.max(0, Math.min(POOL_TYPES.length - 1, poolControl.getSelectedIndex()));
        String filter = POOL_TYPES[poolIndex];
        boolean all = "ALL".equals(filter);
        List<GachaStats.FiveStarEvent> filteredEvents = new ArrayList<>();
        for (GachaStats.FiveStarEvent event : stats.fiveStars)
        {
            if (all || filter.equals(event.type))
            {
                filteredEvents.add(event);
            }
        }

        int total;
        int five;
        int four;
        int three;
        double average;
        int currentPity;
        String poolName;
        if (all)
        {
            total = stats.totalPulls;
            five = stats.fiveStarCount;
            four = stats.fourStarCount;
            three = stats.threeStarCount;
            average = stats.averageFiveStarPity;
            currentPity = stats.maxCurrentPity;
            poolName = "全部卡池";
        }
        else
        {
            GachaStats.PoolStats pool = stats.pool(filter);
            total = pool == null ? 0 : pool.totalPulls;
            five = pool == null ? 0 : pool.fiveStarCount;
            four = pool == null ? 0 : pool.fourStarCount;
            three = pool == null ? 0 : pool.threeStarCount;
            average = pool == null ? 0 : pool.averageFiveStarPity;
            currentPity = pool == null ? 0 : pool.currentPity;
            poolName = GachaRecord.bannerName(filter);
        }

        statCards[0].setData(Integer.toString(total), total > 0 ? "四星 " + four + " · 三星 " + three : "暂无记录");
        statCards[1].setData(Integer.toString(five), total > 0
            ? String.format(Locale.ROOT, "出货率 %.2f%%", 100.0 * five / total) : "暂无记录");
        statCards[2].setData(five > 0 ? String.format(Locale.ROOT, "%.1f 抽", average) : "—", "五星平均垫抽");
        statCards[3].setData(currentPity + " 抽", all ? "各卡池最高" : "当前垫抽");

        chartSubtitle.setText(poolName + (five > 0
            ? String.format(Locale.ROOT, " · 平均 %.1f 抽/五星", average) : " · 最近最多 24 个五星"));
        chart.setEvents(filteredEvents);

        List<GachaStats.FiveStarEvent> newestFirst = new ArrayList<>(filteredEvents);
        Collections.reverse(newestFirst);
        tableModel.setRows(newestFirst);
        tableSubtitle.setText(newestFirst.isEmpty()
            ? poolName + " · 暂无五星"
            : poolName + " · 共 " + newestFirst.size() + " 个五星，点击表头可排序");
        if (newestFirst.isEmpty())
        {
            tableEmptyLabel.setText("当前筛选下还没有五星记录");
            tableBodyLayout.show(tableBody, "empty");
        }
        else
        {
            tableBodyLayout.show(tableBody, "table");
        }

        exportButton.setEnabled(!exporting && !selectedUid.isBlank() && !records.isEmpty());
        deleteButton.setEnabled(!selectedUid.isBlank() && !records.isEmpty());
        importButton.setEnabled(!importing && !fetching);
    }

    private void setHint(String message, Color color)
    {
        fetchHint.setText(message == null || message.isBlank() ? " " : message);
        fetchHint.setForeground(color == null ? Theme.FAINT : color);
    }

    private boolean accountCanFetch(Account account)
    {
        return account != null && account.isCn() && account.launchReady()
            && account.stoken != null && !account.stoken.isBlank()
            && !account.effectiveGameUid().isBlank();
    }

    private void updateFetchHint()
    {
        Account account = ctx.selectedAccount();
        if (account == null)
        {
            setHint("还没有账户。请先在“账户”页扫码登录或导入 Cookie。", Theme.MUTED);
            fetchButton.setEnabled(false);
            fetchButton.setToolTipText("请先添加账户");
            return;
        }

        if (!account.isCn())
        {
            setHint("国际服暂不支持通过账户自动获取祈愿记录，请使用“导入”读取 UIGF 文件。", Theme.MUTED);
            fetchButton.setEnabled(false);
            fetchButton.setToolTipText("国际服请使用 UIGF 导入");
            return;
        }

        if (!account.launchReady() || account.stoken == null || account.stoken.isBlank())
        {
            setHint("账户缺少登录凭据，请到“账户”页刷新登录状态。", Theme.WARNING);
            fetchButton.setEnabled(false);
            fetchButton.setToolTipText("账户缺少登录凭据");
            return;
        }

        if (account.effectiveGameUid().isBlank())
        {
            setHint("账户还没有绑定游戏角色，请到“账户”页点击“刷新登录状态”。", Theme.WARNING);
            fetchButton.setEnabled(false);
            fetchButton.setToolTipText("请先刷新游戏角色");
            return;
        }

        setHint("使用 " + account.displayName() + "（UID " + account.effectiveGameUid()
            + "）的 SToken 生成临时 authkey；authkey 只在内存中用于本次请求，不保存。", Theme.FAINT);
        fetchButton.setEnabled(!fetching && !importing);
        fetchButton.setToolTipText("通过绑定接口生成临时 authkey 并拉取祈愿记录");
    }

    private void onFetchClicked()
    {
        if (fetching)
        {
            fetchCancel.set(true);
            fetchButton.setEnabled(false);
            fetchButton.setText("正在取消…");
            setHint("正在取消获取…", Theme.MUTED);
            if (fetchWorker != null)
            {
                fetchWorker.cancel(true);
            }

            return;
        }

        Account account = ctx.selectedAccount();
        if (account == null)
        {
            Dialogs.info(frame, "还没有账户", "请先在“账户”页扫码登录或导入 Cookie。");
            return;
        }

        if (!account.isCn())
        {
            Dialogs.info(frame, "国际服", "国际服暂不支持通过账户自动获取祈愿记录，请使用“导入”读取 UIGF 文件。");
            return;
        }

        if (!account.launchReady() || account.effectiveGameUid().isBlank())
        {
            Dialogs.error(frame, "无法获取祈愿记录", "账户缺少登录凭据或游戏角色。请先在“账户”页点击“刷新登录状态”。");
            return;
        }

        fetching = true;
        fetchCancel.set(false);
        fetchButton.setEnabled(true);
        fetchButton.setKind(PillButton.Kind.DANGER);
        fetchButton.setIconName("close");
        fetchButton.setText("取消拉取");
        importButton.setEnabled(false);
        exportButton.setEnabled(false);
        deleteButton.setEnabled(false);
        setHint("正在生成临时 authkey 并获取祈愿记录…", Theme.ACCENT_LIGHT);
        frame.setStatus("正在通过账户获取祈愿记录…");
        BooleanSupplier cancel = fetchCancel::get;

        SwingWorker<FetchOutcome, String> worker = new SwingWorker<>()
        {
            @Override
            protected FetchOutcome doInBackground() throws Exception
            {
                // Hutao-like device fingerprint reduces 1034/5003 risk responses; best effort.
                AccountService.ensureDeviceFp(account);
                ctx.saveAccounts();

                // Existing ids let each pool stop as soon as it reaches known history.
                Set<String> knownKeys = new HashSet<>();
                for (GachaRecord record : ctx.gacha().load(account.effectiveGameUid()))
                {
                    knownKeys.add(record.key());
                }

                GachaApi.FetchResult result = GachaApi.fetchForAccount(account, knownKeys, cancel,
                    message -> publish(message));
                if (result.records.isEmpty())
                {
                    return new FetchOutcome(result, 0);
                }

                int added = ctx.gacha().merge(result.uid, result.records);
                return new FetchOutcome(result, added);
            }

            @Override
            protected void process(List<String> chunks)
            {
                if (!chunks.isEmpty() && fetching)
                {
                    String message = chunks.get(chunks.size() - 1);
                    setHint("获取中：" + message, Theme.ACCENT_LIGHT);
                    frame.setStatus("获取中：" + message);
                }
            }

            @Override
            protected void done()
            {
                if (fetchWorker != this)
                {
                    return;
                }

                fetching = false;
                fetchButton.setEnabled(true);
                fetchButton.setKind(PillButton.Kind.PRIMARY);
                fetchButton.setIconName("download");
                fetchButton.setText("从账户获取");
                try
                {
                    FetchOutcome outcome = get();
                    if (outcome.result.uid.isBlank())
                    {
                        setHint("请求成功，但响应中没有 UID", Theme.MUTED);
                        frame.setStatus("没有读取到 UID");
                        updateView();
                        return;
                    }

                    if (outcome.result.records.isEmpty())
                    {
                        setHint("请求成功，没有新增祈愿记录（本机记录已是最新）", Theme.MUTED);
                        frame.setStatus("没有新增祈愿记录");
                        updateView();
                        return;
                    }

                    String uid = outcome.result.uid;
                    selectedUid = uid;
                    ctx.config().gachaUid = uid;
                    ctx.saveConfig();
                    reloadUids();
                    int total = records.size();
                    setHint("获取完成：新增 " + outcome.added + " 条，本机共 " + total + " 条（UID " + uid + "）", Theme.SUCCESS);
                    frame.setStatus("获取完成：新增 " + outcome.added + " 条，本机共 " + total + " 条");
                }
                catch (CancellationException ex)
                {
                    setHint("已取消获取祈愿记录", Theme.MUTED);
                    frame.setStatus("已取消获取");
                    updateView();
                }
                catch (InterruptedException ex)
                {
                    Thread.currentThread().interrupt();
                    updateView();
                }
                catch (ExecutionException ex)
                {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    if (cause instanceof InterruptedException)
                    {
                        setHint("已取消获取祈愿记录", Theme.MUTED);
                        frame.setStatus("已取消获取");
                    }
                    else
                    {
                        setHint("获取失败：" + Dialogs.friendly(cause), Theme.DANGER);
                        frame.setStatus("获取祈愿记录失败");
                        Log.warn("通过账户获取祈愿记录失败：" + cause.getClass().getSimpleName());
                        Dialogs.error(frame, "获取祈愿记录失败", cause);
                    }

                    updateView();
                }
            }
        };
        fetchWorker = worker;
        worker.execute();
    }

    private void onImport()
    {
        if (importing)
        {
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("导入 UIGF 文件");
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        chooser.setFileFilter(new FileNameExtensionFilter("UIGF JSON (*.json)", "json"));
        if (chooser.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION)
        {
            return;
        }

        File selected = chooser.getSelectedFile();
        if (selected == null)
        {
            return;
        }

        importing = true;
        importButton.setEnabled(false);
        fetchButton.setEnabled(false);
        setHint("正在导入 UIGF 文件…", Theme.ACCENT);
        frame.setStatus("正在导入 UIGF 文件…");
        Background.run(this, () -> {
            String text = Files.readString(selected.toPath(), java.nio.charset.StandardCharsets.UTF_8);
            GachaService.ImportResult imported = GachaService.readUigf(text);
            return GachaService.importInto(ctx.gacha(), imported);
        }, summary -> {
            importing = false;
            importButton.setEnabled(true);
            fetchButton.setEnabled(!fetching && accountCanFetch(ctx.selectedAccount()));
            if (summary.totalAdded == 0)
            {
                setHint("UIGF 导入完成：没有新增记录（共读取 " + summary.totalRead + " 条）", Theme.MUTED);
            }
            else
            {
                setHint("UIGF 导入完成：新增 " + summary.totalAdded + " 条（共读取 " + summary.totalRead + " 条）", Theme.SUCCESS);
            }

            String preferred = "";
            String accountUid = ctx.selectedAccount() == null ? "" : ctx.selectedAccount().effectiveGameUid();
            StringBuilder detail = new StringBuilder();
            detail.append("读取 ").append(summary.totalRead).append(" 条记录，新增 ")
                .append(summary.totalAdded).append(" 条。\n");
            for (var entry : summary.addedByUid.entrySet())
            {
                detail.append("UID ").append(entry.getKey()).append("：新增 ").append(entry.getValue()).append(" 条\n");
                if (preferred.isBlank() || entry.getKey().equals(accountUid))
                {
                    preferred = entry.getKey();
                }
            }

            if (!preferred.isBlank())
            {
                selectedUid = preferred;
                ctx.config().gachaUid = preferred;
                ctx.saveConfig();
            }

            reloadUids();
            frame.setStatus("UIGF 导入完成，新增 " + summary.totalAdded + " 条");
            Dialogs.info(frame, "导入完成", detail.toString().trim());
        }, error -> {
            importing = false;
            importButton.setEnabled(true);
            fetchButton.setEnabled(!fetching && accountCanFetch(ctx.selectedAccount()));
            setHint("UIGF 导入失败", Theme.DANGER);
            frame.setStatus("UIGF 导入失败");
            Dialogs.error(frame, "导入失败", error);
        });
    }

    private void onExport()
    {
        if (exporting || selectedUid.isBlank() || records.isEmpty())
        {
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("导出 UIGF 4.1");
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        chooser.setFileFilter(new FileNameExtensionFilter("UIGF JSON (*.json)", "json"));
        chooser.setSelectedFile(new File("UIGF-" + selectedUid + "-"
            + LocalDateTime.now().format(FILE_TIME) + ".json"));
        if (chooser.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION)
        {
            return;
        }

        File selected = chooser.getSelectedFile();
        if (selected == null)
        {
            return;
        }

        Path target = selected.toPath();
        if (!target.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json"))
        {
            target = target.resolveSibling(target.getFileName() + ".json");
        }

        final Path finalTarget = target;
        final String uid = selectedUid;
        final List<GachaRecord> snapshot = new ArrayList<>(records);
        exporting = true;
        exportButton.setEnabled(false);
        frame.setStatus("正在导出 UIGF…");
        Background.run(this, () -> {
            GachaService.exportUigf(finalTarget, uid, snapshot);
            return finalTarget;
        }, file -> {
            exporting = false;
            updateView();
            frame.setStatus("已导出 UIGF：" + file.getFileName());
            setHint("已导出 UID " + uid + " 的 " + snapshot.size() + " 条记录到 " + file.getFileName(), Theme.SUCCESS);
            Dialogs.info(frame, "导出完成", "已导出 " + snapshot.size() + " 条记录：\n" + file);
        }, error -> {
            exporting = false;
            updateView();
            frame.setStatus("导出失败");
            setHint("UIGF 导出失败", Theme.DANGER);
            Dialogs.error(frame, "导出失败", error);
        });
    }

    private void onDelete()
    {
        if (selectedUid.isBlank() || records.isEmpty())
        {
            return;
        }

        String uid = selectedUid;
        boolean ok = Dialogs.confirm(frame, "删除本地记录",
            "仅删除 YSL 本机保存的 UID " + uid + " 抽卡记录，不会影响游戏内祈愿历史。\n"
                + "删除后无法在本启动器内恢复（建议先导出 UIGF）。");
        if (!ok)
        {
            return;
        }

        try
        {
            ctx.gacha().delete(uid);
        }
        catch (Exception ex)
        {
            Dialogs.error(frame, "删除失败", ex);
            return;
        }

        selectedUid = "";
        if (uid.equals(ctx.config().gachaUid))
        {
            ctx.config().gachaUid = "";
            ctx.saveConfig();
        }

        setHint("已删除 UID " + uid + " 的本机抽卡记录", Theme.MUTED);
        frame.setStatus("已删除 UID " + uid + " 的本机抽卡记录");
        reloadUids();
    }

    private static final class FetchOutcome
    {
        final GachaApi.FetchResult result;
        final int added;

        FetchOutcome(GachaApi.FetchResult result, int added)
        {
            this.result = result;
            this.added = added;
        }
    }

    private static final class FiveStarTableModel extends AbstractTableModel
    {
        private final String[] columns = { "时间", "卡池", "五星", "垫抽" };
        private List<GachaStats.FiveStarEvent> rows = new ArrayList<>();

        void setRows(List<GachaStats.FiveStarEvent> rows)
        {
            this.rows = rows == null ? new ArrayList<>() : new ArrayList<>(rows);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount()
        {
            return rows.size();
        }

        @Override
        public int getColumnCount()
        {
            return columns.length;
        }

        @Override
        public String getColumnName(int column)
        {
            return columns[column];
        }

        @Override
        public Class<?> getColumnClass(int columnIndex)
        {
            return columnIndex == 3 ? Integer.class : String.class;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex)
        {
            GachaStats.FiveStarEvent event = rows.get(rowIndex);
            return switch (columnIndex)
            {
                case 0 -> event.time == null ? "" : event.time;
                case 1 -> event.banner;
                case 2 -> event.name;
                case 3 -> event.cost;
                default -> "";
            };
        }
    }


}
