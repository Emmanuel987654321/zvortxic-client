package com.zvortxic.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.zvortxic.client.ZVortxicClientMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SkinFetcher {
    private static final Map<String, SkinEntry> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> IN_FLIGHT = new ConcurrentHashMap<>();

    private SkinFetcher() {
    }

    public static SkinEntry get(String username, UUID fallbackUuid) {
        String key = (username == null || username.isBlank()) ? "unknown" : username.trim().toLowerCase();
        SkinEntry cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        if (IN_FLIGHT.putIfAbsent(key, Boolean.TRUE) == null) {
            final String targetName = (username == null || username.isBlank()) ? "" : username.trim();
            if (!targetName.isEmpty()) {
                Thread t = new Thread(() -> fetchAsync(key, targetName), "ZVortxic-SkinFetcher-" + targetName);
                t.setDaemon(true);
                t.start();
            }
        }
        Identifier defaultTex = DefaultPlayerSkin.get(fallbackUuid).body().texturePath();
        return new SkinEntry(defaultTex, false, 64, 64);
    }

    private static void fetchAsync(String key, String username) {
        try {
            String encoded = URLEncoder.encode(username, StandardCharsets.UTF_8);
            String profileJson = httpGetString("https://api.mojang.com/users/profiles/minecraft/" + encoded);
            if (profileJson == null || profileJson.isBlank()) {
                return;
            }
            JsonObject profile = JsonParser.parseString(profileJson).getAsJsonObject();
            if (!profile.has("id")) {
                return;
            }
            String uuidNoDash = profile.get("id").getAsString();

            String sessionJson = httpGetString("https://sessionserver.mojang.com/session/minecraft/profile/" + uuidNoDash);
            if (sessionJson == null || sessionJson.isBlank()) {
                return;
            }
            JsonObject session = JsonParser.parseString(sessionJson).getAsJsonObject();
            if (!session.has("properties")) {
                return;
            }

            String skinUrl = null;
            boolean slim = false;

            JsonArray props = session.getAsJsonArray("properties");
            for (JsonElement el : props) {
                JsonObject prop = el.getAsJsonObject();
                if ("textures".equals(prop.get("name").getAsString()) && prop.has("value")) {
                    String decoded = new String(Base64.getDecoder().decode(prop.get("value").getAsString()), StandardCharsets.UTF_8);
                    JsonObject texRoot = JsonParser.parseString(decoded).getAsJsonObject();
                    if (texRoot.has("textures")) {
                        JsonObject textures = texRoot.getAsJsonObject("textures");
                        if (textures.has("SKIN")) {
                            JsonObject skinObj = textures.getAsJsonObject("SKIN");
                            if (skinObj.has("url")) {
                                skinUrl = skinObj.get("url").getAsString();
                            }
                            if (skinObj.has("metadata")) {
                                JsonObject meta = skinObj.getAsJsonObject("metadata");
                                if (meta.has("model") && "slim".equalsIgnoreCase(meta.get("model").getAsString())) {
                                    slim = true;
                                }
                            }
                        }
                    }
                    break;
                }
            }

            if (skinUrl == null || skinUrl.isBlank()) {
                return;
            }

            byte[] pngBytes = httpGetBytes(skinUrl);
            if (pngBytes == null || pngBytes.length == 0) {
                return;
            }

            NativeImage img = NativeImage.read(new ByteArrayInputStream(pngBytes));
            final int imgW = img.getWidth();
            final int imgH = img.getHeight();
            final boolean isSlim = slim;
            final String path = "dynamic_skin_" + key.replaceAll("[^a-z0-9_]", "_");
            final Identifier id = Identifier.fromNamespaceAndPath(ZVortxicClientMod.MOD_ID, path);

            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                try {
                    mc.getTextureManager().register(id, new DynamicTexture(() -> path, img));
                    CACHE.put(key, new SkinEntry(id, isSlim, imgW, imgH));
                } catch (Throwable ex) {
                    img.close();
                    ZVortxicClientMod.LOGGER.warn("Failed to register skin texture for {}", username, ex);
                }
            });
        } catch (Throwable ex) {
            ZVortxicClientMod.LOGGER.warn("Failed to fetch Mojang skin for {}", username, ex);
        } finally {
            IN_FLIGHT.remove(key);
        }
    }

    private static String httpGetString(String url) {
        byte[] data = httpGetBytes(url);
        return data == null ? null : new String(data, StandardCharsets.UTF_8);
    }

    private static byte[] httpGetBytes(String url) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestProperty("User-Agent", "ZVortxicClient/1.0");
            int code = conn.getResponseCode();
            if (code != 200) {
                return null;
            }
            try (InputStream is = conn.getInputStream()) {
                return is.readAllBytes();
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    public record SkinEntry(Identifier texture, boolean slim, int width, int height) {
    }
}
