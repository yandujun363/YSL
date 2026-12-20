// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Null tolerant helpers for the loosely typed miHoYo JSON responses. */
public final class JsonValues
{
    private JsonValues()
    {
    }

    public static String str(JsonObject object, String key)
    {
        if (object == null)
        {
            return "";
        }

        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull())
        {
            return "";
        }

        try
        {
            return element.isJsonPrimitive() ? element.getAsString() : "";
        }
        catch (RuntimeException ex)
        {
            return "";
        }
    }

    public static int integer(JsonObject object, String key, int fallback)
    {
        if (object == null)
        {
            return fallback;
        }

        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull())
        {
            return fallback;
        }

        try
        {
            return element.getAsInt();
        }
        catch (RuntimeException ex)
        {
            try
            {
                return Integer.parseInt(element.getAsString().trim());
            }
            catch (RuntimeException ignored)
            {
                return fallback;
            }
        }
    }

    public static long longValue(JsonObject object, String key, long fallback)
    {
        if (object == null)
        {
            return fallback;
        }

        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull())
        {
            return fallback;
        }

        try
        {
            return element.getAsLong();
        }
        catch (RuntimeException ex)
        {
            try
            {
                return Long.parseLong(element.getAsString().trim());
            }
            catch (RuntimeException ignored)
            {
                return fallback;
            }
        }
    }

    public static boolean bool(JsonObject object, String key)
    {
        if (object == null)
        {
            return false;
        }

        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull())
        {
            return false;
        }

        try
        {
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean())
            {
                return element.getAsBoolean();
            }

            String value = element.getAsString().trim();
            return "true".equalsIgnoreCase(value) || "1".equals(value);
        }
        catch (RuntimeException ex)
        {
            return false;
        }
    }

    public static JsonObject object(JsonObject object, String key)
    {
        if (object == null)
        {
            return null;
        }

        JsonElement element = object.get(key);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    public static JsonArray array(JsonObject object, String key)
    {
        if (object == null)
        {
            return null;
        }

        JsonElement element = object.get(key);
        return element != null && element.isJsonArray() ? element.getAsJsonArray() : null;
    }

    public static String abbreviate(String value)
    {
        if (value == null)
        {
            return "";
        }

        String compact = value.replaceAll("\\s+", " ").trim();
        return compact.length() <= 300 ? compact : compact.substring(0, 300) + "…";
    }
}

