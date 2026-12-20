// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.api;

import ysl.model.Account;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/** Cookie parsing and Cookie-header construction for the account's stored tokens. */
public final class Cookies
{
    private Cookies()
    {
    }

    public static Map<String, String> parse(String cookie)
    {
        Map<String, String> values = new LinkedHashMap<>();
        if (cookie == null)
        {
            return values;
        }

        for (String part : cookie.split("[;\\r\\n]+"))
        {
            String trimmed = part.trim();
            if (trimmed.isEmpty())
            {
                continue;
            }

            int equals = trimmed.indexOf('=');
            String key = equals < 0 ? trimmed : trimmed.substring(0, equals).trim();
            String value = equals < 0 ? "" : trimmed.substring(equals + 1).trim();
            if (!key.isEmpty() && !values.containsKey(key))
            {
                values.put(key, value);
            }
        }

        return values;
    }

    public static String first(Map<String, String> values, String... keys)
    {
        for (String key : keys)
        {
            String value = values.get(key);
            if (value != null && !value.isBlank())
            {
                return value.trim();
            }
        }

        return "";
    }

    public static String header(Map<String, String> values)
    {
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, String> entry : values.entrySet())
        {
            if (entry.getKey() == null || entry.getKey().isBlank())
            {
                continue;
            }

            if (!builder.isEmpty())
            {
                builder.append(';');
            }

            builder.append(entry.getKey()).append('=').append(entry.getValue() == null ? "" : entry.getValue());
        }

        return builder.toString();
    }

    private static Map<String, String> sorted(Map<String, String> values)
    {
        return new TreeMap<>(values);
    }

    /**
     * SToken cookie used by getUserGameRolesByStoken / genAuthKey. Hutao's
     * CookieExtension.TryGetSToken keeps stuid, mid and stoken together; the role and
     * authkey endpoints reject a cookie without mid with retcode -100.
     */
    public static String cnSTokenCookie(Account account)
    {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("stoken", account.stoken == null ? "" : account.stoken);
        values.put("stuid", account.aid == null ? "" : account.aid);
        values.put("mid", account.mid == null ? "" : account.mid);
        return header(sorted(values));
    }

    public static String cnLTokenCookie(Account account)
    {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("ltoken_v2", account.ltoken == null ? "" : account.ltoken);
        values.put("ltmid_v2", account.mid == null ? "" : account.mid);
        values.put("ltuid_v2", account.aid == null ? "" : account.aid);
        return header(sorted(values));
    }

    public static String cnCookieTokenCookie(Account account)
    {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("cookie_token_v2", account.cookieToken == null ? "" : account.cookieToken);
        values.put("account_id_v2", account.aid == null ? "" : account.aid);
        values.put("account_mid_v2", account.mid == null ? "" : account.mid);
        return header(sorted(values));
    }

    /** CookieType.Cookie = CookieToken + LToken, matching Hutao's request builder. */
    public static String cnCookieTokenAndLTokenCookie(Account account)
    {
        String cookieToken = cnCookieTokenCookie(account);
        String lToken = cnLTokenCookie(account);
        if (cookieToken.isBlank())
        {
            return lToken;
        }

        if (lToken.isBlank())
        {
            return cookieToken;
        }

        return cookieToken + ";" + lToken;
    }

    public static String osLTokenCookie(Account account)
    {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("ltoken", account.ltoken == null ? "" : account.ltoken);
        values.put("ltuid", account.aid == null ? "" : account.aid);
        return header(sorted(values));
    }
}

