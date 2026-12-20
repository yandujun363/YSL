// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.model;

/**
 * One normalized wish record. Field names deliberately mirror UIGF (v2.2/v3/v4) and the
 * official gacha log API so imports, exports and API pages can share the same object.
 */
public final class GachaRecord
{
    public String id = "";
    public String uid = "";
    public String gachaType = "";
    public String uigfGachaType = "";
    public String itemId = "";
    public String name = "";
    public String itemType = "";
    public String rankType = "";
    public String time = "";
    public String count = "1";
    public String lang = "";

    public String canonicalType()
    {
        String value = uigfGachaType == null ? "" : uigfGachaType.trim();
        if (value.isBlank())
        {
            value = gachaType == null ? "" : gachaType.trim();
        }

        if ("400".equals(value))
        {
            return "301";
        }

        return value;
    }

    public int countValue()
    {
        try
        {
            int parsed = Integer.parseInt(count == null ? "" : count.trim());
            return parsed <= 0 ? 1 : parsed;
        }
        catch (NumberFormatException ex)
        {
            return 1;
        }
    }

    public boolean isFiveStar()
    {
        return "5".equals(rankType);
    }

    public String key()
    {
        if (id != null && !id.isBlank())
        {
            return id.trim();
        }

        return time + "|" + name + "|" + itemId + "|" + gachaType;
    }

    public static String bannerName(String type)
    {
        String value = type == null ? "" : type.trim();
        return switch (value)
        {
            case "100" -> "新手祈愿";
            case "200" -> "常驻祈愿";
            case "301", "400" -> "角色活动祈愿";
            case "302" -> "武器活动祈愿";
            case "500" -> "集录祈愿";
            default -> "未知卡池";
        };
    }
}

