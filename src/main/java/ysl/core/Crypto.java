// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.core;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

/**
 * Password based encryption for the local account file.
 *
 * <p>Format: {@code "YSLV" | version(1) | iterations(4) | salt(16) | nonce(12) | AES-256-GCM
 * ciphertext+tag}. The header is authenticated as AAD. PBKDF2-HMAC-SHA256 derives the key.
 * This protects a copied file from casual reading; it cannot protect against malware or a
 * keylogger running on the same machine.
 */
public final class Crypto
{
    private static final byte[] MAGIC = "YSLV".getBytes(StandardCharsets.US_ASCII);
    private static final byte FORMAT_VERSION = 1;
    private static final int SALT_LENGTH = 16;
    private static final int NONCE_LENGTH = 12;
    private static final int TAG_BITS = 128;
    private static final int HEADER_LENGTH = MAGIC.length + 1 + 4 + SALT_LENGTH;
    public static final int DEFAULT_ITERATIONS = 210_000;

    private static final SecureRandom RANDOM = new SecureRandom();

    private Crypto()
    {
    }

    public static final class CryptoException extends Exception
    {
        public CryptoException(String message)
        {
            super(message);
        }

        public CryptoException(String message, Throwable cause)
        {
            super(message, cause);
        }
    }

    public static final class Header
    {
        public final int iterations;
        public final byte[] salt;

        private Header(int iterations, byte[] salt)
        {
            this.iterations = iterations;
            this.salt = salt;
        }
    }

    public static SecretKey deriveKey(char[] password, byte[] salt, int iterations) throws CryptoException
    {
        if (password == null || password.length == 0)
        {
            throw new CryptoException("密码不能为空");
        }

        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, 256);
        try
        {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] encoded = factory.generateSecret(spec).getEncoded();
            try
            {
                return new SecretKeySpec(encoded, "AES");
            }
            finally
            {
                Arrays.fill(encoded, (byte) 0);
            }
        }
        catch (GeneralSecurityException ex)
        {
            throw new CryptoException("当前 Java 运行环境不支持账户加密算法", ex);
        }
        finally
        {
            spec.clearPassword();
        }
    }

    public static byte[] randomSalt()
    {
        byte[] salt = new byte[SALT_LENGTH];
        RANDOM.nextBytes(salt);
        return salt;
    }

    public static Header readHeader(byte[] data) throws CryptoException
    {
        if (data == null || data.length < HEADER_LENGTH + NONCE_LENGTH + TAG_BITS / 8)
        {
            throw new CryptoException("账户文件长度无效");
        }

        for (int i = 0; i < MAGIC.length; i++)
        {
            if (data[i] != MAGIC[i])
            {
                throw new CryptoException("不是 YSL 加密账户文件");
            }
        }

        if (data[MAGIC.length] != FORMAT_VERSION)
        {
            throw new CryptoException("不支持的账户文件版本");
        }

        int iterations = ByteBuffer.wrap(data, MAGIC.length + 1, 4).getInt();
        if (iterations < 10_000 || iterations > 10_000_000)
        {
            throw new CryptoException("账户文件中的 KDF 参数无效");
        }

        byte[] salt = Arrays.copyOfRange(data, MAGIC.length + 5, MAGIC.length + 5 + SALT_LENGTH);
        return new Header(iterations, salt);
    }

    public static byte[] encrypt(byte[] plain, SecretKey key, byte[] salt, int iterations) throws CryptoException
    {
        byte[] nonce = new byte[NONCE_LENGTH];
        RANDOM.nextBytes(nonce);

        byte[] header = buildHeader(iterations, salt);
        try
        {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
            cipher.updateAAD(header);
            byte[] encrypted = cipher.doFinal(plain);

            ByteBuffer output = ByteBuffer.allocate(header.length + nonce.length + encrypted.length);
            output.put(header).put(nonce).put(encrypted);
            return output.array();
        }
        catch (GeneralSecurityException ex)
        {
            throw new CryptoException("账户加密失败", ex);
        }
    }

    public static byte[] decrypt(byte[] data, SecretKey key) throws CryptoException
    {
        Header header = readHeader(data);
        byte[] headerBytes = Arrays.copyOfRange(data, 0, HEADER_LENGTH);
        byte[] nonce = Arrays.copyOfRange(data, HEADER_LENGTH, HEADER_LENGTH + NONCE_LENGTH);
        byte[] encrypted = Arrays.copyOfRange(data, HEADER_LENGTH + NONCE_LENGTH, data.length);

        try
        {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
            cipher.updateAAD(headerBytes);
            return cipher.doFinal(encrypted);
        }
        catch (AEADBadTagException ex)
        {
            throw new CryptoException("密码错误，或账户文件已损坏", ex);
        }
        catch (GeneralSecurityException ex)
        {
            throw new CryptoException("账户解密失败", ex);
        }
    }

    private static byte[] buildHeader(int iterations, byte[] salt)
    {
        ByteBuffer buffer = ByteBuffer.allocate(HEADER_LENGTH);
        buffer.put(MAGIC);
        buffer.put(FORMAT_VERSION);
        buffer.putInt(iterations);
        buffer.put(salt);
        return buffer.array();
    }
}

