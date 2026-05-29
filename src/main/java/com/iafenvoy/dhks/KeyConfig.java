package com.iafenvoy.dhks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.resources.language.I18n;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class KeyConfig {
    private static final Codec<List<KeyObject>> CODEC = RecordCodecBuilder.<KeyObject>create(i -> i.group(
            Codec.STRING.optionalFieldOf("comment", "").forGetter(KeyObject::comment),
            Codec.STRING.optionalFieldOf("translation", "").forGetter(x -> I18n.get(x.comment())),
            Codec.STRING.fieldOf("key").forGetter(KeyObject::key),
            Codec.STRING.optionalFieldOf("modifier", "").forGetter(KeyObject::modifier)
    ).apply(i, KeyObject::new)).listOf();
    private static final Map<String, KeyObject> KEY_MAP = new TreeMap<>();
    private static final Path CONFIG_PATH = Path.of("./config/default-hotkeys.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static int find(String translationKey, int code, String modifier) {
        if (KEY_MAP.containsKey(translationKey)) return Keys.getCode(KEY_MAP.get(translationKey).key);
        KEY_MAP.put(translationKey, new KeyObject(translationKey, Keys.getTranslate(code), modifier));
        return code;
    }

    static {
        try {
            if (Files.exists(CONFIG_PATH)) {
                try (final Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)){
                    CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                        .resultOrPartial(DefaultHotkeys.LOGGER::error)
                        .orElseThrow()
                        .forEach(x -> KEY_MAP.put(x.comment(), x));
                }
            }

        } catch (Exception e) {
            DefaultHotkeys.LOGGER.error("Failed to load {}", CONFIG_PATH, e);
        }
    }

    public static void save() {
        try (final Writer writer = Files.newBufferedWriter(
            CONFIG_PATH,
            StandardCharsets.UTF_8,
            StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING
        )) {
            DefaultHotkeys.LOGGER.info("Saving default keybindings to {}", CONFIG_PATH);

            final JsonElement element = CODEC.encodeStart(JsonOps.INSTANCE, List.copyOf(KEY_MAP.values()))
                .resultOrPartial(DefaultHotkeys.LOGGER::error)
                .orElseThrow();

            GSON.toJson(element, writer);
        } catch (Exception e) {
            DefaultHotkeys.LOGGER.error("Failed to save {}", CONFIG_PATH, e);
        }
    }

    private record KeyObject(String comment, String key, String modifier) {
        public KeyObject(String comment, String translation, String key, String modifier) {
            this(comment, key, modifier);
        }
    }
}
