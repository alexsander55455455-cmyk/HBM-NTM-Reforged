package com.hbm.qmaw;

import com.google.gson.*;
import com.hbm.interfaces.Spaghetti;
import com.hbm.inventory.RecipesCommon.ComparableStack;
import com.hbm.blocks.ModBlocks;
import com.hbm.items.ModItems;
import com.hbm.main.MainRegistry;
import com.hbmspace.blocks.ModBlocksSpace;
import com.hbmspace.items.ModItemsSpace;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.*;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.resource.IResourceType;
import net.minecraftforge.client.resource.ISelectiveResourceReloadListener;
import net.minecraftforge.client.resource.VanillaResourceType;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

import java.io.*;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map.Entry;
import java.util.function.Predicate;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

@Spaghetti("everything here is a fucking mess")
public class QMAWLoader implements ISelectiveResourceReloadListener {

    public static final HashSet<FileResourcePack> modResourcePacks = new HashSet<>();
    public static final HashSet<FolderResourcePack> folderResourcePacks = new HashSet<>();
    public static final Gson gson = new Gson();
    public static final JsonParser parser = new JsonParser();
    public static HashMap<String, QuickManualAndWiki> qmaw = new HashMap<>();
    public static HashMap<ComparableStack, QuickManualAndWiki> triggers = new HashMap<>();

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager, Predicate<IResourceType> resourcePredicate) {
        //mlbv: only reload on a complete resource reload
        for (VanillaResourceType type : VanillaResourceType.values()) {
            if (!resourcePredicate.test(type)) return;
        }
        long timestamp = System.currentTimeMillis();
        MainRegistry.logger.info("[QMAW] Reloading manual...");
        init();
        MainRegistry.logger.info("[QMAW] Loaded " + qmaw.size() + " manual entries! (" + (System.currentTimeMillis() - timestamp) + "ms)");
    }

    /** Searches the asset folder for QMAW format JSON files and adds entries based on that */
    public static void init() {
        //Force loads ALL packs. you have no say in this
        for (ModContainer mod : Loader.instance().getActiveModList()) {
            File src = mod.getSource();
            if (src.isFile()) {
                modResourcePacks.add(new FileResourcePack(src));
            } if (src.isDirectory()) {
                folderResourcePacks.add(new FolderResourcePack(src));
            }
        }

        qmaw.clear();
        triggers.clear();
        agonyEngine();
    }

    /** "digital equivalent to holywater" yielded few results on google, if only i had the answer i would drown this entire class in it <br><br>
     * This affront to god can load QMAW definition files from four different sources:<br>
     * * Any mod's jar that has registered itself to include QMAW files<br>
     * * The dev environment, because "the mod file" would in this case be this very class file, and that's incorrect<br>
     * * ZIP-based resource packs<br>
     * * Folder-based resource packs
     * */
    public static void agonyEngine() {

        // I should stop accepting random PRs when in gym man...
        // Turns out ObfuscationReflectionHelper wasnt even needed. Thanks AccessTransformer!!
        for (FileResourcePack modResourcePack : modResourcePacks) {
            try {
                File file = ((AbstractResourcePack) modResourcePack).resourcePackFile;
                if (file != null) {
                    dissectZip(file);
                } else {
                    MainRegistry.logger.warn("[QMAWLoader] resourcePackFile is null for " + modResourcePack.getPackName());
                }
            } catch (Exception e) {
                MainRegistry.logger.error("[QMAWLoader] Failed to access private field for " + modResourcePack.getPackName() + ". THIS IS A BUG!", e);
            }
        }
        for (FolderResourcePack modResourcePack : folderResourcePacks) {
            try {
                File file = ((AbstractResourcePack) modResourcePack).resourcePackFile;
                if (file != null) {
                    dissectFolder(file);
                } else {
                    MainRegistry.logger.warn("[QMAWLoader] resourcePackFile is null for " + modResourcePack.getPackName());
                }
            } catch (Exception e) {
                MainRegistry.logger.error("[QMAWLoader] Failed to access private field for " + modResourcePack.getPackName() + ". THIS IS A BUG!", e);
            }
        }

        try {
            File devEnvManualFolder = new File(Minecraft.getMinecraft().gameDir.getAbsolutePath().replace("/eclipse/.", "") + "/src/main/resources/assets/hbm/manual");
            if (devEnvManualFolder.exists() && devEnvManualFolder.isDirectory()) {
                MainRegistry.logger.info("[QMAW] Exploring " + devEnvManualFolder.getAbsolutePath());
                dissectManualFolder(devEnvManualFolder);
            }
        } catch (Exception e) {
            MainRegistry.logger.error("[QMAW] Failed to explore dev environment manual folder!", e);
        }

        try {
            ResourcePackRepository repo = Minecraft.getMinecraft().getResourcePackRepository();

            for (ResourcePackRepository.Entry entry : repo.getRepositoryEntries()) {
                IResourcePack pack = entry.getResourcePack();
                logPackAttempt(pack.getPackName());

                if (pack instanceof FileResourcePack) {
                    try {
                        File file = ((AbstractResourcePack) pack).resourcePackFile;
                        if (file != null) {
                            dissectZip(file);
                        } else {
                            MainRegistry.logger.warn("[QMAWLoader] resourcePackFile is null for " + pack.getPackName());
                        }
                    } catch (Exception e) {
                        MainRegistry.logger.error("[QMAWLoader] Failed to dissect FileResourcePack for " + pack.getPackName(), e);
                    }
                }

                if (pack instanceof FolderResourcePack) {
                    try {
                        File file = ((AbstractResourcePack) pack).resourcePackFile;
                        if (file != null) {
                            dissectFolder(file);
                        } else {
                            MainRegistry.logger.warn("[QMAWLoader] resourcePackFile is null for " + pack.getPackName());
                        }
                    } catch (Exception e) {
                        MainRegistry.logger.error("[QMAWLoader] Failed to dissect FolderResourcePack for " + pack.getPackName(), e);
                    }
                }
            }
        } catch (Exception e) {
            MainRegistry.logger.error("[QMAWLoader] Failed to process resource pack repository", e);
        }
    }


    public static void logPackAttempt(String name) { MainRegistry.logger.info("[QMAW] Dissecting resource " + name); }
    public static void logFoundManual(String name) { MainRegistry.logger.info("[QMAW] Found manual " + name); }

    /** You put your white gloves on, you get your hand in there, and then you iterate OVER THE ENTIRE FUCKING ZIP until we find things we deem usable */
    public static void dissectZip(File zipFile) {

        if(zipFile == null) {
            MainRegistry.logger.info("[QMAW] Pack file does not exist!");
            return;
        }

        ZipFile zip = null;

        try {
            zip = new ZipFile(zipFile);
            Enumeration<? extends ZipEntry> enumerator = zip.entries();

            while(enumerator.hasMoreElements()) {
                ZipEntry entry = enumerator.nextElement();
                String name = entry.getName();
                if(name.startsWith("assets/hbm/manual/") && name.endsWith(".json")) {
                    InputStream fileStream = zip.getInputStream(entry);
                    InputStreamReader reader = new InputStreamReader(fileStream, StandardCharsets.UTF_8);
                    try {
                        JsonObject obj = (JsonObject) parser.parse(reader);
                        String manName = name.replace("assets/hbm/manual/", "");
                        registerJson(manName, obj);
                        reader.close();
                        logFoundManual(manName);
                    } catch(Exception ex) {
                        MainRegistry.logger.info("[QMAW] Error reading manual " + name + ": " + ex);
                    }
                }
            }

        } catch(Exception ex) {
            MainRegistry.logger.info("[QMAW] Error dissecting zip " + zipFile.getName() + ": " + ex);
        } finally {
            try {
                if(zip != null) zip.close();
            } catch(Exception ex) { }
        }
    }

    /** Opens a resource pack folder, skips to the manual folder, then tries to dissect that */
    public static void dissectFolder(File folder) {
        // Retain legacy Reforged folder packs; the standard namespaced path takes priority.
        File legacyFolder = new File(folder, "assets/manual");
        if (legacyFolder.isDirectory()) dissectManualFolder(legacyFolder);
        File manualFolder = new File(folder, "assets/hbm/manual");
        if (manualFolder.isDirectory()) dissectManualFolder(manualFolder);
    }

    /** Anal bleeding */
    public static void dissectManualFolder(File folder) {

        File[] files = folder.listFiles();
        if (files == null) return;
        for(File file : files) {
            String name = file.getName();
            if(file.isFile() && name.endsWith(".json")) {
                try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
                    JsonObject obj = (JsonObject) parser.parse(reader);
                    registerJson(name, obj);
                    logFoundManual(name);
                } catch(Exception ex) {
                    MainRegistry.logger.info("[QMAW] Error reading manual " + name + ": " + ex);
                }
            } else if(file.isDirectory()) {
                dissectManualFolder(file); // scrape subfolders too lmao
            }
        }
    }

    /** Extracts all the info from a json file's main object to add a QMAW to the system. Very barebones, only handles name, icon and the localized text. */
    public static void registerJson(String file, JsonObject json) {

        String name = json.get("name").getAsString();
        QuickManualAndWiki qmaw = new QuickManualAndWiki(name);

        if(json.has("icon")) {
            qmaw.setIcon(readManualItemStack(json.get("icon").getAsJsonArray()));
        }

        JsonObject title = json.get("title").getAsJsonObject();
        for(Entry<String, JsonElement> part : title.entrySet()) {
            qmaw.addTitle(part.getKey(), part.getValue().getAsString());
        }

        JsonObject content = json.get("content").getAsJsonObject();
        for(Entry<String, JsonElement> part : content.entrySet()) {
            qmaw.addLang(part.getKey(), part.getValue().getAsString());
        }

        if(json.has("trigger")) {
            JsonArray triggers = json.get("trigger").getAsJsonArray();

            for(JsonElement element : triggers) {
                ItemStack trigger = readManualItemStack(element.getAsJsonArray());
                // items get renamed and removed all the time, so we add some more debug goodness for those cases
                if(trigger == null || trigger.getItem() == ModItems.nothing) {
                    MainRegistry.logger.info("[QMAW] Manual " + file + " references nonexistant trigger " + element);
                } else {
                    QMAWLoader.triggers.put(new ComparableStack(trigger).makeSingular(), qmaw);
                }
            }
        }

        if(!qmaw.contents.isEmpty()) {
            QMAWLoader.qmaw.put(name, qmaw);
        }
    }

    private static ItemStack readManualItemStack(JsonArray array) {
        try {
            String name = array.get(0).getAsString();
            int stacksize = array.size() > 1 ? array.get(1).getAsInt() : 1;
            int meta = array.size() > 2 ? array.get(2).getAsInt() : 0;
            Item item = resolveManualItem(name);
            if(item != null) return new ItemStack(item, stacksize, meta);
        } catch(Exception ignored) {
        }

        MainRegistry.logger.error("Error reading QMAW stack array {} - defaulting to NOTHING item!", array.toString());
        return new ItemStack(ModItems.nothing);
    }

    private static Item resolveManualItem(String name) {
        List<ResourceLocation> candidates = new ArrayList<>();
        ResourceLocation original = toLocation(name);
        if(original != null) {
            addCandidate(candidates, original);
            String path = normalizeManualPath(original.getPath());
            addCandidate(candidates, new ResourceLocation(original.getNamespace(), path));

            if("hbm".equals(original.getNamespace())) {
                addCandidate(candidates, new ResourceLocation("hbmspace", path));
            } else if("hbmspace".equals(original.getNamespace())) {
                addCandidate(candidates, new ResourceLocation("hbm", path));
            }
        }

        for(ResourceLocation candidate : candidates) {
            Item item = getRegisteredItem(candidate);
            if(item != null) return item;
        }

        String fieldName = original == null ? normalizeManualPath(name) : normalizeManualPath(original.getPath());
        Item fieldItem = getFieldItem(ModItemsSpace.class, fieldName);
        if(fieldItem != null) return fieldItem;

        fieldItem = getFieldItem(ModItems.class, fieldName);
        if(fieldItem != null) return fieldItem;

        fieldItem = getFieldItem(ModBlocksSpace.class, fieldName);
        if(fieldItem != null) return fieldItem;

        return getFieldItem(ModBlocks.class, fieldName);
    }

    private static ResourceLocation toLocation(String name) {
        try {
            return new ResourceLocation(name);
        } catch(Exception ignored) {
            return null;
        }
    }

    private static String normalizeManualPath(String path) {
        if(path.startsWith("item.")) return path.substring("item.".length());
        if(path.startsWith("tile.")) return path.substring("tile.".length());
        return path;
    }

    private static void addCandidate(List<ResourceLocation> candidates, ResourceLocation candidate) {
        if(candidate != null && !candidates.contains(candidate)) {
            candidates.add(candidate);
        }
    }

    private static Item getRegisteredItem(ResourceLocation location) {
        Item item = Item.REGISTRY.getObject(location);
        if(item != null && item != Items.AIR) return item;

        Block block = Block.REGISTRY.getObject(location);
        if(block != null && block != Blocks.AIR) {
            item = Item.getItemFromBlock(block);
            if(item != null && item != Items.AIR) return item;
        }

        return null;
    }

    private static Item getFieldItem(Class<?> holder, String fieldName) {
        try {
            Field field = holder.getField(fieldName);
            Object value = field.get(null);

            if(value instanceof Item) {
                Item item = (Item) value;
                return item == Items.AIR ? null : item;
            }

            if(value instanceof Block) {
                Item item = Item.getItemFromBlock((Block) value);
                return item == Items.AIR ? null : item;
            }
        } catch(Exception ignored) {
        }

        return null;
    }
}
