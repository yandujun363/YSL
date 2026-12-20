// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.model;

/** Subset of the CN real-time notes API that YSL displays. */
public final class DailyNote
{
    public int currentResin = 0;
    public int maxResin = 0;
    public long resinRecoverySeconds = 0L;
    public int finishedTasks = 0;
    public int totalTasks = 0;
    public boolean extraTaskRewardReceived = false;
    public int currentHomeCoin = 0;
    public int maxHomeCoin = 0;
    public long homeCoinRecoverySeconds = 0L;
    public int remainResinDiscountNum = 0;
    public int resinDiscountNumLimit = 0;
    public int currentExpeditionNum = 0;
    public int maxExpeditionNum = 0;
    public int finishedExpeditions = 0;
    public boolean transformerObtained = false;
    public boolean transformerReached = false;
    public long transformerRemainingSeconds = 0L;

    public int usedResinDiscountNum()
    {
        return Math.max(0, resinDiscountNumLimit - remainResinDiscountNum);
    }

    public boolean homeUnlocked()
    {
        return maxHomeCoin > 0;
    }
}

