// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.service;

import com.google.gson.JsonParseException;
import ysl.core.AppPaths;
import ysl.core.Crypto;
import ysl.core.FileOps;
import ysl.core.Json;
import ysl.core.Log;
import ysl.model.Account;
import ysl.model.GameRole;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Loads and saves accounts. Without a password the store is {@code .ysl/accounts.json}; with a
 * password it is {@code .ysl/accounts.enc} (AES-256-GCM, key derived by PBKDF2-HMAC-SHA256).
 * Only one of the two files is kept at a time. There is no password recovery.
 */
public final class AccountStore
{
    private static final class AccountFile
    {
        int version = 1;
        List<Account> accounts = new ArrayList<>();
    }

    private final AppPaths paths;
    private final List<Account> accounts = new ArrayList<>();
    private boolean encrypted;
    private SecretKey key;
    private byte[] salt;
    private int iterations;

    public AccountStore(AppPaths paths)
    {
        this.paths = paths;
    }

    public synchronized boolean hasEncryptedFile()
    {
        return Files.isRegularFile(paths.accountsEncrypted());
    }

    public synchronized boolean hasPlainFile()
    {
        return Files.isRegularFile(paths.accountsPlain());
    }

    public synchronized boolean isEncrypted()
    {
        return encrypted;
    }

    public synchronized boolean isUnlocked()
    {
        return !hasEncryptedFile() || (encrypted && key != null);
    }

    /** Load the plain JSON store. Call only when no encrypted file exists (or after unlock). */
    public synchronized void loadPlain() throws IOException
    {
        accounts.clear();
        encrypted = false;
        key = null;
        salt = null;
        iterations = 0;

        if (hasEncryptedFile())
        {
            throw new IOException("存在加密账户文件，需要先解锁");
        }

        if (!hasPlainFile())
        {
            return;
        }

        try
        {
            String text = FileOps.readString(paths.accountsPlain());
            List<Account> loaded = parseAccounts(text);
            accounts.addAll(loaded);
            Log.info("已加载 " + accounts.size() + " 个本地账户（未加密）");
        }
        catch (JsonParseException ex)
        {
            throw new IOException("账户文件无法解析：" + ex.getMessage(), ex);
        }
    }

    /** Decrypt {@code accounts.enc} with the supplied password. On failure no state is changed. */
    public synchronized void unlock(char[] password) throws IOException, Crypto.CryptoException
    {
        byte[] data = Files.readAllBytes(paths.accountsEncrypted());
        Crypto.Header header = Crypto.readHeader(data);
        SecretKey derived = Crypto.deriveKey(password, header.salt, header.iterations);
        byte[] plain = Crypto.decrypt(data, derived);
        String text = new String(plain, StandardCharsets.UTF_8);

        List<Account> loaded;
        try
        {
            loaded = parseAccounts(text);
        }
        catch (JsonParseException ex)
        {
            throw new IOException("账户文件内容已损坏", ex);
        }

        accounts.clear();
        accounts.addAll(loaded);
        encrypted = true;
        key = derived;
        salt = header.salt;
        iterations = header.iterations;
        Log.info("已解锁加密账户文件，共 " + accounts.size() + " 个账户");
    }

    public synchronized void save() throws IOException, Crypto.CryptoException
    {
        paths.ensureDirectories();
        AccountFile container = new AccountFile();
        container.accounts = new ArrayList<>(accounts);
        String json = Json.pretty(container);

        if (encrypted)
        {
            if (key == null || salt == null)
            {
                throw new IOException("账户文件尚未解锁");
            }

            byte[] encryptedBytes = Crypto.encrypt(json.getBytes(StandardCharsets.UTF_8), key, salt, iterations);
            // Write the encrypted copy first, then remove the plaintext copy.
            FileOps.writeBytesAtomic(paths.accountsEncrypted(), encryptedBytes, true);
            Files.deleteIfExists(paths.accountsPlain());
        }
        else
        {
            FileOps.writeStringAtomic(paths.accountsPlain(), json, true);
            Files.deleteIfExists(paths.accountsEncrypted());
        }
    }

