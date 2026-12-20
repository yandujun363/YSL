// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.core.AppConfig;
import ysl.core.AppPaths;
import ysl.core.Log;
import ysl.core.Version;
import ysl.model.Account;
import ysl.model.DailyNote;
import ysl.model.GachaRecord;
import ysl.model.GameRole;
import ysl.model.SignInfo;
import ysl.service.AccountStore;
import ysl.service.AppContext;
import ysl.service.GachaRepository;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Development helper that renders pages offscreen (headless) into PNG files. It uses fake
 * accounts/tokens and never performs a network request, so the screenshots are UI previews.
 */
public final class PreviewRenderer
{
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int WINDOW_WIDTH = 1180;
    private static final int WINDOW_HEIGHT = 720;

    private static long idCounter = 1_000_000_000_000_000_000L;

    private PreviewRenderer()
    {
    }

    public static void main(String[] args) throws Exception
    {
        Path home = Paths.get(args.length > 0 ? args[0] : "build/preview-home").toAbsolutePath().normalize();
        Path outDir = Paths.get(args.length > 1 ? args[1] : "docs").toAbsolutePath().normalize();
        Files.createDirectories(outDir);
        deleteRecursively(home);
        Files.createDirectories(home);
        SwingUtilities.invokeAndWait(() -> {
            try
            {
                renderAll(home, outDir);
            }
            catch (Exception ex)
            {
                ex.printStackTrace();
                throw new RuntimeException(ex);
            }
        });
        System.out.println("Preview images written to " + outDir);
    }

    private static void renderAll(Path home, Path outDir) throws Exception
    {
        System.setProperty("ysl.home", home.toString());
        Theme.install();
        AppPaths paths = new AppPaths(home);
        paths.ensureDirectories();
        Log.init(paths.logFile());

        AppConfig config = new AppConfig();
        AccountStore store = new AccountStore(paths);
        store.loadPlain();
        GachaRepository gacha = new GachaRepository(paths);

        Account cn = buildCnAccount();
        Account global = buildGlobalAccount();
        store.put(cn);
        store.put(global);
        store.save();

        config.selectedAccountId = cn.id;
        config.gamePath = "C:\\Program Files\\HoYoPlay\\games\\Genshin Impact Game\\YuanShen.exe";
        config.fullscreen = true;
        config.gachaUid = cn.effectiveGameUid();
        config.save(paths.configFile());

        gacha.save(cn.effectiveGameUid(), buildRecords("301", 520, new int[] { 68, 132, 210, 274, 356, 430 },
            new String[] { "芙宁娜", "那维莱特", "枫原万叶", "雷电将军", "纳西妲", "夜兰" }, true));
        List<GachaRecord> merged = new ArrayList<>();
        merged.addAll(gacha.load(cn.effectiveGameUid()));
        merged.addAll(buildRecords("302", 160, new int[] { 62, 128 },
            new String[] { "雾切之回光", "护摩之杖" }, false));
        merged.addAll(buildRecords("200", 240, new int[] { 72, 154, 235 },
            new String[] { "迪卢克", "刻晴", "莫娜" }, false));
        merged.addAll(buildRecords("100", 20, new int[] { 8 }, new String[] { "迪卢克" }, false));
        merged.addAll(buildRecords("500", 40, new int[] { 30 }, new String[] { "恰斯卡" }, false));
        merged.sort(Comparator.comparing(r -> r.time));
        gacha.save(cn.effectiveGameUid(), merged);

        AppContext ctx = new AppContext(paths, config, store, gacha);

        HomePage homePage = new HomePage(ctx, null);
        homePage.refresh();
        renderWindow(ctx, AppFrame.PageId.HOME, homePage, outDir.resolve("preview-home.png"));

        DailyNotePage notePage = new DailyNotePage(ctx, null);
        notePage.previewApply(cn, buildNote(), buildSignInfo());
        renderWindow(ctx, AppFrame.PageId.NOTES, notePage, outDir.resolve("preview-notes.png"));

        GachaPage gachaPage = new GachaPage(ctx, null);
        gachaPage.refresh();
        renderWindow(ctx, AppFrame.PageId.GACHA, gachaPage, outDir.resolve("preview-gacha.png"));

        AccountsPage accountsPage = new AccountsPage(ctx, null);
        accountsPage.refresh();
        renderWindow(ctx, AppFrame.PageId.ACCOUNTS, accountsPage, outDir.resolve("preview-accounts.png"));

        SettingsPage settingsPage = new SettingsPage(ctx, null);
        settingsPage.refresh();
        renderWindow(ctx, AppFrame.PageId.SETTINGS, settingsPage, outDir.resolve("preview-settings.png"));

        AboutPage aboutPage = new AboutPage(ctx, null);
        renderWindow(ctx, AppFrame.PageId.ABOUT, aboutPage, outDir.resolve("preview-about.png"));
        Log.shutdown();
    }

