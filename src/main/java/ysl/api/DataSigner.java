// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.api;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * DS header signing. Salts and the two generations of the algorithm are adapted from
 * Snap.Hutao.Remastered/Web/Hoyolab/DataSigning (MIT) and the public UIGF Hoyolab.Salt notes.
 */
public final class DataSigner
{
    public static final String SALT_CN_K2 = "24cf11fb14a84f0683e7cadf7c788ba2";
    public static final String SALT_CN_LK2 = "8fb73233f73e200aa1f818b5705d4442";
    public static final String SALT_CN_X4 = "xV8v4Qu54lUKrEYFZkJhB8cuOh9Asafs";
    public static final String SALT_CN_X6 = "t0qEgfub6cvueAPgR5m9aQWWVciEer7v";
    public static final String SALT_OS_X4 = "h4c1d6ywfq5bsbnbhm1bzq7bxzzv6srt";
    public static final String SALT_OS_X6 = "okr4obncj8bw5a65hbnn5oo6ixjc3l9w";
    public static final String SALT_PASSPORT = "JwYDpKvLj6MrMqqYU6jTKF17KNO2PXoS";

    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private DataSigner()
    {
    }

    public static String signGen1(String salt)
    {
        return sign(salt, Instant.now().getEpochSecond(), randomAlphaNumeric(6), "", "", false);
    }

    public static String signGen2(String salt, boolean alphanumericRandom, String body, String query)
    {
        String random = alphanumericRandom ? randomAlphaNumeric(6) : randomNumberString();
        String canonicalQuery = canonicalQuery(query);
        return sign(salt, Instant.now().getEpochSecond(), random,
            body == null ? "" : body, canonicalQuery, true);
    }

    /** Builds {@code t,r,md5} for callers that need a deterministic vector (tests). */
    public static String sign(String salt, long timestamp, String random, String body, String query,
                              boolean includeBodyAndQuery)
    {
        String content = "salt=" + salt + "&t=" + timestamp + "&r=" + random;
        if (includeBodyAndQuery)
        {
            content += "&b=" + (body == null ? "" : body) + "&q=" + (query == null ? "" : query);
        }

        return timestamp + "," + random + "," + md5Hex(content);
    }

    /**
     * Hutao decodes the query string, splits it on '&' and sorts the whole segments. The
     * endpoints that use DS here have ASCII values, so this is stable and matches the client.
     */
    public static String canonicalQuery(String query)
    {
        if (query == null || query.isBlank())
        {
            return "";
        }

        String decoded;
        try
        {
            decoded = URLDecoder.decode(query, StandardCharsets.UTF_8);
        }
        catch (IllegalArgumentException ex)
        {
            decoded = query;
        }

        int question = decoded.indexOf('?');
        if (question >= 0)
        {
            decoded = decoded.substring(question + 1);
        }

        List<String> segments = new ArrayList<>();
        for (String segment : decoded.split("&"))
        {
            if (!segment.isEmpty())
            {
                segments.add(segment);
            }
        }

        Collections.sort(segments);
        return String.join("&", segments);
    }

    public static String md5Hex(String value)
    {
        try
        {
            byte[] digest = MessageDigest.getInstance("MD5").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(digest.length * 2);
            for (byte b : digest)
            {
                builder.append(Character.forDigit((b >>> 4) & 0xF, 16));
                builder.append(Character.forDigit(b & 0xF, 16));
            }

            return builder.toString();
        }
        catch (NoSuchAlgorithmException ex)
        {
            throw new IllegalStateException("MD5 unavailable", ex);
        }
    }

    public static String randomAlphaNumeric(int length)
    {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++)
        {
            builder.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }

        return builder.toString();
    }

    private static String randomNumberString()
    {
        int value = RANDOM.nextInt(100000, 200000);
        return value == 100000 ? "642367" : Integer.toString(value);
    }
}

