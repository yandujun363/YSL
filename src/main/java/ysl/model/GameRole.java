// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.model;

/** A Genshin game role returned by the miHoYo role binding API. */
public final class GameRole
{
    public String gameBiz = "";
    public String region = "";
    public String gameUid = "";
    public String nickname = "";
    public int level = 0;
    public boolean chosen = false;
    public String regionName = "";

    public String regionLabel()
    {
        if (regionName != null && !regionName.isBlank())
        {
            return regionName;
        }

        return switch (region == null ? "" : region)
        {
            case "cn_gf01" -> "天空岛";
            case "cn_qd01" -> "世界树";
            case "os_usa" -> "America";
            case "os_euro" -> "Europe";
            case "os_asia" -> "Asia";
            case "os_cht" -> "TW/HK/MO";
            default -> region == null ? "" : region;
        };
    }
}