    private static Account buildCnAccount()
    {
        Account account = Account.create(true);
        account.label = "旅行者";
        account.aid = "100000001";
        account.mid = "mid_demo_cn";
        account.stoken = "demo-stoken";
        account.ltoken = "demo-ltoken";
        account.cookieToken = "demo-cookie-token";
        GameRole main = new GameRole();
        main.gameBiz = "hk4e_cn";
        main.region = "cn_gf01";
        main.regionName = "天空岛";
        main.gameUid = "100000001";
        main.nickname = "旅行者";
        main.level = 60;
        main.chosen = true;
        GameRole alt = new GameRole();
        alt.gameBiz = "hk4e_cn";
        alt.region = "cn_qd01";
        alt.regionName = "世界树";
        alt.gameUid = "500000002";
        alt.nickname = "小号";
        alt.level = 45;
        account.roles.add(main);
        account.roles.add(alt);
        account.applyPrimaryRole(main);
        account.updatedAt = System.currentTimeMillis() - 3_600_000L;
        return account;
    }

    private static Account buildGlobalAccount()
    {
        Account account = Account.create(false);
        account.label = "国际服演示";
        account.aid = "200000001";
        account.mid = "mid_demo_os";
        account.stoken = "demo-stoken-os";
        account.ltoken = "demo-ltoken-os";
        account.cookieToken = "demo-cookie-os";
        account.gameUid = "600000001";
        account.gameRegion = "os_usa";
        account.nickname = "Traveler";
        account.level = 58;
        account.updatedAt = System.currentTimeMillis() - 7_200_000L;
        return account;
    }

    private static DailyNote buildNote()
    {
        DailyNote note = new DailyNote();
        note.currentResin = 164;
        note.maxResin = 200;
        note.resinRecoverySeconds = 6_900L;
        note.finishedTasks = 4;
        note.totalTasks = 4;
        note.extraTaskRewardReceived = true;
        note.currentHomeCoin = 1580;
        note.maxHomeCoin = 2400;
        note.homeCoinRecoverySeconds = 5_400L;
        note.remainResinDiscountNum = 2;
        note.resinDiscountNumLimit = 3;
        note.currentExpeditionNum = 5;
        note.maxExpeditionNum = 5;
        note.finishedExpeditions = 3;
        note.transformerObtained = true;
        note.transformerReached = false;
        note.transformerRemainingSeconds = 3 * 3600L + 1200L;
        return note;
    }

    private static SignInfo buildSignInfo()
    {
        SignInfo info = new SignInfo();
        info.totalSignDay = 18;
        info.today = "2026-12-20";
        info.signed = false;
        info.subscribed = true;
        return info;
    }