    public synchronized void enableEncryption(char[] password) throws IOException, Crypto.CryptoException
    {
        if (password == null || password.length == 0)
        {
            throw new Crypto.CryptoException("密码不能为空");
        }

        byte[] newSalt = Crypto.randomSalt();
        SecretKey newKey = Crypto.deriveKey(password, newSalt, Crypto.DEFAULT_ITERATIONS);
        boolean previousEncrypted = encrypted;
        SecretKey previousKey = key;
        byte[] previousSalt = salt;
        int previousIterations = iterations;

        encrypted = true;
        key = newKey;
        salt = newSalt;
        iterations = Crypto.DEFAULT_ITERATIONS;
        try
        {
            save();
        }
        catch (IOException | Crypto.CryptoException ex)
        {
            encrypted = previousEncrypted;
            key = previousKey;
            salt = previousSalt;
            iterations = previousIterations;
            throw ex;
        }
    }

    public synchronized void changePassword(char[] newPassword) throws IOException, Crypto.CryptoException
    {
        if (!encrypted || key == null)
        {
            throw new IOException("账户文件当前没有启用密码保护");
        }

        enableEncryption(newPassword);
    }

    public synchronized void disableEncryption() throws IOException, Crypto.CryptoException
    {
        if (!encrypted)
        {
            return;
        }

        SecretKey previousKey = key;
        byte[] previousSalt = salt;
        int previousIterations = iterations;
        encrypted = false;
        key = null;
        salt = null;
        iterations = 0;
        try
        {
            save();
        }
        catch (IOException | Crypto.CryptoException ex)
        {
            encrypted = true;
            key = previousKey;
            salt = previousSalt;
            iterations = previousIterations;
            throw ex;
        }
    }

    public synchronized List<Account> accounts()
    {
        return new ArrayList<>(accounts);
    }

    public synchronized int size()
    {
        return accounts.size();
    }

    public synchronized Account findById(String id)
    {
        if (id == null)
        {
            return null;
        }

        for (Account account : accounts)
        {
            if (id.equals(account.id))
            {
                return account;
            }
        }

        return null;
    }

    public synchronized void put(Account account)
    {
        if (account.id == null || account.id.isBlank())
        {
            account.id = UUID.randomUUID().toString();
        }

        for (int i = 0; i < accounts.size(); i++)
        {
            if (account.id.equals(accounts.get(i).id))
            {
                accounts.set(i, account);
                return;
            }
        }

        accounts.add(account);
    }

    public synchronized boolean remove(String id)
    {
        return accounts.removeIf(account -> account.id.equals(id));
    }

    private static List<Account> parseAccounts(String text)
    {
        Account[] legacyArray = null;
        List<Account> result = new ArrayList<>();
        if (text.trim().startsWith("["))
        {
            legacyArray = Json.gson().fromJson(text, Account[].class);
            if (legacyArray != null)
            {
                for (Account account : legacyArray)
                {
                    if (account != null)
                    {
                        result.add(account);
                    }
                }
            }
        }
        else
        {
            AccountFile file = Json.gson().fromJson(text, AccountFile.class);
            if (file != null && file.accounts != null)
            {
                for (Account account : file.accounts)
                {
                    if (account != null)
                    {
                        result.add(account);
                    }
                }
            }
        }

        for (Account account : result)
        {
            normalize(account);
        }

        return result;
    }

    private static void normalize(Account account)
    {
        if (account.id == null || account.id.isBlank())
        {
            account.id = UUID.randomUUID().toString();
        }

        if (account.region == null || account.region.isBlank())
        {
            account.region = Account.REGION_CN;
        }

        if (account.roles == null)
        {
            account.roles = new ArrayList<>();
        }

        for (GameRole role : account.roles)
        {
            if (role.gameBiz == null)
            {
                role.gameBiz = "";
            }

            if (role.region == null)
            {
                role.region = "";
            }

            if (role.gameUid == null)
            {
                role.gameUid = "";
            }

            if (role.nickname == null)
            {
                role.nickname = "";
            }

            if (role.regionName == null)
            {
                role.regionName = "";
            }
        }

        account.aid = nullToEmpty(account.aid);
        account.mid = nullToEmpty(account.mid);
        account.stoken = nullToEmpty(account.stoken);
        account.ltoken = nullToEmpty(account.ltoken);
        account.cookieToken = nullToEmpty(account.cookieToken);
        account.deviceFp = nullToEmpty(account.deviceFp);
        account.gameUid = nullToEmpty(account.gameUid);
        account.gameRegion = nullToEmpty(account.gameRegion);
        account.nickname = nullToEmpty(account.nickname);
        account.label = nullToEmpty(account.label);
    }

    private static String nullToEmpty(String value)
    {
        return value == null ? "" : value;
    }
}
