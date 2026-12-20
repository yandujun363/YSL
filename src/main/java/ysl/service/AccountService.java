// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.service;

import ysl.api.Cookies;
import ysl.api.DeviceFpApi;
import ysl.api.PassportApi;
import ysl.core.Log;
import ysl.model.Account;
import ysl.model.GameRole;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Turns pasted cookies / QR results into accounts and refreshes CN credentials and roles. */
public final class AccountService
{
    private static final long FINGERPRINT_TTL_MS = 7L * 24L * 60L * 60L * 1000L;

    private AccountService()
    {
    }

    /**
     * Parses a miHoYo app cookie. CN expects stuid/ltuid + mid + stoken; ltoken_v2/cookie_token_v2
     * are optional and will be refreshed from the SToken. Global expects stoken + mid.
     */
    public static Account fromCookie(String cookieText, boolean chinese) throws IOException
    {
        Map<String, String> cookie = Cookies.parse(cookieText);
        if (cookie.isEmpty())
        {
            throw new IOException("Cookie 内容为空");
        }

        Account account = Account.create(chinese);
        if (chinese)
        {
            account.aid = Cookies.first(cookie, "stuid", "ltuid_v2", "ltuid", "account_id_v2", "account_id");
            account.mid = Cookies.first(cookie, "mid", "ltmid_v2", "account_mid_v2");
            account.stoken = Cookies.first(cookie, "stoken");
            account.ltoken = Cookies.first(cookie, "ltoken_v2", "ltoken");
            account.cookieToken = Cookies.first(cookie, "cookie_token_v2", "cookie_token");
            if (account.aid.isBlank() || account.mid.isBlank() || account.stoken.isBlank())
            {
                throw new IOException("国服 Cookie 需要同时包含 stuid（或 ltuid_v2）、mid（或 ltmid_v2）和 stoken；"
                    + "请从米游社 App 登录信息中复制完整 Cookie");
            }

            if (!account.aid.matches("\\d+"))
            {
                throw new IOException("Cookie 中的 stuid 不是数字：" + account.aid);
            }
        }
        else
        {
            account.aid = Cookies.first(cookie, "stuid", "ltuid_v2", "ltuid", "account_id_v2", "account_id");
            account.mid = Cookies.first(cookie, "mid", "ltmid_v2", "account_mid_v2");
            account.stoken = Cookies.first(cookie, "stoken");
            account.ltoken = Cookies.first(cookie, "ltoken", "ltoken_v2");
            account.cookieToken = Cookies.first(cookie, "cookie_token", "cookie_token_v2");
            if (account.mid.isBlank() || account.stoken.isBlank())
            {
                throw new IOException("国际服 Cookie 需要包含 mid（或 ltmid_v2）和 stoken");
            }
        }

        return account;
    }

    public static Account fromQrStatus(PassportApi.QrStatus status) throws IOException
    {
        if (status == null || !status.confirmed())
        {
            throw new IOException("扫码尚未确认");
        }

        Account account = Account.create(true);
        account.aid = status.aid;
        account.mid = status.mid;
        account.stoken = status.stoken;
        account.ltoken = status.ltoken;
        account.cookieToken = status.cookieToken;
        if (account.aid.isBlank() || account.mid.isBlank() || account.stoken.isBlank())
        {
            throw new IOException("扫码结果缺少账号凭据，请刷新二维码重试");
        }

        return account;
    }

    /**
     * Refreshes LToken, cookie_token and the bound Genshin roles for a CN account. All network
     * calls happen before the account is mutated, so a failure leaves the old values intact.
     */
    public static void refreshCnAccount(Account account) throws IOException, InterruptedException
    {
        if (account == null || !account.isCn())
        {
            throw new IOException("目前仅支持刷新国服账户");
        }

        if (!account.launchReady())
        {
            throw new IOException("账户缺少 aid / mid / stoken，无法刷新");
        }

        // Always exchange both tokens when the user explicitly refreshes: this both renews
        // the credentials and verifies that the stored SToken is still valid.
        String ltoken = PassportApi.exchangeCnToken(account, 2);
        String cookieToken = PassportApi.exchangeCnToken(account, 4);
        List<GameRole> roles = PassportApi.fetchCnRoles(account);

        account.ltoken = ltoken;
        account.cookieToken = cookieToken;
        account.roles = new ArrayList<>(roles);
        GameRole primary = account.primaryRole();
        if (primary != null)
        {
            account.applyPrimaryRole(primary);
        }
        else
        {
            account.gameUid = "";
            account.gameRegion = "";
            account.nickname = "";
            account.level = 0;
        }

        ensureDeviceFp(account);
        account.updatedAt = System.currentTimeMillis();
        Log.info("账户刷新成功：aid=" + Account.mask(account.aid) + "，角色数=" + roles.size());
    }

    /**
     * Ensures the derived tokens needed by daily note / sign-in exist. On the CN server these
     * are cheap SToken exchanges; they are only performed when a field is missing.
     */
    public static void ensureCnDerivedTokens(Account account) throws IOException, InterruptedException
    {
        if (account == null || !account.isCn())
        {
            throw new IOException("仅国服账户需要派生令牌");
        }

        if (!account.launchReady())
        {
            throw new IOException("账户缺少 stoken / aid / mid，请重新登录");
        }

        if (account.ltoken == null || account.ltoken.isBlank())
        {
            account.ltoken = PassportApi.exchangeCnToken(account, 2);
        }

        if (account.cookieToken == null || account.cookieToken.isBlank())
        {
            account.cookieToken = PassportApi.exchangeCnToken(account, 4);
        }

        ensureDeviceFp(account);
    }

    /**
     * Ensures the account has a fresh x-rpc-device_fp (7 day TTL, same as Hutao's
     * UserFingerprintService). This is best effort: a failure must not block launch, daily
     * note, sign-in or gacha fetching.
     */
    public static void ensureDeviceFp(Account account) throws InterruptedException
    {
        if (account == null || !account.isCn())
        {
            return;
        }

        long now = System.currentTimeMillis();
        if (account.deviceFp != null && !account.deviceFp.isBlank()
            && account.fingerprintUpdatedAt > 0
            && now - account.fingerprintUpdatedAt < FINGERPRINT_TTL_MS)
        {
            return;
        }

        try
        {
            String fingerprint = DeviceFpApi.fetchFingerprint(
                account.deviceFp == null ? "" : account.deviceFp);
            account.deviceFp = fingerprint;
            account.fingerprintUpdatedAt = now;
            Log.info("已更新设备指纹");
        }
        catch (IOException ex)
        {
            Log.warn("获取设备指纹失败，继续不带指纹请求：" + ex.getClass().getSimpleName());
        }
    }
}
