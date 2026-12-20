// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

/** Shared Gson instance. Gson is thread-safe; callers must not mutate the returned trees. */
public final class Json
{
    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    private Json()
    {
    }

    public static Gson gson()
    {
        return GSON;
    }

    public static String pretty(Object value)
    {
        return GSON.toJson(value);
    }

    public static String compact(Object value)
    {
        return new GsonBuilder().disableHtmlEscaping().create().toJson(value);
    }

    public static JsonObject parseObject(String text) throws JsonSyntaxException
    {
        JsonElement element = JsonParser.parseString(text);
        if (!element.isJsonObject())
        {
            throw new JsonSyntaxException("期望 JSON 对象");
        }

        return element.getAsJsonObject();
    }
}

