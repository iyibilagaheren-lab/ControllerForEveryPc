package com.controllerforeverypc;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

public class StoreMetadataClient {
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final Gson gson = new Gson();

    public Classification lookup(InstalledGame game) {
        try {
            if (game.store().equals("Steam")) {
                return steamDetails(game.storeId());
            }
            Classification epicResult = steamSearch(game.title());
            return epicResult;
        } catch (IOException exception) {
            System.err.println("Oyun yayıncısı çevrimiçi bulunamadı (" + game.title() + "): " + exception.getMessage());
        } catch (JsonParseException exception) {
            System.err.println("Oyun mağaza yanıtı çözümlenemedi (" + game.title() + "): " + exception.getMessage());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        return null;
    }

    private Classification steamDetails(String appId) throws IOException, InterruptedException {
        URI uri = URI.create("https://store.steampowered.com/api/appdetails?appids="
                + URLEncoder.encode(appId, StandardCharsets.UTF_8));
        JsonObject response = getJson(uri);
        if (response == null || !response.has(appId) || !response.get(appId).isJsonObject()) return null;
        JsonObject app = response.getAsJsonObject(appId);
        if (!app.has("success") || !app.get("success").isJsonPrimitive()
                || !app.getAsJsonPrimitive("success").isBoolean()
                || !app.get("success").getAsBoolean()
                || !app.has("data") || !app.get("data").isJsonObject()) return null;
        JsonObject data = app.getAsJsonObject("data");
        return fromPublishers(data);
    }

    private Classification steamSearch(String title) throws IOException, InterruptedException {
        URI searchUri = URI.create("https://store.steampowered.com/api/storesearch/?term="
                + URLEncoder.encode(title, StandardCharsets.UTF_8) + "&l=en&cc=US");
        JsonObject search = getJson(searchUri);
        if (search == null || !search.has("items")) return null;
        JsonArray items = search.getAsJsonArray("items");
        String target = normalized(title);
        if (target.isEmpty()) return null;
        for (int i = 0; i < Math.min(items.size(), 8); i++) {
            if (!items.get(i).isJsonObject()) continue;
            JsonObject item = items.get(i).getAsJsonObject();
            if (!item.has("name") || !item.get("name").isJsonPrimitive()
                    || !item.getAsJsonPrimitive("name").isString()
                    || !normalized(item.get("name").getAsString()).equals(target)) continue;
            if (!item.has("id") || !item.get("id").isJsonPrimitive()
                    || !item.getAsJsonPrimitive("id").isNumber()) continue;
            Classification result = steamDetails(item.get("id").getAsString());
            if (result != null) return result;
        }
        return null;
    }

    private JsonObject getJson(URI uri) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(7))
                .header("User-Agent", "JOYController/1.1.0")
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Mağaza API'si HTTP " + response.statusCode());
        }
        return gson.fromJson(response.body(), JsonObject.class);
    }

    static Classification fromPublishers(JsonObject data) {
        if (!data.has("publishers") || !data.get("publishers").isJsonArray()) return null;
        String publisher = data.getAsJsonArray("publishers").asList().stream()
                .filter(element -> element.isJsonPrimitive() && element.getAsJsonPrimitive().isString())
                .map(element -> element.getAsString())
                .filter(name -> !name.isBlank())
                .findFirst().orElse("");
        if (publisher.isBlank()) return null;
        InstalledGame.ConsoleCategory category = GameClassifier.classify("", publisher);
        return category == InstalledGame.ConsoleCategory.OTHER ? null : new Classification(publisher, category);
    }

    private String normalized(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    public record Classification(String publisher, InstalledGame.ConsoleCategory category) {
    }
}
