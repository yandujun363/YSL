// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.api;

/**
 * Endpoint roots adapted from Snap.Hutao.Remastered's Web/Endpoint/Hoyolab/ApiEndpoints.csv.
 * System properties allow the self tests to point the client at a local mock server.
 */
public final class Endpoints
{
    private Endpoints()
    {
    }

    private static String prop(String key, String fallback)
    {
        String value = System.getProperty(key);
        return value == null || value.isBlank() ? fallback : value.replaceAll("/+$", "");
    }

    public static String cnPassport()
    {
        return prop("ysl.api.cn.passport", "https://passport-api.mihoyo.com");
    }

    public static String osPassport()
    {
        return prop("ysl.api.os.passport", "https://sg-public-api.hoyoverse.com");
    }

    public static String cnGacha()
    {
        return prop("ysl.api.cn.gacha", "https://public-operation-hk4e.mihoyo.com");
    }

    public static String osGacha()
    {
        return prop("ysl.api.os.gacha", "https://public-operation-hk4e-sg.hoyoverse.com");
    }

    public static String cnBinding()
    {
        return prop("ysl.api.cn.binding", "https://api-takumi.miyoushe.com");
    }

    public static String cnRecord()
    {
        return prop("ysl.api.cn.record", "https://api-takumi-record.mihoyo.com");
    }

    public static String cnSign()
    {
        return prop("ysl.api.cn.sign", "https://api-takumi.mihoyo.com");
    }

    public static String cnQrCreate()
    {
        return cnPassport() + "/account/ma-cn-passport/app/createQRLogin";
    }

    public static String cnQrQuery()
    {
        return cnPassport() + "/account/ma-cn-passport/app/queryQRLoginStatus";
    }

    public static String cnTokenExchange()
    {
        return cnPassport() + "/account/ma-cn-session/app/exchange";
    }

    public static String cnAuthTicket()
    {
        return cnPassport() + "/account/ma-cn-verifier/app/createAuthTicketByGameBiz";
    }

    public static String osAuthTicket()
    {
        return osPassport() + "/account/ma-verifier/api/createAuthTicketBySToken";
    }

    public static String cnRoleList()
    {
        return cnBinding() + "/binding/api/getUserGameRolesByStoken";
    }

    /** Public device fingerprint service, mirroring Hutao's DeviceFpClient. */
    public static String cnDeviceFp()
    {
        return prop("ysl.api.cn.publicData", "https://public-data-api.mihoyo.com")
            + "/device-fp/api/getFp";
    }

    /** The SToken-based gacha authkey lives on api-takumi.mihoyo.com (not miyoushe). */
    public static String cnGenGachaAuthKey()
    {
        return cnSign() + "/binding/api/genAuthKey";
    }

    public static String cnDailyNote()
    {
        return cnRecord() + "/game_record/app/genshin/api/dailyNote";
    }

    public static String cnSignInfo()
    {
        return cnSign() + "/event/luna/info";
    }

    public static String cnSignAction()
    {
        return cnSign() + "/event/luna/sign";
    }

    public static String gachaLog(boolean oversea)
    {
        return (oversea ? osGacha() : cnGacha()) + "/gacha_info/api/getGachaLog";
    }
}
