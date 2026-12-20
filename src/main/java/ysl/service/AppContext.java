// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.service;

import ysl.core.AppConfig;
import ysl.core.AppPaths;
import ysl.core.Crypto;
import ysl.core.Log;
import ysl.model.Account;

import javax.swing.SwingUtilities;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Shared application state and change notification for the UI pages. */
public final class AppContext
{
    private final AppPaths paths;
    private final AppConfig config;
    private final AccountStore accountStore;
    private final GachaRepository gachaRepository;
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    public AppContext(AppPaths paths, AppConfig config, AccountStore accountStore, GachaRepository gachaRepository)
    {
        this.paths = paths;
        this.config = config;
        this.accountStore = accountStore;
        this.gachaRepository = gachaRepository;
        ensureSelection();
    }

    public AppPaths paths()
    {
        return paths;
    }

    public AppConfig config()
    {
        return config;
    }

    public AccountStore accounts()
    {
        return accountStore;
    }

    public GachaRepository gacha()
    {
        return gachaRepository;
    }

    public Account selectedAccount()
    {
        Account selected = accountStore.findById(config.selectedAccountId);
        if (selected == null)
        {
            List<Account> all = accountStore.accounts();
            return all.isEmpty() ? null : all.get(0);
        }

        return selected;
    }

    public boolean selectAccount(String id)
    {
        if (id != null && !id.isBlank() && accountStore.findById(id) == null)
        {
            return false;
        }

        config.selectedAccountId = id == null ? "" : id;
        try
        {
            config.save(paths.configFile());
        }
        catch (IOException ex)
        {
            Log.error("保存当前账户失败", ex);
        }

        notifyChanged();
        return true;
    }

    public void ensureSelection()
    {
        if (config.selectedAccountId != null && !config.selectedAccountId.isBlank()
            && accountStore.findById(config.selectedAccountId) != null)
        {
            return;
        }

        List<Account> all = accountStore.accounts();
        config.selectedAccountId = all.isEmpty() ? "" : all.get(0).id;
    }

    public void saveConfig()
    {
        try
        {
            config.save(paths.configFile());
        }
        catch (IOException ex)
        {
            Log.error("保存启动器设置失败", ex);
        }
    }

    public boolean saveAccounts()
    {
        try
        {
            accountStore.save();
            return true;
        }
        catch (IOException | Crypto.CryptoException ex)
        {
            Log.error("保存账户失败", ex);
            return false;
        }
    }

    public void addListener(Runnable listener)
    {
        if (listener != null)
        {
            listeners.add(listener);
        }
    }

    public void notifyChanged()
    {
        Runnable dispatch = () ->
        {
            for (Runnable listener : new ArrayList<>(listeners))
            {
                try
                {
                    listener.run();
                }
                catch (RuntimeException ex)
                {
                    Log.error("界面刷新出错", ex);
                }
            }
        };

        if (SwingUtilities.isEventDispatchThread())
        {
            dispatch.run();
        }
        else
        {
            SwingUtilities.invokeLater(dispatch);
        }
    }
}

