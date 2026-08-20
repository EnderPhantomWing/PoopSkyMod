package com.tterrag.registrate.providers;

import com.google.gson.JsonObject;
import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import net.fabricmc.api.EnvType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Generates the default English language file and its automatically transformed
 * upside-down counterpart without relying on a loader-specific language provider.
 */
public class RegistrateLangProvider implements RegistrateProvider {

    private final AbstractRegistrate<?> owner;
    private final PackOutput.PathProvider paths;
    private final Map<String, String> translations = new TreeMap<>();
    private final Map<String, String> upsideDownTranslations = new TreeMap<>();

    public RegistrateLangProvider(AbstractRegistrate<?> owner, PackOutput packOutput) {
        this.owner = owner;
        this.paths = packOutput.createPathProvider(PackOutput.Target.RESOURCE_PACK, "lang");
    }

    @Override
    public EnvType getSide() {
        return EnvType.CLIENT;
    }

    @Override
    public String getName() {
        return "Lang (en_us/en_ud)";
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        translations.clear();
        upsideDownTranslations.clear();
        owner.genData(ProviderType.LANG, this);

        ResourceLocation enUs = ResourceLocation.fromNamespaceAndPath(owner.getModid(), "en_us");
        ResourceLocation enUd = ResourceLocation.fromNamespaceAndPath(owner.getModid(), "en_ud");
        return CompletableFuture.allOf(
                DataProvider.saveStable(cache, toJson(translations), paths.json(enUs)),
                DataProvider.saveStable(cache, toJson(upsideDownTranslations), paths.json(enUd))
        );
    }

    private static JsonObject toJson(Map<String, String> translations) {
        JsonObject json = new JsonObject();
        translations.forEach(json::addProperty);
        return json;
    }

    public static String toEnglishName(String internalName) {
        return Arrays.stream(internalName.toLowerCase(Locale.ROOT).split("_"))
                .map(StringUtils::capitalize)
                .collect(Collectors.joining(" "));
    }

    @SuppressWarnings("unchecked")
    public <T> String getAutomaticName(NonNullSupplier<? extends T> supplier,
                                       ResourceKey<? extends Registry<T>> registryKey) {
        Registry<?> rawRegistry = BuiltInRegistries.REGISTRY.get(registryKey.location());
        if (rawRegistry == null) {
            throw new IllegalArgumentException("Unknown registry: " + registryKey.location());
        }

        ResourceLocation id = ((Registry<T>) rawRegistry).getKey(supplier.get());
        if (id == null) {
            throw new IllegalStateException("Cannot generate a name for an unregistered value in "
                    + registryKey.location());
        }
        return toEnglishName(id.getPath());
    }

    public void addBlock(NonNullSupplier<? extends Block> block) {
        addBlock(block, getAutomaticName(block, Registries.BLOCK));
    }

    public void addBlock(NonNullSupplier<? extends Block> block, String name) {
        add(block.get().getDescriptionId(), name);
    }

    public void addBlockWithTooltip(NonNullSupplier<? extends Block> block, String tooltip) {
        addBlock(block);
        addTooltip(block, tooltip);
    }

    public void addBlockWithTooltip(NonNullSupplier<? extends Block> block, String name, String tooltip) {
        addBlock(block, name);
        addTooltip(block, tooltip);
    }

    public void addItem(NonNullSupplier<? extends Item> item) {
        addItem(item, getAutomaticName(item, Registries.ITEM));
    }

    public void addItem(NonNullSupplier<? extends Item> item, String name) {
        add(item.get().getDescriptionId(), name);
    }

    public void addItemWithTooltip(NonNullSupplier<? extends Item> item, String name, List<String> tooltip) {
        addItem(item, name);
        addTooltip(item, tooltip);
    }

    public void addTooltip(NonNullSupplier<? extends ItemLike> item, String tooltip) {
        add(item.get().asItem().getDescriptionId() + ".desc", tooltip);
    }

