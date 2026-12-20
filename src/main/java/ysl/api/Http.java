// Copyright (c) 2026 yandujun363
// SPDX-License-Identifier: GPL-3.0-only

package ysl.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Shared HTTP plumbing. Error messages never include request URLs or credentials. */
public final class Http
{
    private static final HttpClient CLIENT = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(15))
        .followRedirects(HttpClient.Redirect.NEVER)
        .build();

    private Http()
    {
    }

    public static HttpRequest.Builder builder(String url)
    {
        return HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(30));
    }

    public static HttpResponse<String> send(HttpRequest request, String action) throws IOException, InterruptedException
    {
        HttpResponse<String> response;
        try
        {
            response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        }
        catch (IOException ex)
        {
            throw new IOException(action + "网络请求失败：" + ex.getMessage(), ex);
        }

        if (response.statusCode() < 200 || response.statusCode() >= 300)
        {
            throw new ApiException(action, -1, "HTTP " + response.statusCode() + "：" + JsonValues.abbreviate(response.body()));
        }

        return response;
    }

    public static JsonObject sendJson(HttpRequest request, String action) throws IOException, InterruptedException
    {
        HttpResponse<String> response = send(request, action);
        String body = response.body() == null ? "" : response.body();
        JsonObject root;
        try
        {
            JsonElement element = JsonParser.parseString(body);
            if (!element.isJsonObject())
            {
                throw new IOException(action + "响应不是 JSON 对象：" + JsonValues.abbreviate(body));
            }

            root = element.getAsJsonObject();
        }
        catch (JsonParseException | IllegalStateException ex)
        {
            throw new IOException(action + "响应解析失败：" + JsonValues.abbreviate(body), ex);
        }

        int retcode = JsonValues.integer(root, "retcode", 0);
        if (retcode != 0)
        {
            String message = JsonValues.str(root, "message");
            if (message.isBlank())
            {
                message = JsonValues.str(root, "msg");
            }

            throw new ApiException(action, retcode, message.isBlank() ? "未知错误" : message);
        }

        return root;
    }

    public static JsonObject dataObject(JsonObject root, String action) throws IOException
    {
        JsonObject data = JsonValues.object(root, "data");
        if (data == null)
        {
            throw new IOException(action + "响应中缺少 data 对象");
        }

        return data;
    }
}