    private static List<GachaRecord> buildRecords(String poolType, int total, int[] fiveStarIndexes,
                                                  String[] fiveStarNames, boolean mix400)
    {
        String[] fourStarNames = { "行秋", "香菱", "班尼特", "菲谢尔", "砂糖", "重云" };
        String[] threeStarNames = { "弹弓", "神射手之誓", "鸦羽弓", "翡玉法球", "飞天御剑", "黎明神剑" };
        List<GachaRecord> records = new ArrayList<>();
        LocalDateTime base = LocalDateTime.of(2025, 1, 1, 12, 0).plusHours(Math.abs("302".hashCode() % 50L));
        int fiveCursor = 0;
        for (int i = 0; i < total; i++)
        {
            GachaRecord record = new GachaRecord();
            record.id = Long.toString(idCounter++);
            record.uid = "100000001";
            boolean isFive = fiveCursor < fiveStarIndexes.length && i == fiveStarIndexes[fiveCursor];
            if (isFive)
            {
                record.rankType = "5";
                record.name = fiveStarNames[Math.min(fiveCursor, fiveStarNames.length - 1)];
                record.itemType = "301".equals(poolType) || "200".equals(poolType) || "100".equals(poolType) ? "角色" : "武器";
                record.itemId = Long.toString(10000000L + fiveCursor + Math.abs(poolType.hashCode() % 1000));
                fiveCursor++;
            }
            else if (i % 10 == 4)
            {
                record.rankType = "4";
                record.name = fourStarNames[(i + poolType.hashCode()) % fourStarNames.length];
                record.itemType = "武器";
                record.itemId = Long.toString(11000000L + i);
            }
            else
            {
                record.rankType = "3";
                record.name = threeStarNames[(i + poolType.hashCode()) % threeStarNames.length];
                record.itemType = "武器";
                record.itemId = Long.toString(12000000L + i);
            }

            record.gachaType = mix400 && i % 3 == 0 ? "400" : poolType;
            record.uigfGachaType = poolType;
            record.time = base.plusMinutes(i * 7L + Math.abs(poolType.hashCode() % 100)).format(TIME);
            record.count = "1";
            records.add(record);
        }

        return records;
    }

    private static void renderWindow(AppContext ctx, AppFrame.PageId selectedPage, JComponent page, Path output)
        throws Exception
    {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);

        TitleBar titleBar = new TitleBar(() -> { }, () -> { }, () -> { });
        titleBar.setPage(selectedPage == AppFrame.PageId.HOME
            ? Version.APP_NAME + " - " + Version.APP_LONG_NAME
            : pageTitle(selectedPage) + " - " + Version.APP_NAME, selectedPage != AppFrame.PageId.HOME);
        root.add(titleBar, BorderLayout.NORTH);

        BackgroundPanel body = new BackgroundPanel(new BorderLayout());
        SidebarPanel sidebar = new SidebarPanel(ctx, id -> { });
        sidebar.setSelected(selectedPage);
        sidebar.refresh(ctx.selectedAccount());
        body.add(sidebar, BorderLayout.WEST);

        JPanel main;
        if (selectedPage == AppFrame.PageId.HOME)
        {
            main = new JPanel(new BorderLayout());
            main.setOpaque(false);
            main.add(page, BorderLayout.CENTER);
        }
        else
        {
            main = new JPanel(new BorderLayout());
            main.setOpaque(true);
            main.setBackground(new Color(0x15, 0x18, 0x21, 244));
            main.add(page, BorderLayout.CENTER);
        }

        body.add(main, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);

        root.setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        root.doLayout();
        layoutDeep(root);
        root.setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        root.doLayout();
        layoutDeep(root);

        BufferedImage image = new BufferedImage(WINDOW_WIDTH, WINDOW_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Theme.BG);
        g.fillRect(0, 0, WINDOW_WIDTH, WINDOW_HEIGHT);
        root.printAll(g);
        g.dispose();
        ImageIO.write(image, "png", output.toFile());
        System.out.println("wrote " + output);
    }

    private static String pageTitle(AppFrame.PageId id)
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

    private static void layoutDeep(Component component)
    {
        if (component instanceof Container container)
        {
            container.doLayout();
            for (Component child : container.getComponents())
            {
                layoutDeep(child);
            }
        }
    }

    private static void deleteRecursively(Path root) throws Exception
    {
        if (!Files.exists(root))
        {
            return;
        }

        try (Stream<Path> stream = Files.walk(root))
        {
            stream.sorted(Comparator.reverseOrder()).forEach(path -> {
                try
                {
                    Files.deleteIfExists(path);
                }
                catch (Exception ignored)
                {
                    // ignore
                }
            });
        }
    }
}

