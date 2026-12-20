// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * One launcher account. The same object holds the miHoYo Passport credentials (aid/mid/stoken,
 * plus derived ltoken/cookieToken on the CN server) and the optional primary Genshin role.
 */
public final class Account
{
    public static final String REGION_CN = "CN";
    public static final String REGION_GLOBAL = "GLOBAL";

    public String id = "";
    public String label = "";
    public String region = REGION_CN;
    public String aid = "";
    public String mid = "";
    public String stoken = "";
    public String ltoken = "";
    public String cookieToken = "";
    /** x-rpc-device_fp value fetched from the public device-fp service. */
    public String deviceFp = "";
    public long fingerprintUpdatedAt = 0L;

    public String gameUid = "";
    public String gameRegion = "";
    public String nickname = "";
    public int level = 0;
    public List<GameRole> roles = new ArrayList<>();
    public long updatedAt = 0L;

    public static Account create(boolean chinese)
    {
        Account account = new Account();
        account.id = UUID.randomUUID().toString();
        account.region = chinese ? REGION_CN : REGION_GLOBAL;
        return account;
    }

    public boolean isCn()
    {
        return !REGION_GLOBAL.equalsIgnoreCase(region);
    }

    public String regionLabel()
    {
        return isCn() ? "国服官服" : "国际服";
    }

    public GameRole primaryRole()
    {
        if (roles == null || roles.isEmpty())
        {
            return null;
        }

        for (GameRole role : roles)
        {
            if (role != null && role.chosen && role.gameUid != null && !role.gameUid.isBlank())
            {
                return role;
            }
        }

        for (GameRole role : roles)
        {
            if (role != null && role.gameUid != null && !role.gameUid.isBlank())
            {
                return role;
            }
        }

        return null;
    }

    public void applyPrimaryRole(GameRole role)
    {
        if (role == null)
        {
            return;
        }

        gameUid = blankToEmpty(role.gameUid);
        gameRegion = blankToEmpty(role.region);
        nickname = blankToEmpty(role.nickname);
        level = role.level;
    }

    public String effectiveGameUid()
    {
        if (gameUid != null && !gameUid.isBlank())
        {
            return gameUid;
        }

        GameRole role = primaryRole();
        if (role != null)
        {
            return blankToEmpty(role.gameUid);
        }

        return "";
    }

    public String effectiveGameRegion()
    {
        if (gameRegion != null && !gameRegion.isBlank())
        {
            return gameRegion;
        }

        GameRole role = primaryRole();
        if (role != null && role.region != null && !role.region.isBlank())
        {
            return role.region;
        }

        return inferRegionFromUid(effectiveGameUid());
    }

    public String displayName()
    {
        if (label != null && !label.isBlank())
        {
            return label.trim();
        }

        if (nickname != null && !nickname.isBlank())
        {
            return nickname;
        }

        GameRole role = primaryRole();
        if (role != null && role.nickname != null && !role.nickname.isBlank())
        {
            return role.nickname;
        }

        return isCn() ? "米游社账号" : "HoYoLAB 账号";
    }

    public String displayUid()
    {
        String uid = effectiveGameUid();
        if (!uid.isBlank())
        {
            return "UID " + uid;
        }

        if (aid != null && !aid.isBlank())
        {
            return "账号 " + mask(aid);
        }

        return isCn() ? "未登录角色" : "未绑定角色";
    }

    public boolean launchReady()
    {
        if (blankToEmpty(stoken).isBlank() || blankToEmpty(mid).isBlank())
        {
            return false;
        }

        return !isCn() || !blankToEmpty(aid).isBlank();
    }

    public String initial()
    {
        String name = displayName();
        if (name == null || name.isEmpty())
        {
            return "?";
        }

        return name.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    public static String inferRegionFromUid(String uid)
    {
        if (uid == null || uid.length() < 9)
        {
            return "cn_gf01";
        }

        char regionDigit = uid.charAt(uid.length() - 9);
        return switch (regionDigit)
        {
            case '6' -> "os_usa";
            case '7' -> "os_euro";
            case '8' -> "os_asia";
            case '9' -> "os_cht";
            case '5' -> "cn_qd01";
            default -> "cn_gf01";
        };
    }

    public static boolean looksOverseaUid(String uid)
    {
        if (uid == null || uid.length() < 9)
        {
            return false;
        }

        char digit = uid.charAt(uid.length() - 9);
        return digit >= '6' && digit <= '9';
    }

    public static String mask(String value)
    {
        if (value == null || value.isBlank())
        {
            return "";
        }

        String trimmed = value.trim();
        if (trimmed.length() <= 4)
        {
            return "••••";
        }

        return trimmed.substring(0, 2) + "••••" + trimmed.substring(trimmed.length() - 2);
    }

    private static String blankToEmpty(String value)
    {
        return value == null ? "" : value;
    }
}
