// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.model;

/** Result of the miHoYo community daily check-in info endpoint. */
public final class SignInfo
{
    public int totalSignDay = 0;
    public String today = "";
    public boolean signed = false;
    public boolean subscribed = false;
    public int signCountMissed = 0;
}

