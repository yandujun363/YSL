// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.api;

import java.io.IOException;

/** A miHoYo API returned a non-zero retcode, or an HTTP level failure. */
public final class ApiException extends IOException
{
    public final String action;
    public final int retcode;

    public ApiException(String action, int retcode, String message)
    {
        super(action + "失败（retcode=" + retcode + "）：" + message);
        this.action = action;
        this.retcode = retcode;
    }
}