    public void addTooltip(NonNullSupplier<? extends ItemLike> item, List<String> tooltip) {
        for (int i = 0; i < tooltip.size(); i++) {
            add(item.get().asItem().getDescriptionId() + ".desc." + i, tooltip.get(i));
        }
    }

    public void add(CreativeModeTab tab, String name) {
        var contents = tab.getDisplayName().getContents();
        if (contents instanceof TranslatableContents translation) {
            add(translation.getKey(), name);
        } else {
            throw new IllegalArgumentException("Creative tab does not have a translatable name: "
                    + tab.getDisplayName());
        }
    }

    public void addEntityType(NonNullSupplier<? extends EntityType<?>> entity) {
        addEntityType(entity, getAutomaticName(entity, Registries.ENTITY_TYPE));
    }

    public void addEntityType(NonNullSupplier<? extends EntityType<?>> entity, String name) {
        add(entity.get().getDescriptionId(), name);
    }

    public void add(String key, String value) {
        Objects.requireNonNull(key, "Translation key must not be null");
        Objects.requireNonNull(value, "Translation value must not be null");
        if (translations.containsKey(key)) {
            throw new IllegalStateException("Duplicate translation key: " + key);
        }
        translations.put(key, value);
        upsideDownTranslations.put(key, toUpsideDown(value));
    }

    // Automatic en_ud generation

    private static final String NORMAL_CHARS =
            /* lowercase */ "abcdefghijklmn\u00F1opqrstuvwxyz" +
            /* uppercase */ "ABCDEFGHIJKLMNOPQRSTUVWXYZ" +
            /*  numbers  */ "0123456789" +
            /*  special  */ "()[]{}<>\u25C1\u25B7_,;.?!/\\'";
    private static final String UPSIDE_DOWN_CHARS =
            /* lowercase */ "\u0250q\u0254p\u01DD\u025Fb\u0265\u0131\u0638\u029E\u05DF\u026Fuuodb\u0279s\u0287n\u028C\u028Dx\u028Ez" +
            /* uppercase */ "\u2C6F\u15FA\u0186\u15E1\u018E\u2132\u2141HI\u017F\u029E\uA780WNO\u0500\u1F49\u1D1AS\u27D8\u2229\u039BMX\u028EZ" +
            /*  numbers  */ "0\u0196\u1105\u0190\u3123\u03DB9\u312586" +
            /*  special  */ ")(][}{><\u25B7\u25C1\u203E'\u061B\u02D9\u00BF\u00A1\\/,";

    static {
        if (NORMAL_CHARS.length() != UPSIDE_DOWN_CHARS.length()) {
            throw new AssertionError("Char maps do not match in length!");
        }
    }

    private static String toUpsideDown(String normal) {
        int formatIndex = 1;
        ArrayList<Character> upsideDown = new ArrayList<>();
        for (int i = 0; i < normal.length(); i++) {
            char character = normal.charAt(i);
            if (character == '%') {
                String formatArgument = "";
                while (Character.isDigit(character) || character == '%' || character == '$'
                        || character == 's' || character == 'd') {
                    if (formatArgument.equals("%") && (character == 's' || character == 'd')) {
                        formatArgument = "%" + formatIndex++ + "$" + character;
                        i++;
                        break;
                    } else if (character == '$') {
                        formatIndex++;
                    }
                    formatArgument += character;
                    i++;
                    character = i == normal.length() ? 0 : normal.charAt(i);
                }
                i--;
                for (int j = formatArgument.length() - 1; j >= 0; j--) {
                    upsideDown.addFirst(formatArgument.charAt(j));
                }
                continue;
            }

            int lookup = NORMAL_CHARS.indexOf(character);
            if (lookup >= 0) {
                character = UPSIDE_DOWN_CHARS.charAt(lookup);
            }
            upsideDown.addFirst(character);
        }

        StringBuilder result = new StringBuilder(upsideDown.size());
        upsideDown.forEach(result::append);
        return result.toString();
    }
}
