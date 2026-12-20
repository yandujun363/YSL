// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import ysl.api.ApiException;
import ysl.api.Cookies;
import ysl.api.DataSigner;
import ysl.api.Endpoints;
import ysl.api.GachaApi;
import ysl.api.GameRecordApi;
import ysl.api.Http;
import ysl.api.PassportApi;
import ysl.core.AppConfig;
import ysl.core.AppPaths;
import ysl.core.Crypto;
import ysl.core.Json;
import ysl.model.Account;
import ysl.model.DailyNote;
import ysl.model.GachaRecord;
import ysl.model.GachaStats;
import ysl.model.GameRole;
import ysl.model.SignInfo;
import ysl.service.AccountService;
import ysl.service.AccountStore;
import ysl.service.GachaRepository;
import ysl.service.GachaService;
import ysl.service.GameLauncher;
import ysl.service.GameLocator;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpRequest;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/** Dependency-free self tests (run with ./test.sh). */
public final class SelfTest
{
    private static int passed = 0;
    private static final List<String> failures = new ArrayList<>();
    private static final AtomicInteger apiRequests = new AtomicInteger();
    private static final AtomicInteger rateLimitHits = new AtomicInteger();

    private interface Check
    {
        void run() throws Exception;
    }

    public static void main(String[] args) throws Exception
    {
        Path root = Paths.get(System.getProperty("ysl.test.home", "build/selftest-home")).toAbsolutePath().normalize();
        deleteRecursively(root);
        Files.createDirectories(root);

        run("AppPaths + AppConfig", () -> testPathsAndConfig(root.resolve("paths")));
        run("Crypto fixed vectors", SelfTest::testCryptoVectors);
        run("AccountStore plain/encrypted lifecycle", () -> testAccountStore(root.resolve("store")));
        run("DataSigner canonical query + fixed vectors", SelfTest::testDataSigner);
        run("Cookies + AccountService.fromCookie/fromQrStatus", SelfTest::testCookiesAndAccountParsing);
        run("GachaService analysis", SelfTest::testGachaAnalysis);
        run("UIGF import/export round trip", SelfTest::testUigf);
        run("GachaRepository merge", () -> testGachaRepository(root.resolve("gacha")));
        run("GameLauncher arguments + region validation", SelfTest::testGameLauncher);
        run("Mocked miHoYo API flows", () -> testApi(root.resolve("api")));

        System.out.println();
        System.out.println("Passed checks: " + passed);
        if (!failures.isEmpty())
        {
            System.out.println("FAILED: " + failures.size());
            for (String failure : failures)
            {
                System.out.println(" - " + failure);
            }

            System.exit(1);
        }

        System.out.println("OK");
    }

