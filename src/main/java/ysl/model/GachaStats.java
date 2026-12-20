// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.model;

import java.util.ArrayList;
import java.util.List;

/** Derived statistics. Pool stastics follow UIGF's pity rules (301/400 share one counter). */
public final class GachaStats
{
    public String uid = "";
    public int totalPulls = 0;
    public int fiveStarCount = 0;
    public int fourStarCount = 0;
    public int threeStarCount = 0;
    public double averageFiveStarPity = 0;
    public int maxCurrentPity = 0;
    public List<PoolStats> pools = new ArrayList<>();
    public List<FiveStarEvent> fiveStars = new ArrayList<>();

    public PoolStats pool(String type)
    {
        for (PoolStats pool : pools)
        {
            if (pool.type.equals(type))
            {
                return pool;
            }
        }

        return null;
    }

    public static final class PoolStats
    {
        public String type = "";
        public String name = "";
        public int totalPulls = 0;
        public int fiveStarCount = 0;
        public int fourStarCount = 0;
        public int threeStarCount = 0;
        public int currentPity = 0;
        public int maxPity = 0;
        public double averageFiveStarPity = 0;
        public List<Integer> fiveStarCosts = new ArrayList<>();
    }

    public static final class FiveStarEvent
    {
        public String time = "";
        public String name = "";
        public String type = "";
        public String banner = "";
        public int cost = 0;

        public FiveStarEvent(String time, String name, String type, String banner, int cost)
        {
            this.time = time;
            this.name = name;
            this.type = type;
            this.banner = banner;
            this.cost = cost;
        }
    }
}

