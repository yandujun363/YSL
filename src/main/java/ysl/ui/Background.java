// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.ui;

import ysl.core.Log;

import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Runs work off the EDT, restores the cursor and dispatches callbacks on the EDT. */
public final class Background
{
    private Background()
    {
    }

    public static <T> SwingWorker<T, Void> run(Component owner, Callable<T> work,
                                               Consumer<T> onSuccess, Consumer<Throwable> onError)
    {
        Cursor previous = owner == null ? null : owner.getCursor();
        if (owner != null)
        {
            owner.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }

        SwingWorker<T, Void> worker = new SwingWorker<>()
        {
            @Override
            protected T doInBackground() throws Exception
            {
                return work.call();
            }

            @Override
            protected void done()
            {
                if (owner != null)
                {
                    owner.setCursor(previous);
                }

                try
                {
                    T result = get();
                    if (onSuccess != null)
                    {
                        onSuccess.accept(result);
                    }
                }
                catch (CancellationException ex)
                {
                    if (onError != null)
                    {
                        onError.accept(new IOException("操作已取消"));
                    }
                }
                catch (InterruptedException ex)
                {
                    Thread.currentThread().interrupt();
                }
                catch (ExecutionException ex)
                {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    Log.error("后台任务失败：" + cause.getClass().getSimpleName(), cause);
                    if (onError != null)
                    {
                        onError.accept(cause);
                    }
                }
            }
        };
        worker.execute();
        return worker;
    }
}