    private static void run(String name, Check check)
    {
        try
        {
            check.run();
            passed++;
            System.out.println("[PASS] " + name);
        }
        catch (Throwable ex)
        {
            failures.add(name + ": " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            System.out.println("[FAIL] " + name + " -> " + ex);
            StackTraceElement[] trace = ex.getStackTrace();
            for (int i = 0; i < Math.min(5, trace.length); i++)
            {
                System.out.println("       at " + trace[i]);
            }
        }
    }

    private static void check(boolean condition, String message)
    {
        if (!condition)
        {
            throw new AssertionError(message);
        }
    }

    private static void eq(Object expected, Object actual, String message)
    {
        if (expected == null ? actual != null : !expected.equals(actual))
        {
            throw new AssertionError(message + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    // ------------------------------------------------------------------ pure logic

    private static void testPathsAndConfig(Path home) throws Exception
    {
        AppPaths paths = new AppPaths(home);
        paths.ensureDirectories();
        eq(home.resolve(".ysl"), paths.dataDir(), "data dir");
        eq(paths.dataDir().resolve("config.json"), paths.configFile(), "config file");
        eq(paths.gachaDir().resolve("100000001.json"), paths.gachaFile("100000001"), "gacha file");
        check(paths.gachaFile("../x").getFileName().toString().endsWith(".json"), "gacha filename sanitized");
        check(Files.isDirectory(paths.logsDir()), "logs dir created");

        AppConfig config = new AppConfig();
        config.selectedAccountId = "abc";
        config.gamePath = "C:\\Genshin\\YuanShen.exe";
        config.extraArgs = "-foo \"bar baz\"";
        config.fullscreen = false;
        config.borderless = true;
        config.exitAfterLaunch = true;
        config.gachaUid = "100000001";
        config.save(paths.configFile());
        AppConfig loaded = AppConfig.load(paths.configFile());
        eq("abc", loaded.selectedAccountId, "selected account");
        eq(config.gamePath, loaded.gamePath, "game path");
        eq(config.extraArgs, loaded.extraArgs, "extra args");
        eq(false, loaded.fullscreen, "fullscreen");
        eq(true, loaded.borderless, "borderless");
        eq(true, loaded.exitAfterLaunch, "exit after launch");
        eq("100000001", loaded.gachaUid, "gacha uid");
    }

    private static void testCryptoVectors() throws Exception
    {
        char[] password = "correct horse battery staple".toCharArray();
        byte[] salt = Crypto.randomSalt();
        eq(16, salt.length, "salt length");
        var key = Crypto.deriveKey(password, salt, Crypto.DEFAULT_ITERATIONS);
        byte[] plain = "{\"hello\":\"世界\"}".getBytes(StandardCharsets.UTF_8);
        byte[] encrypted = Crypto.encrypt(plain, key, salt, Crypto.DEFAULT_ITERATIONS);
        check(encrypted.length > plain.length + 40, "ciphertext length");
        check(encrypted[0] == 'Y' && encrypted[1] == 'S' && encrypted[2] == 'L' && encrypted[3] == 'V', "magic");
        Crypto.Header header = Crypto.readHeader(encrypted);
        eq(Crypto.DEFAULT_ITERATIONS, header.iterations, "iterations in header");
        check(Arrays.equals(salt, header.salt), "salt in header");
        var key2 = Crypto.deriveKey(password, header.salt, header.iterations);
        check(Arrays.equals(plain, Crypto.decrypt(encrypted, key2)), "round trip");
        Arrays.fill(password, '\0');

        byte[] tampered = encrypted.clone();
        tampered[tampered.length - 1] ^= 0x01;
        try
        {
            Crypto.decrypt(tampered, key2);
            throw new AssertionError("tampered ciphertext must fail");
        }
        catch (Crypto.CryptoException expected)
        {
            // ok
        }

        byte[] badHeader = encrypted.clone();
        badHeader[5] ^= 0x01;
        try
        {
            Crypto.decrypt(badHeader, key2);
            throw new AssertionError("tampered header must fail");
        }
        catch (Crypto.CryptoException expected)
        {
            // ok
        }

        try
        {
            Crypto.deriveKey("wrong".toCharArray(), header.salt, header.iterations);
            Crypto.decrypt(encrypted, Crypto.deriveKey("wrong".toCharArray(), header.salt, header.iterations));
            throw new AssertionError("wrong password must fail");
        }
        catch (Crypto.CryptoException expected)
        {
            // ok
        }
    }

    private static void testAccountStore(Path home) throws Exception
    {
        AppPaths paths = new AppPaths(home);
        paths.ensureDirectories();
        AccountStore store = new AccountStore(paths);
        store.loadPlain();
        eq(0, store.size(), "empty store");

        Account account = Account.create(true);
        account.aid = "100000001";
        account.mid = "mid1";
        account.stoken = "stoken1";
        store.put(account);
        store.save();
        check(Files.isRegularFile(paths.accountsPlain()), "plain file written");
        check(!Files.exists(paths.accountsEncrypted()), "no encrypted file");

        AccountStore plainReload = new AccountStore(paths);
        plainReload.loadPlain();
        eq(1, plainReload.size(), "plain reload");
        eq("stoken1", plainReload.findById(account.id).stoken, "stored token");

        char[] password = "pass-1234".toCharArray();
        store.enableEncryption(password);
        check(Files.isRegularFile(paths.accountsEncrypted()), "encrypted file written");
        check(!Files.exists(paths.accountsPlain()), "plain file removed");
        byte[] encryptedBytes = Files.readAllBytes(paths.accountsEncrypted());

        AccountStore locked = new AccountStore(paths);
        check(locked.hasEncryptedFile(), "encrypted file detected");
        try
        {
            locked.loadPlain();
            throw new AssertionError("loadPlain must refuse encrypted file");
        }
        catch (IOException expected)
        {
            // ok
        }

        try
        {
            locked.unlock("bad-password".toCharArray());
            throw new AssertionError("wrong password must fail");
        }
        catch (Crypto.CryptoException expected)
        {
            // ok
        }

        locked.unlock(password);
        eq("stoken1", locked.findById(account.id).stoken, "unlock token");
        check(locked.isEncrypted(), "unlocked encrypt flag");

        char[] newPassword = "new-pass-5678".toCharArray();
        locked.changePassword(newPassword);
        AccountStore oldPassStore = new AccountStore(paths);
        try
        {
            oldPassStore.unlock(password);
            throw new AssertionError("old password must fail after change");
        }
        catch (Crypto.CryptoException expected)
        {
            // ok
        }

        AccountStore newPassStore = new AccountStore(paths);
        newPassStore.unlock(newPassword);
        eq("stoken1", newPassStore.findById(account.id).stoken, "new password unlock");
        newPassStore.disableEncryption();
        check(Files.isRegularFile(paths.accountsPlain()), "plain file restored");
        check(!Files.exists(paths.accountsEncrypted()), "encrypted file removed");

        AccountStore finalReload = new AccountStore(paths);
        finalReload.loadPlain();
        eq("stoken1", finalReload.findById(account.id).stoken, "plain reload after disable");

        // Tampering with the encrypted file must be detected.
        finalReload.enableEncryption(newPassword);
        byte[] tampered = Files.readAllBytes(paths.accountsEncrypted());
        tampered[tampered.length - 3] ^= 0x55;
        Files.write(paths.accountsEncrypted(), tampered);
        try
        {
            new AccountStore(paths).unlock(password);
            throw new AssertionError("tampered encrypted file must fail");
        }
        catch (Crypto.CryptoException expected)
        {
            // ok
        }

        Arrays.fill(password, '\0');
        Arrays.fill(newPassword, '\0');
        check(Files.size(paths.accountsEncrypted()) == tampered.length, "file intact");
    }

    private static void testDataSigner()
    {
        eq("828ae58879e5c2f792bb673a189b1d99",
            DataSigner.md5Hex("salt=salt&t=1700000000&r=abc123"), "md5 vector");
        eq("1700000000,abc123,828ae58879e5c2f792bb673a189b1d99",
            DataSigner.sign("salt", 1700000000L, "abc123", "", "", false), "gen1 vector");
        eq("1700000000,abc123,7cb93a285891fdeffda280c51ae6de7a",
            DataSigner.sign("s", 1700000000L, "abc123", "{\"x\":1}", "a=1&b=2", true), "gen2 vector");
        eq("a=1&b=2", DataSigner.canonicalQuery("b=2&a=1"), "query sort");
        eq("a=hello world&b=2", DataSigner.canonicalQuery("b=2&a=hello%20world"), "query decode");
        eq("", DataSigner.canonicalQuery(null), "empty query");
        String ds = DataSigner.signGen2(DataSigner.SALT_CN_X4, false, "", "b=2&a=1");
        String[] parts = ds.split(",");
        eq(3, parts.length, "ds parts");
        check(parts[1].matches("\\d{6}"), "gen2 numeric random");
        String gen1 = DataSigner.signGen1(DataSigner.SALT_CN_K2);
        check(gen1.split(",")[1].matches("[a-z0-9]{6}"), "gen1 alphanumeric random");
    }

    private static void testCookiesAndAccountParsing() throws Exception
    {
        Map<String, String> parsed = Cookies.parse("a=1; b = two ;\n a=dup; c=");
        eq("1", parsed.get("a"), "first duplicate wins");
        eq("two", parsed.get("b"), "trim value");
        eq("", parsed.get("c"), "empty value");

        String cnCookie = "stuid=100000001; mid=mid_cn; stoken=st_cn; ltoken_v2=lt_cn; cookie_token_v2=ct_cn; foo=bar";
        Account cn = AccountService.fromCookie(cnCookie, true);
        eq(Account.REGION_CN, cn.region, "cn region");
        eq("100000001", cn.aid, "cn aid");
        eq("mid_cn", cn.mid, "cn mid");
        eq("st_cn", cn.stoken, "cn stoken");
        eq("lt_cn", cn.ltoken, "cn ltoken");
        eq("ct_cn", cn.cookieToken, "cn cookie token");
        check(cn.launchReady(), "cn launch ready");
        eq("mid=mid_cn;stoken=st_cn;stuid=100000001", Cookies.cnSTokenCookie(cn), "stoken cookie");
        eq("ltmid_v2=mid_cn;ltoken_v2=lt_cn;ltuid_v2=100000001", Cookies.cnLTokenCookie(cn), "ltoken cookie");
        eq("account_id_v2=100000001;account_mid_v2=mid_cn;cookie_token_v2=ct_cn",
            Cookies.cnCookieTokenCookie(cn), "cookie token cookie");
        check(Cookies.cnCookieTokenAndLTokenCookie(cn).contains("cookie_token_v2=ct_cn"), "combined cookie has cookie token");
        check(Cookies.cnCookieTokenAndLTokenCookie(cn).contains("ltoken_v2=lt_cn"), "combined cookie has ltoken");

        try
        {
            AccountService.fromCookie("ltuid_v2=100; ltoken_v2=lt", true);
            throw new AssertionError("missing stoken must fail");
        }
        catch (IOException expected)
        {
            // ok
        }

        Account global = AccountService.fromCookie("stuid=200; mid=gmid; stoken=gst; ltoken=glt", false);
        eq(Account.REGION_GLOBAL, global.region, "global region");
        check(global.launchReady(), "global launch ready");
        check(!global.isCn(), "global flag");
        try
        {
            AccountService.fromCookie("stuid=200; mid=gmid", false);
            throw new AssertionError("global missing stoken must fail");
        }
        catch (IOException expected)
        {
            // ok
        }

        PassportApi.QrStatus notConfirmed = new PassportApi.QrStatus("Scanned", "", "", "", "", "");
        try
        {
            AccountService.fromQrStatus(notConfirmed);
            throw new AssertionError("unconfirmed QR must fail");
        }
        catch (IOException expected)
        {
            // ok
        }

        PassportApi.QrStatus confirmed = new PassportApi.QrStatus("Confirmed", "100000001", "mid_cn",
            "st_qr", "lt_qr", "ct_qr");
        Account qr = AccountService.fromQrStatus(confirmed);
        eq("st_qr", qr.stoken, "qr stoken");
        eq("lt_qr", qr.ltoken, "qr ltoken");
        eq("ct_qr", qr.cookieToken, "qr cookie token");
        eq("mid_cn", qr.mid, "qr mid");
    }

    private static GachaRecord rec(String id, String uid, String gachaType, String uigf, String name,
                                   String rank, String time, String count)
    {
        GachaRecord record = new GachaRecord();
        record.id = id;
        record.uid = uid;
        record.gachaType = gachaType;
        record.uigfGachaType = uigf;
        record.name = name;
        record.rankType = rank;
        record.time = time;
        record.count = count;
        record.itemId = "1000" + id;
        record.itemType = "角色";
        return record;
    }

    private static void testGachaAnalysis()
    {
        String uid = "100000001";
        List<GachaRecord> records = new ArrayList<>();
        records.add(rec("1", uid, "301", "301", "三星", "3", "2025-01-01 10:00:00", "1"));
        records.add(rec("2", uid, "400", "301", "五星A", "5", "2025-01-01 10:01:00", "1"));
        records.add(rec("3", uid, "301", "301", "四星", "4", "2025-01-01 10:02:00", "1"));
        records.add(rec("4", uid, "301", "301", "三星", "3", "2025-01-01 10:03:00", "1"));
        records.add(rec("5", uid, "301", "301", "五星B", "5", "2025-01-01 10:04:00", "1"));
        records.add(rec("6", uid, "302", "302", "三星", "3", "2025-01-01 10:05:00", "1"));
        records.add(rec("7", uid, "302", "302", "五星C", "5", "2025-01-01 10:06:00", "1"));
        records.add(rec("8", uid, "200", "200", "三星", "3", "2025-01-01 10:07:00", "1"));
        records.add(rec("9", uid, "200", "200", "三星", "3", "2025-01-01 10:08:00", "1"));
        records.add(rec("10", uid, "200", "200", "三星", "3", "2025-01-01 10:09:00", "1"));

        GachaStats stats = GachaService.analyze(uid, records);
        eq(10, stats.totalPulls, "total pulls");
        eq(3, stats.fiveStarCount, "five stars");
        eq(1, stats.fourStarCount, "four stars");
        eq(6, stats.threeStarCount, "three stars");
        check(Math.abs(stats.averageFiveStarPity - (2 + 3 + 2) / 3.0) < 1e-9, "average pity");
        eq(3, stats.maxCurrentPity, "max current pity");
        GachaStats.PoolStats avatar = stats.pool("301");
        check(avatar != null, "301 pool exists");
        eq(5, avatar.totalPulls, "301 total");
        eq(2, avatar.fiveStarCount, "301 five stars");
        eq(0, avatar.currentPity, "301 current pity");
        eq(3, avatar.maxPity, "301 max pity");
        eq(List.of(2, 3), avatar.fiveStarCosts, "301 costs");
        GachaStats.PoolStats weapon = stats.pool("302");
        eq(0, weapon.currentPity, "302 current pity");
        eq(2, weapon.maxPity, "302 max pity");
        GachaStats.PoolStats standard = stats.pool("200");
        eq(3, standard.currentPity, "200 current pity");
        check(stats.pool("100") != null && stats.pool("500") != null, "all standard pools listed");
        eq(3, stats.fiveStars.size(), "five-star events");
        eq("五星A", stats.fiveStars.get(0).name, "first event");
        eq("角色活动祈愿", stats.fiveStars.get(0).banner, "event banner");
        eq(2, stats.fiveStars.get(0).cost, "event cost");
        eq("301", stats.fiveStars.get(0).type, "event type");
        eq("五星C", stats.fiveStars.get(2).name, "third event");
    }

    private static void testUigf() throws Exception
    {
        String v4 = """
            {
              "info": {"export_timestamp": 1, "export_app": "test", "export_app_version": "1", "version": "v4.1"},
              "hk4e": [
                {"uid": "100000001", "timezone": 8, "lang": "zh-cn", "list": [
                  {"uigf_gacha_type": "301", "gacha_type": "301", "item_id": "10000001", "count": "1",
                   "time": "2025-01-01 10:00:00", "name": "测试", "item_type": "角色", "rank_type": "5", "id": "1"},
                  {"uigf_gacha_type": "301", "gacha_type": "400", "item_id": "10000002", "count": "1",
                   "time": "2025-01-01 10:01:00", "name": "测试2", "item_type": "角色", "rank_type": "4", "id": "2"}
                ]},
                {"uid": "600000001", "timezone": -5, "lang": "en-us", "list": [
                  {"uigf_gacha_type": "200", "gacha_type": "200", "item_id": "20000001", "count": "1",
                   "time": "2025-01-01 10:02:00", "name": "Test", "item_type": "Weapon", "rank_type": "3", "id": "3"}
                ]}
              ]
            }
            """;
        GachaService.ImportResult v4Result = GachaService.readUigf(v4);
        eq(2, v4Result.byUid.size(), "v4 uid groups");
        eq(2, v4Result.byUid.get("100000001").size(), "v4 first group");
        eq(1, v4Result.byUid.get("600000001").size(), "v4 second group");
        eq("301", v4Result.byUid.get("100000001").get(1).canonicalType(), "400 canonicalized");
        eq(3, v4Result.total, "v4 total");

        String v3 = """
            {"info":{"uid":"100000001","lang":"zh-cn","uigf_version":"v3.0"},
             "list":[
               {"uigf_gacha_type":"200","gacha_type":200,"item_id":"10000001","count":"1",
                "time":"2025-01-01 10:00:00","name":"A","item_type":"武器","rank_type":3,"id":42}
             ]}
            """;
        GachaService.ImportResult v3Result = GachaService.readUigf(v3);
        eq(1, v3Result.total, "v3 total");
        eq("100000001", v3Result.byUid.get("100000001").get(0).uid, "v3 uid");
        eq("42", v3Result.byUid.get("100000001").get(0).id, "numeric id converted");

        List<GachaRecord> records = new ArrayList<>();
        records.add(rec("1", "100000001", "301", "301", "角色A", "5", "2025-01-01 10:00:00", "1"));
        records.add(rec("2", "100000001", "400", "301", "角色B", "4", "2025-01-01 10:01:00", "1"));
        records.add(rec("3", "100000001", "302", "302", "武器C", "5", "2025-01-01 10:02:00", "1"));
        String exported = GachaService.exportUigf("100000001", records);
        JsonObject root = Json.parseObject(exported);
        eq("v4.1", root.getAsJsonObject("info").get("version").getAsString(), "export version");
        check(root.has("hk4e"), "export hk4e");
        GachaService.ImportResult roundTrip = GachaService.readUigf(exported);
        eq(1, roundTrip.byUid.size(), "round trip groups");
        List<GachaRecord> restored = roundTrip.byUid.get("100000001");
        eq(3, restored.size(), "round trip size");
        eq("301", restored.get(1).canonicalType(), "round trip 400->301");
        eq("武器C", restored.get(2).name, "round trip name");
        eq("5", restored.get(2).rankType, "round trip rank");
        eq("1", restored.get(0).count, "round trip count");

        try
        {
            GachaService.readUigf("{\"foo\":1}");
            throw new AssertionError("invalid UIGF must fail");
        }
        catch (IOException expected)
        {
            // ok
        }

        try
        {
            GachaService.readUigf("{\"hk4e\":[],\"info\":{}}");
            throw new AssertionError("empty UIGF must fail");
        }
        catch (IOException expected)
        {
            // ok
        }
    }

    private static void testGachaRepository(Path home) throws Exception
    {
        AppPaths paths = new AppPaths(home);
        paths.ensureDirectories();
        GachaRepository repository = new GachaRepository(paths);
        String uid = "100000001";
        List<GachaRecord> incoming = new ArrayList<>();
        incoming.add(rec("2", uid, "301", "301", "B", "3", "2025-01-01 10:01:00", "1"));
        incoming.add(rec("1", uid, "301", "301", "A", "3", "2025-01-01 10:00:00", "1"));
        eq(2, repository.merge(uid, incoming), "first merge");
        eq(0, repository.merge(uid, incoming), "idempotent merge");
        List<GachaRecord> loaded = repository.load(uid);
        eq(2, loaded.size(), "loaded size");
        eq("1", loaded.get(0).id, "sorted by time");
        eq(List.of(uid), repository.listUids(), "list uids");
        int added = repository.merge(uid, List.of(rec("3", uid, "301", "301", "C", "4", "2025-01-01 10:02:00", "1")));
        eq(1, added, "third row added");
        eq(3, repository.load(uid).size(), "three rows");
        check(repository.delete(uid), "delete");
        eq(0, repository.listUids().size(), "empty after delete");
    }

    private static void testGameLauncher() throws Exception
    {
        eq(List.of("-screen-width 1920", "-foo", "bar baz"),
            GameLauncher.splitCommandLine("\"-screen-width 1920\" -foo 'bar baz'"), "quote splitting");
        eq(List.of("a", "b\\c"), GameLauncher.splitCommandLine("a \"b\\\\c\""), "escaped backslash");
        try
        {
            GameLauncher.splitCommandLine("\"unterminated");
            throw new AssertionError("unterminated quote must fail");
        }
        catch (IOException expected)
        {
            // ok
        }

        List<String> args = GameLauncher.buildArguments("TICKET", true, false, "-x 1");
        eq("-screen-fullscreen", args.get(0), "fullscreen flag");
        eq("1", args.get(1), "fullscreen value");
        check(args.contains("login_auth_ticket=TICKET"), "ticket argument");
        check(args.contains("-x") && args.contains("1"), "extra args");
        check(!args.contains("-popupwindow"), "no borderless");
        List<String> windowed = GameLauncher.buildArguments("T", false, true, "");
        eq("0", windowed.get(1), "windowed value");
        check(windowed.contains("-popupwindow"), "borderless flag");

        try
        {
            GameLauncher.buildArguments("T", true, false, "login_auth_ticket=bad");
            throw new AssertionError("ticket override must fail");
        }
        catch (IOException expected)
        {
            // ok
        }

        Account cn = Account.create(true);
        cn.aid = "1";
        cn.mid = "m";
        cn.stoken = "s";
        Account global = Account.create(false);
        global.mid = "m";
        global.stoken = "s";
        GameLauncher.validateRegion(cn, Path.of("C:\\Game\\YuanShen.exe"));
        GameLauncher.validateRegion(global, Path.of("C:\\Game\\GenshinImpact.exe"));
        try
        {
            GameLauncher.validateRegion(cn, Path.of("C:\\Game\\GenshinImpact.exe"));
            throw new AssertionError("CN/global mismatch must fail");
        }
        catch (IOException expected)
        {
            // ok
        }

        try
        {
            GameLauncher.validateRegion(global, Path.of("C:\\Game\\YuanShen.exe"));
            throw new AssertionError("global/CN mismatch must fail");
        }
        catch (IOException expected)
        {
            // ok
        }

        check(GameLocator.looksChineseExecutable(Path.of("YuanShen.exe")), "cn exe name");
        check(GameLocator.looksOverseaExecutable(Path.of("GenshinImpact.exe")), "os exe name");

        eq("-screen-fullscreen 1 login_auth_ticket=a+b/c= -x \"hello world\"",
            GameLauncher.windowsCommandLine(List.of("-screen-fullscreen", "1",
                "login_auth_ticket=a+b/c=", "-x", "hello world")), "windows command line");
        eq("C:\\path\\", GameLauncher.windowsCommandLine(List.of("C:\\path\\")),
            "backslashes without spaces stay bare");
        eq("\"C:\\my dir\\\\\"", GameLauncher.windowsCommandLine(List.of("C:\\my dir\\")),
            "trailing backslash is doubled inside quotes");
        eq("\"a\\\"b\"", GameLauncher.windowsCommandLine(List.of("a\"b")),
            "embedded quote is escaped");
        check(GameLauncher.isElevationRequired(new IOException(
            "Cannot run program \"YuanShen.exe\": CreateProcess error=740, 请求的操作需要提升。")),
            "detect CreateProcess error=740");
        check(!GameLauncher.isElevationRequired(new IOException("CreateProcess error=2, 找不到文件")),
            "ignore other CreateProcess errors");
    }

    // ------------------------------------------------------------------ mock API

    private static void testApi(Path home) throws Exception
    {
        AppPaths paths = new AppPaths(home);
        paths.ensureDirectories();
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(Executors.newFixedThreadPool(4, runnable -> {
            Thread thread = new Thread(runnable, "ysl-mock-server");
            thread.setDaemon(true);
            return thread;
        }));
        server.createContext("/", SelfTest::handleMock);
        server.start();
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        System.setProperty("ysl.api.cn.passport", base);
        System.setProperty("ysl.api.os.passport", base);
        System.setProperty("ysl.api.cn.gacha", base);
        System.setProperty("ysl.api.os.gacha", base);
        System.setProperty("ysl.api.cn.binding", base);
        System.setProperty("ysl.api.cn.record", base);
        System.setProperty("ysl.api.cn.sign", base);
        System.setProperty("ysl.api.cn.publicData", base);
        System.setProperty("ysl.gacha.delayMs", "0");
        System.setProperty("ysl.gacha.rateLimitWaitMs", "0");
        try
        {
            PassportApi.QrTicket qrTicket = PassportApi.createQrLogin();
            eq("https://example.test/qr", qrTicket.url, "qr url");
            eq("ticket-1", qrTicket.ticket, "qr ticket");
            PassportApi.QrStatus qrStatus = PassportApi.queryQrLogin("ticket-1");
            check(qrStatus.confirmed(), "qr confirmed");
            eq("100000001", qrStatus.aid, "qr aid");
            eq("st_mock", qrStatus.stoken, "qr stoken");
            eq("lt_mock", qrStatus.ltoken, "qr ltoken");
            eq("ct_mock", qrStatus.cookieToken, "qr cookie token");

            Account account = Account.create(true);
            account.aid = "100000001";
            account.mid = "mid_mock";
            account.stoken = "st_mock";
            AccountService.refreshCnAccount(account);
            eq("lt_mock", account.ltoken, "refreshed ltoken");
            eq("ct_mock", account.cookieToken, "refreshed cookie token");
            eq(2, account.roles.size(), "roles (multi-role filtered to hk4e_cn)");
            eq("100000001", account.effectiveGameUid(), "effective uid");
            eq("cn_gf01", account.effectiveGameRegion(), "effective region");
            eq("旅行者", account.nickname, "nickname");
            eq(60, account.level, "level");
            eq("fp_mock", account.deviceFp, "device fingerprint");
            check(account.fingerprintUpdatedAt > 0, "fingerprint timestamp");
            // Switching to the second Genshin role must update the derived launch/API target.
            GameRole altRole = account.roles.get(1);
            account.applyPrimaryRole(altRole);
            eq("500000002", account.effectiveGameUid(), "alt role uid");
            eq("cn_qd01", account.effectiveGameRegion(), "alt role region");
            account.applyPrimaryRole(account.primaryRole());
            eq("100000001", account.effectiveGameUid(), "primary role restored");

            account.ltoken = "lt_mock";
            account.cookieToken = "ct_mock";
            eq("TICKET-CN", PassportApi.createAuthTicket(account), "cn ticket");

            Account global = Account.create(false);
            global.aid = "200000001";
            global.mid = "gmid";
            global.stoken = "gst";
            eq("TICKET-OS", PassportApi.createAuthTicket(global), "global ticket");

            DailyNote note = GameRecordApi.fetchCnDailyNote(account);
            eq(164, note.currentResin, "resin");
            eq(200, note.maxResin, "max resin");
            eq(6900L, note.resinRecoverySeconds, "resin recovery");
            eq(4, note.finishedTasks, "tasks done");
            eq(4, note.totalTasks, "tasks total");
            check(note.extraTaskRewardReceived, "extra reward");
            eq(1580, note.currentHomeCoin, "home coin");
            eq(2400, note.maxHomeCoin, "max home coin");
            eq(2, note.remainResinDiscountNum, "remain discount");
            eq(3, note.resinDiscountNumLimit, "discount limit");
            eq(2, note.currentExpeditionNum, "current expedition");
            eq(1, note.finishedExpeditions, "finished expeditions");
            check(note.transformerObtained && !note.transformerReached, "transformer state");
            eq(12000L, note.transformerRemainingSeconds, "transformer seconds");

            SignInfo signInfo = GameRecordApi.fetchCnSignInfo(account);
            eq(18, signInfo.totalSignDay, "sign day");
            eq("2026-12-20", signInfo.today, "sign today");
            check(!signInfo.signed, "not signed");
            check(signInfo.subscribed, "subscribed");
            GameRecordApi.signCn(account);

            // Account-based fetch: SToken -> genAuthKey -> getGachaLog (no pasted URL).
            List<String> accountProgress = new ArrayList<>();
            GachaApi.FetchResult accountFetched = GachaApi.fetchForAccount(account, () -> false, accountProgress::add);
            eq("100000001", accountFetched.uid, "account gacha uid");
            eq(22, accountFetched.records.size(), "account gacha records");
            check(accountProgress.size() >= 2, "account gacha progress");
            check(lastGachaQuery.contains("auth_appid=webview_gacha"), "genAuthKey query app id");
            check(lastGachaQuery.contains("authkey=abc%2Bdef%3D"), "genAuthKey query encoded authkey");

            String query = "authkey=" + URLEncoder.encode("abc+def=", StandardCharsets.UTF_8)
                + "&authkey_ver=1&sign_type=2&game_biz=hk4e_cn&lang=zh-cn&region=cn_gf01";
            List<String> progress = new ArrayList<>();
            GachaApi.FetchResult fetched = GachaApi.fetch("https://example.test/getGachaLog?" + query
                + "&gacha_type=301&size=20", false, () -> false, progress::add);
            eq("100000001", fetched.uid, "gacha uid");
            eq(22, fetched.records.size(), "gacha pagination");
            check(progress.size() >= 2, "gacha progress callbacks");
            check(progress.get(0).contains("角色活动祈愿"), "progress banner name");
            GachaRecord first = fetched.records.get(0);
            eq("999", first.id, "oldest first");
            eq("301", first.canonicalType(), "gacha canonical");
            eq("100000001", first.uid, "record uid");
            check(fetched.records.stream().anyMatch(r -> "400".equals(r.gachaType) && "301".equals(r.uigfGachaType)),
                "400 record canonicalized");

            // Incremental fetch: stop each pool at the first already-known record.
            Set<String> known = new HashSet<>();
            for (int id = 1018; id >= 1001; id--)
            {
                known.add(Integer.toString(id));
            }
            GachaApi.FetchResult incremental = GachaApi.fetch(
                "https://example.test/getGachaLog?" + query, false, known, () -> false, null);
            eq(2, incremental.records.size(), "incremental fetch returns only newer records");
            check(incremental.records.stream().anyMatch(r -> "1020".equals(r.id))
                && incremental.records.stream().anyMatch(r -> "1019".equals(r.id)),
                "incremental fetch keeps the two new ids");

            // -110 is retried after the configured cooldown.
            rateLimitHits.set(0);
            List<String> rateLimitProgress = new ArrayList<>();
            GachaApi.FetchResult retried = GachaApi.fetch(
                "https://example.test/getGachaLog?authkey=ratelimit&authkey_ver=1&sign_type=2"
                    + "&game_biz=hk4e_cn&lang=zh-cn&region=cn_gf01",
                false, () -> false, rateLimitProgress::add);
            eq(22, retried.records.size(), "rate limited fetch retried and succeeded");
            check(rateLimitProgress.stream().anyMatch(m -> m.contains("访问过于频繁")),
                "rate limit progress message");

            try
            {
                GachaApi.fetch("https://example.test/getGachaLog?" + query.replace(URLEncoder.encode("abc+def=", StandardCharsets.UTF_8), "expired"),
                    false, () -> false, null);
                throw new AssertionError("expired authkey must fail");
            }
            catch (ApiException expected)
            {
                eq(-101, expected.retcode, "authkey retcode");
                check(expected.getMessage().contains("过期"), "authkey message");
            }

            // Bare authkey with preferOversea=true uses hk4e_global; response is the same mock.
            GachaApi.FetchResult osFetched = GachaApi.fetch("abc+def=", true, () -> false, null);
            eq(22, osFetched.records.size(), "oversea bare-authkey fetch");
            check(lastGachaQuery.contains("game_biz=hk4e_global"), "oversea game_biz");

            try
            {
                HttpRequest request = Http.builder(base + "/mock/retcode5003").GET().build();
                Http.sendJson(request, "获取实时便笺");
                throw new AssertionError("retcode 5003 must fail");
            }
            catch (ApiException expected)
            {
                eq(5003, expected.retcode, "5003 retcode");
                check(expected.getMessage().contains("存在风险"), "5003 friendly message");
            }
        }
        finally
        {
            server.stop(0);
            System.clearProperty("ysl.api.cn.passport");
            System.clearProperty("ysl.api.os.passport");
            System.clearProperty("ysl.api.cn.gacha");
            System.clearProperty("ysl.api.os.gacha");
            System.clearProperty("ysl.api.cn.binding");
            System.clearProperty("ysl.api.cn.record");
            System.clearProperty("ysl.api.cn.sign");
            System.clearProperty("ysl.api.cn.publicData");
            System.clearProperty("ysl.gacha.delayMs");
            System.clearProperty("ysl.gacha.rateLimitWaitMs");
        }
    }

    private static volatile String lastGachaQuery = "";

    private static void handleMock(HttpExchange exchange) throws IOException
    {
        apiRequests.incrementAndGet();
        String path = exchange.getRequestURI().getPath();
        try
        {
            switch (path)
            {
                case "/account/ma-cn-passport/app/createQRLogin" ->
                {
                    requireMethod(exchange, "POST");
                    requireHeader(exchange, "x-rpc-app_id", "ddxf5dufpuyo");
                    requireNonBlankHeader(exchange, "x-rpc-device_id");
                    respond(exchange, "{\"retcode\":0,\"message\":\"OK\",\"data\":{\"url\":\"https://example.test/qr\",\"ticket\":\"ticket-1\"}}");
                }
                case "/account/ma-cn-passport/app/queryQRLoginStatus" ->
                {
                    requireMethod(exchange, "POST");
                    requireHeader(exchange, "x-rpc-app_id", "ddxf5dufpuyo");
                    JsonObject body = bodyJson(exchange);
                    requireEq("ticket-1", body.has("ticket") ? body.get("ticket").getAsString() : null, "qr ticket body");
                    respond(exchange, """
                        {"retcode":0,"message":"OK","data":{
                          "status":"Confirmed",
                          "user_info":{"aid":"100000001","mid":"mid_mock"},
                          "tokens":[
                            {"token_type":1,"token":"st_mock"},
                            {"token_type":2,"token":"lt_mock"},
                            {"token_type":4,"token":"ct_mock"}
                          ]}}
                        """);
                }
                case "/account/ma-cn-session/app/exchange" ->
                {
                    requireMethod(exchange, "POST");
                    requireHeader(exchange, "x-rpc-app_id", "bll8iq97cem8");
                    requireHeader(exchange, "x-rpc-client_type", "2");
                    String body = bodyString(exchange);
                    JsonObject json = Json.parseObject(body);
                    verifyGen2(exchange, DataSigner.SALT_PASSPORT, body, "", true);
                    requireEq("mid_mock", json.get("mid").getAsString(), "exchange mid");
                    JsonObject src = json.getAsJsonObject("src_token");
                    requireEq("st_mock", src.get("token").getAsString(), "exchange source token");
                    int type = json.get("dst_token_type").getAsInt();
                    String token = type == 2 ? "lt_mock" : type == 4 ? "ct_mock" : "unknown";
                    respond(exchange, "{\"retcode\":0,\"message\":\"OK\",\"data\":{\"token\":{\"token\":\""
                        + token + "\",\"token_type\":" + type + "},\"user_info\":{\"aid\":100000001}}}");
                }
                case "/account/ma-cn-verifier/app/createAuthTicketByGameBiz" ->
                {
                    requireMethod(exchange, "POST");
                    requireHeader(exchange, "x-rpc-app_id", "ddxf5dufpuyo");
                    requireHeaderContains(exchange, "Cookie", "ltoken_v2=lt_mock");
                    requireHeader(exchange, "x-rpc-device_fp", "fp_mock");
                    JsonObject json = bodyJson(exchange);
                    requireEq("hk4e_cn", json.get("game_biz").getAsString(), "cn ticket game_biz");
                    requireEq("mid_mock", json.get("mid").getAsString(), "cn ticket mid");
                    requireEq("st_mock", json.get("stoken").getAsString(), "cn ticket stoken");
                    requireEq(100000001L, json.get("uid").getAsLong(), "cn ticket uid");
                    respond(exchange, "{\"retcode\":0,\"message\":\"OK\",\"data\":{\"ticket\":\"TICKET-CN\"}}");
                }
                case "/account/ma-verifier/api/createAuthTicketBySToken" ->
                {
                    requireMethod(exchange, "POST");
                    requireHeader(exchange, "x-rpc-app_id", "ddxf6vlr1reo");
                    requireHeader(exchange, "x-rpc-client_type", "3");
                    requireNonBlankHeader(exchange, "x-rpc-device_id");
                    JsonObject json = bodyJson(exchange);
                    requireEq("hk4e_global", json.get("biz_name").getAsString(), "os ticket biz_name");
                    requireEq("gmid", json.get("mid").getAsString(), "os ticket mid");
                    requireEq("gst", json.get("stoken").getAsString(), "os ticket stoken");
                    respond(exchange, "{\"retcode\":0,\"message\":\"OK\",\"data\":{\"ticket\":\"TICKET-OS\"}}");
                }
                case "/binding/api/getUserGameRolesByStoken" ->
                {
                    requireMethod(exchange, "GET");
                    if (!header(exchange, "Cookie").contains("mid=mid_mock"))
                    {
                        respond(exchange, "{\"retcode\":-100,\"message\":\"登录状态失效，请重新登录\"}");
                        return;
                    }
                    requireHeaderContains(exchange, "Cookie", "stoken=st_mock");
                    requireHeaderContains(exchange, "Cookie", "stuid=100000001");
                    requireHeaderContains(exchange, "Cookie", "mid=mid_mock");
                    requireHeader(exchange, "x-rpc-client_type", "2");
                    requireHeader(exchange, "Referer", "https://app.mihoyo.com");
                    verifyGen1(exchange, DataSigner.SALT_CN_K2);
                    respond(exchange, """
                        {"retcode":0,"message":"OK","data":{"list":[
                          {"game_biz":"hk4e_cn","region":"cn_gf01","game_uid":"100000001","nickname":"旅行者",
                           "level":60,"is_chosen":true,"region_name":"天空岛"},
                          {"game_biz":"hk4e_cn","region":"cn_qd01","game_uid":"500000002","nickname":"小号",
                           "level":45,"is_chosen":false,"region_name":"世界树"},
                          {"game_biz":"bh3_cn","region":"cn_gf01","game_uid":"999","nickname":"other","level":1}
                        ]}}
                        """);
                }
                case "/game_record/app/genshin/api/dailyNote" ->
                {
                    requireMethod(exchange, "GET");
                    requireHeaderContains(exchange, "Cookie", "cookie_token_v2=ct_mock");
                    requireHeaderContains(exchange, "Cookie", "ltoken_v2=lt_mock");
                    requireHeader(exchange, "x-rpc-device_fp", "fp_mock");
                    requireHeader(exchange, "x-rpc-client_type", "5");
                    requireHeader(exchange, "x-rpc-tool_verison", "v5.0.1-ys");
                    requireEq("role_id=100000001&server=cn_gf01", exchange.getRequestURI().getRawQuery(), "daily note query");
                    verifyGen2(exchange, DataSigner.SALT_CN_X4, "", exchange.getRequestURI().getQuery(), true);
                    respond(exchange, """
                        {"retcode":0,"message":"OK","data":{
                          "current_resin":164,"max_resin":200,"resin_recovery_time":"6900",
                          "finished_task_num":4,"total_task_num":4,"is_extra_task_reward_received":true,
                          "current_home_coin":1580,"max_home_coin":2400,"home_coin_recovery_time":"5400",
                          "remain_resin_discount_num":2,"resin_discount_num_limit":3,
                          "current_expedition_num":2,"max_expedition_num":5,
                          "expeditions":[{"status":"Finished","remained_time":"0"},{"status":"Ongoing","remained_time":"123"}],
                          "transformer":{"obtained":true,"recovery_time":{"Day":0,"Hour":3,"Minute":20,"Second":0,"reached":false}}
                        }}
                        """);
                }
                case "/event/luna/info" ->
                {
                    requireMethod(exchange, "GET");
                    requireHeaderContains(exchange, "Cookie", "cookie_token_v2=ct_mock");
                    requireHeader(exchange, "x-rpc-device_fp", "fp_mock");
                    requireHeader(exchange, "x-rpc-signgame", "hk4e");
                    requireTrue(!header(exchange, "Cookie").contains("ltoken_v2"), "sign info must use cookie token only");
                    String query = exchange.getRequestURI().getRawQuery();
                    requireTrue(query.contains("act_id=e202311201442471"), "sign info act_id");
                    requireTrue(query.contains("uid=100000001"), "sign info uid");
                    requireTrue(query.contains("region=cn_gf01"), "sign info region");
                    verifyGen1(exchange, DataSigner.SALT_CN_LK2);
                    respond(exchange, """
                        {"retcode":0,"message":"OK","data":{"total_sign_day":18,"today":"2026-12-20",
                          "is_sign":false,"is_sub":true,"sign_cnt_missed":2}}
                        """);
                }
                case "/event/luna/sign" ->
                {
                    requireMethod(exchange, "POST");
                    requireHeaderContains(exchange, "Cookie", "cookie_token_v2=ct_mock");
                    requireHeader(exchange, "x-rpc-device_fp", "fp_mock");
                    requireHeader(exchange, "x-rpc-signgame", "hk4e");
                    JsonObject json = bodyJson(exchange);
                    requireEq("e202311201442471", json.get("act_id").getAsString(), "sign act_id");
                    requireEq("cn_gf01", json.get("region").getAsString(), "sign region");
                    requireEq("100000001", json.get("uid").getAsString(), "sign uid");
                    verifyGen1(exchange, DataSigner.SALT_CN_LK2);
                    respond(exchange, "{\"retcode\":0,\"message\":\"OK\",\"data\":{\"success\":1,\"is_risk\":false,\"risk_code\":0,\"gt\":\"\",\"challenge\":\"\"}}");
                }
                case "/binding/api/genAuthKey" ->
                {
                    requireMethod(exchange, "POST");
                    if (!header(exchange, "Cookie").contains("mid=mid_mock"))
                    {
                        respond(exchange, "{\"retcode\":-100,\"message\":\"登录状态失效，请重新登录\"}");
                        return;
                    }
                    requireHeader(exchange, "x-rpc-client_type", "5");
                    requireHeader(exchange, "Referer", "https://app.mihoyo.com");
                    requireHeader(exchange, "x-rpc-device_fp", "fp_mock");
                    requireHeaderContains(exchange, "Cookie", "stoken=st_mock");
                    requireHeaderContains(exchange, "Cookie", "stuid=100000001");
                    requireHeaderContains(exchange, "Cookie", "mid=mid_mock");
                    verifyGen1(exchange, DataSigner.SALT_CN_LK2);
                    JsonObject json = bodyJson(exchange);
                    requireEq("webview_gacha", json.get("auth_appid").getAsString(), "genAuthKey auth_appid");
                    requireEq("hk4e_cn", json.get("game_biz").getAsString(), "genAuthKey game_biz");
                    requireEq(100000001, json.get("game_uid").getAsInt(), "genAuthKey game_uid");
                    requireEq("cn_gf01", json.get("region").getAsString(), "genAuthKey region");
                    respond(exchange, "{\"retcode\":0,\"message\":\"OK\",\"data\":{\"authkey\":\"abc+def=\",\"authkey_ver\":1,\"sign_type\":2}}");
                }
                case "/gacha_info/api/getGachaLog" ->
                {
                    requireMethod(exchange, "GET");
                    String rawQuery = exchange.getRequestURI().getRawQuery();
                    lastGachaQuery = rawQuery;
                    LinkedHashMap<String, String> params = parseRawQuery(rawQuery);
                    String authkey = params.get("authkey");
                    if ("expired".equals(authkey))
                    {
                        respond(exchange, "{\"retcode\":-101,\"message\":\"authkey timeout\"}");
                        return;
                    }

                    if ("ratelimit".equals(authkey) && rateLimitHits.getAndIncrement() == 0)
                    {
                        respond(exchange, "{\"retcode\":-110,\"message\":\"visit too frequently\"}");
                        return;
                    }

                    requireEq("ratelimit".equals(authkey) ? "ratelimit" : "abc+def=", authkey, "gacha authkey");
                    requireEq("20", params.get("size"), "gacha size");
                    String type = params.get("gacha_type");
                    String endId = params.get("end_id");
                    if ("301".equals(type))
                    {
                        if ("0".equals(endId))
                        {
                            StringBuilder list = new StringBuilder();
                            for (int id = 1020; id >= 1001; id--)
                            {
                                if (list.length() > 0)
                                {
                                    list.append(',');
                                }

                                String gachaType = id == 1010 ? "400" : "301";
                                list.append(gachaRecordJson(Integer.toString(id), "100000001", gachaType, "301", "测试" + id, "3"));
                            }

                            respond(exchange, "{\"retcode\":0,\"message\":\"OK\",\"data\":{\"list\":[" + list + "]}}");
                        }
                        else if ("1001".equals(endId))
                        {
                            respond(exchange, "{\"retcode\":0,\"message\":\"OK\",\"data\":{\"list\":["
                                + gachaRecordJson("1000", "100000001", "301", "301", "测试1000", "4") + ","
                                + gachaRecordJson("999", "100000001", "301", "301", "测试999", "3") + "]}}");
                        }
                        else
                        {
                            fail(exchange, "unexpected end_id " + endId);
                        }
                    }
                    else
                    {
                        respond(exchange, "{\"retcode\":0,\"message\":\"OK\",\"data\":{\"list\":[]}}");
                    }
                }
                case "/mock/retcode5003" ->
                    respond(exchange, "{\"retcode\":5003,\"message\":\"未知错误\"}");
                case "/device-fp/api/getFp" ->
                {
                    requireMethod(exchange, "POST");
                    JsonObject json = bodyJson(exchange);
                    requireEq("bbs_cn", json.get("app_name").getAsString(), "device fp app_name");
                    requireTrue(json.has("ext_fields")
                        && json.get("ext_fields").getAsString().contains("packageName"), "device fp ext_fields");
                    requireTrue(json.has("bbs_device_id")
                        && !json.get("bbs_device_id").getAsString().isBlank(), "device fp bbs_device_id");
                    respond(exchange, "{\"retcode\":0,\"message\":\"OK\",\"data\":{\"device_fp\":\"fp_mock\",\"code\":200,\"msg\":\"ok\"}}");
                }
                default -> respond(exchange, "{\"retcode\":404,\"message\":\"no mock for " + path + "\"}");
            }
        }
        catch (Throwable ex)
        {
            fail(exchange, "mock error: " + ex);
        }
    }

    private static String gachaRecordJson(String id, String uid, String gachaType, String uigfType, String name, String rank)
    {
        String time = java.time.LocalDateTime.of(2025, 1, 1, 10, 0)
            .plusSeconds(Long.parseLong(id))
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        return "{\"id\":\"" + id + "\",\"uid\":\"" + uid + "\",\"gacha_type\":\"" + gachaType
            + "\",\"uigf_gacha_type\":\"" + uigfType + "\",\"item_id\":\"1000" + id
            + "\",\"count\":\"1\",\"time\":\"" + time
            + "\",\"name\":\"" + name + "\",\"item_type\":\"角色\",\"rank_type\":\"" + rank
            + "\",\"lang\":\"zh-cn\"}";
    }

    private static LinkedHashMap<String, String> parseRawQuery(String rawQuery)
    {
        LinkedHashMap<String, String> params = new LinkedHashMap<>();
        if (rawQuery == null)
        {
            return params;
        }

        for (String part : rawQuery.split("&"))
        {
            int equals = part.indexOf('=');
            String key = equals < 0 ? part : part.substring(0, equals);
            String value = equals < 0 ? "" : part.substring(equals + 1);
            params.put(URLDecoder.decode(key, StandardCharsets.UTF_8), URLDecoder.decode(value, StandardCharsets.UTF_8));
        }

        return params;
    }

    private static void verifyGen1(HttpExchange exchange, String salt)
    {
        String[] parts = requireDs(exchange);
        String expected = DataSigner.sign(salt, Long.parseLong(parts[0]), parts[1], "", "", false);
        requireEq(expected, String.join(",", parts), "DS gen1");
    }

    private static void verifyGen2(HttpExchange exchange, String salt, String body, String query, boolean bodyAndQuery)
    {
        String[] parts = requireDs(exchange);
        String canonical = DataSigner.canonicalQuery(query);
        String expected = DataSigner.sign(salt, Long.parseLong(parts[0]), parts[1], body, canonical, bodyAndQuery);
        requireEq(expected, String.join(",", parts), "DS gen2");
    }

    private static String[] requireDs(HttpExchange exchange)
    {
        String ds = header(exchange, "DS");
        requireTrue(ds != null, "missing DS header");
        String[] parts = ds.split(",", 3);
        requireTrue(parts.length == 3, "malformed DS header: " + ds);
        return parts;
    }

    private static String header(HttpExchange exchange, String name)
    {
        return exchange.getRequestHeaders().getFirst(name);
    }

    private static void requireHeader(HttpExchange exchange, String name, String expected)
    {
        requireEq(expected, header(exchange, name), "header " + name);
    }

    private static void requireHeaderContains(HttpExchange exchange, String name, String expectedPart)
    {
        String value = header(exchange, name);
        requireTrue(value != null && value.contains(expectedPart), "header " + name + " should contain " + expectedPart + " but was " + value);
    }

    private static void requireNonBlankHeader(HttpExchange exchange, String name)
    {
        String value = header(exchange, name);
        requireTrue(value != null && !value.isBlank(), "header " + name + " should not be blank");
    }

    private static void requireMethod(HttpExchange exchange, String method)
    {
        requireEq(method, exchange.getRequestMethod(), "HTTP method");
    }

    private static void requireTrue(boolean condition, String message)
    {
        if (!condition)
        {
            throw new AssertionError(message);
        }
    }

    private static void requireEq(Object expected, Object actual, String message)
    {
        if (expected == null ? actual != null : !expected.equals(actual))
        {
            throw new AssertionError(message + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static String bodyString(HttpExchange exchange) throws IOException
    {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static JsonObject bodyJson(HttpExchange exchange) throws IOException
    {
        return Json.parseObject(bodyString(exchange));
    }

    private static void fail(HttpExchange exchange, String message) throws IOException
    {
        String escaped = message.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
        respond(exchange, "{\"retcode\":9999,\"message\":\"" + escaped + "\"}");
    }

    private static void respond(HttpExchange exchange, String json) throws IOException
    {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody())
        {
            out.write(bytes);
        }
    }

    private static void deleteRecursively(Path root) throws IOException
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
                catch (IOException ignored)
                {
                    // ignore
                }
            });
        }
    }
}
