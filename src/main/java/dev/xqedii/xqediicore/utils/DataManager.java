package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import dev.xqedii.xqediicore.holograms.HologramSerializer;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import java.util.concurrent.CopyOnWriteArrayList;

import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class DataManager {

    private static final DataManager INSTANCE = new DataManager();
    private static final String ROOT_FOLDER = "XqediiCore";
    private static final String USERDATA_FOLDER = ROOT_FOLDER + "/userdata";
    private final File worldsFile = new File(ROOT_FOLDER, "worlds.yml");
    private final Map<String, WorldData> createdWorlds = new ConcurrentHashMap<>();
    private boolean loadedSuccessfully = false;
    public final Map<String, Long> rtpCooldowns = new ConcurrentHashMap<>();
    public AfkConfig afkConfig = new AfkConfig();

    private final File particlesFile = new File(ROOT_FOLDER + "/particles", "data.yml");
    private final Map<String, BlockParticle> blockParticles = new ConcurrentHashMap<>();

    private final File auctionsFile = new File(ROOT_FOLDER, "auctions.yml");
    public final Map<String, AuctionItem> auctions = new ConcurrentHashMap<>();

    private boolean ranksEnabled = true;
    private final Map<String, Double> jobRates = new ConcurrentHashMap<>();


    private final File ranksFile = new File(ROOT_FOLDER, "ranks.yml");
    private final File warpsFile = new File(ROOT_FOLDER, "warps.yml");
    private final File spawnFile = new File(ROOT_FOLDER, "spawn.yml");

    private final Map<String, Rank> ranks = new ConcurrentHashMap<>();
    public final Map<String, SavedLocation> warps = new ConcurrentHashMap<>();
    private final Map<String, UserData> users = new ConcurrentHashMap<>();
    private SavedLocation spawnLocation = null;
    public Map<String, Long> kitCooldowns = new HashMap<>();

    private final Yaml yaml;

    public DataManager() {
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setPrettyFlow(true);
        options.setAllowUnicode(true);
        this.yaml = new Yaml(options);
    }

    public static DataManager getInstance() {
        return INSTANCE;
    }

    public void loadData() {
        new File(ROOT_FOLDER).mkdirs();
        new File(USERDATA_FOLDER).mkdirs();

        loadRanks();
        loadWarps();
        loadSpawn();
        loadKits();
        loadRegions();
        loadConfig();
        loadWorlds();
        loadBlockParticles();
        loadCrates();
        loadNPCs();
        loadAuctions();
        this.loadedSuccessfully = true;
    }

    public void saveData() {
        if (!loadedSuccessfully) {
            System.err.println("[XqediiCore] Data was not loaded successfully. Aborting save to prevent data loss.");
            return;
        }
        saveRanks();
        saveWarps();
        saveSpawn();
        saveKits();
        saveRegions();
        saveConfig();
        saveWorlds();
        saveBlockParticles();
        saveCrates();
        saveNPCs();
        saveAuctions();
        for (String uuid : users.keySet()) {
            saveUser(uuid);
        }
    }
    @SuppressWarnings("unchecked")
    private void loadWorlds() {
        if (worldsFile.exists()) {
            try (FileInputStream is = new FileInputStream(worldsFile)) {
                Map<String, Object> data = yaml.load(is);
                createdWorlds.clear();
                if (data != null) {
                    for (Map.Entry<String, Object> entry : data.entrySet()) {
                        String worldName = entry.getKey();
                        Object value = entry.getValue();

                        WorldData worldData;

                        if (value instanceof String) {
                            worldData = new WorldData((String) value);
                        }
                        else if (value instanceof Map) {
                            Map<String, Object> map = (Map<String, Object>) value;
                            String type = (String) map.getOrDefault("type", "NORMAL");
                            worldData = new WorldData(type);

                            if (map.containsKey("gamerules")) {
                                Map<String, Boolean> rules = (Map<String, Boolean>) map.get("gamerules");
                                worldData.gamerules.putAll(rules);
                            }
                        } else {
                            continue;
                        }
                        createdWorlds.put(worldName, worldData);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        try {
            java.nio.file.Path universePath = com.hypixel.hytale.server.core.universe.Universe.get().getPath();
            File worldsDir = universePath.resolve("worlds").toFile();

            if (worldsDir.exists() && worldsDir.isDirectory()) {
                File[] folders = worldsDir.listFiles(File::isDirectory);

                if (folders != null) {
                    boolean addedNewWorlds = false;

                    for (File worldFolder : folders) {
                        String folderName = worldFolder.getName();

                        if (createdWorlds.containsKey(folderName)) continue;

                        File configFileJson = new File(worldFolder, "config.json");
                        File configFileBson = new File(worldFolder, "config.bson");

                        if (configFileJson.exists() || configFileBson.exists()) {
                            createdWorlds.put(folderName, new WorldData("NORMAL"));
                            addedNewWorlds = true;
                        }
                    }

                    if (addedNewWorlds) {
                        saveWorlds();
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[XqediiCore] Failed to scan world directory: " + e.getMessage());
        }

        for (Map.Entry<String, WorldData> entry : createdWorlds.entrySet()) {
            createWorldEngine(entry.getKey(), entry.getValue().type);
        }

    }

    public void saveWorlds() {
        if (createdWorlds.isEmpty() && worldsFile.exists() && worldsFile.length() > 10) {
            return;
        }

        Map<String, Object> root = new LinkedHashMap<>();
        for (Map.Entry<String, WorldData> entry : createdWorlds.entrySet()) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("type", entry.getValue().type);
            data.put("gamerules", entry.getValue().gamerules);
            root.put(entry.getKey(), data);
        }
        writeYaml(worldsFile, root);
    }

    public void registerWorld(String name, String type) {
        createdWorlds.put(name, new WorldData(type));
        saveWorlds();
        createWorldEngine(name, type);
    }

    private void createWorldEngine(String name, String type) {
        com.hypixel.hytale.server.core.universe.Universe universe = com.hypixel.hytale.server.core.universe.Universe.get();

        if (universe.getWorld(name) != null) return;

        try {
            if (universe.isWorldLoadable(name)) {
                universe.loadWorld(name);
            } else {
                if (type != null && type.equalsIgnoreCase("VOID")) {
                    universe.addWorld(name, "Void", null);
                } else {
                    universe.addWorld(name);
                }
            }

            if (type != null && type.equalsIgnoreCase("VOID")) {
                com.hypixel.hytale.server.core.universe.world.World world = universe.getWorld(name);
                if (world != null) {
                    world.getWorldConfig().setForcedWeather("XqediiVoid");
                    world.getWorldConfig().markChanged();
                }
            }

        } catch (Exception e) {
            System.err.println("[XqediiCore] Failed to handle world: " + name);
            e.printStackTrace();
        }
    }

    public boolean worldExists(String name) {
        return createdWorlds.containsKey(name) || com.hypixel.hytale.server.core.universe.Universe.get().getWorld(name) != null;
    }

    public void reloadRanks() {
        loadRanks();
    }
    @SuppressWarnings("unchecked")
    private void loadRegions() {
        if (!regionsFile.exists()) return;
        try (FileInputStream is = new FileInputStream(regionsFile)) {
            Map<String, Object> data = yaml.load(is);
            regions.clear();
            if (data != null) {
                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    String name = entry.getKey();
                    Map<String, Object> val = (Map<String, Object>) entry.getValue();
                    Region region = new Region(name);
                    region.min = SavedLocation.fromMap((Map<String, Object>) val.get("min"));
                    region.max = SavedLocation.fromMap((Map<String, Object>) val.get("max"));

                    if (val.containsKey("priority")) {
                        region.priority = ((Number) val.get("priority")).intValue();
                    }

                    if (val.containsKey("flags")) {
                        region.flags = (Map<String, String>) val.get("flags");
                    }
                    regions.put(name.toLowerCase(), region);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public void saveRegions() {
        if (regions.isEmpty() && regionsFile.exists() && regionsFile.length() > 10) {
            return;
        }

        Map<String, Object> root = new LinkedHashMap<>();
        for (Region r : regions.values()) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("min", r.min.toMap());
            data.put("max", r.max.toMap());
            data.put("priority", r.priority);
            data.put("flags", r.flags);
            root.put(r.name.toLowerCase(), data);
        }
        writeYaml(regionsFile, root);
    }

    public void createRegion(String name, SavedLocation min, SavedLocation max) {
        Region r = new Region(name);
        String worldName = min.world;
        r.min = new SavedLocation(worldName, Math.min(min.x, max.x), Math.min(min.y, max.y), Math.min(min.z, max.z), 0, 0);
        r.max = new SavedLocation(worldName, Math.max(min.x, max.x), Math.max(min.y, max.y), Math.max(min.z, max.z), 0, 0);

        r.flags.put("block-break", "false");
        r.flags.put("block-place", "false");
        r.flags.put("pvp", "true");
        r.flags.put("interaction", "false");

        regions.put(name.toLowerCase(), r);
        saveRegions();
    }

    public void deleteRegion(String name) {
        regions.remove(name.toLowerCase());
        saveRegions();
    }

    public Region getRegion(String name) {
        return regions.get(name.toLowerCase());
    }

    public Region getRegionAt(String worldName, double x, double y, double z) {
        Region highestPriorityRegion = null;

        for (Region r : regions.values()) {
            String regionWorld = (r.min.world != null) ? r.min.world : "default";

            if (!regionWorld.equals(worldName)) {
                continue;
            }

            if (x >= r.min.x && x <= r.max.x &&
                    y >= r.min.y && y <= r.max.y &&
                    z >= r.min.z && z <= r.max.z) {

                if (highestPriorityRegion == null || r.priority > highestPriorityRegion.priority) {
                    highestPriorityRegion = r;
                }
            }
        }
        return highestPriorityRegion;
    }
    @SuppressWarnings("unchecked")
    private void loadRanks() {
        if (!ranksFile.exists()) {
            createDefaultRanks();
            saveRanks();
            return;
        }

        try (FileInputStream is = new FileInputStream(ranksFile)) {
            Map<String, Object> data = yaml.load(is);
            ranks.clear();
            if (data != null) {
                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    String name = entry.getKey();
                    Map<String, Object> values = (Map<String, Object>) entry.getValue();

                    String prefix = (String) values.getOrDefault("prefix", "&7");
                    String format = (String) values.getOrDefault("chatFormat", "&7%prefix% %player% > %message%");
                    List<String> perms = (List<String>) values.getOrDefault("permissions", new ArrayList<>());

                    Rank rank = new Rank(name, prefix, format);
                    rank.permissions.addAll(perms);
                    ranks.put(name.toLowerCase(), rank);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void saveRanks() {
        if (ranks.isEmpty() && ranksFile.exists() && ranksFile.length() > 10) {
            return;
        }

        Map<String, Object> root = new LinkedHashMap<>();
        for (Rank rank : ranks.values()) {
            Map<String, Object> rankData = new LinkedHashMap<>();
            rankData.put("prefix", rank.prefix);
            rankData.put("chatFormat", rank.chatFormat);
            rankData.put("permissions", rank.permissions);
            root.put(rank.name.toLowerCase(), rankData);
        }
        writeYaml(ranksFile, root);
    }

    private void createDefaultRanks() {
        Rank defaultRank = new Rank("default", "&7", "&7%prefix% %player% > %message%");
        ranks.put("default", defaultRank);

        Rank adminRank = new Rank("admin", "&c[ADMIN] ", "&c%prefix% %player% &f> &c%message%");
        adminRank.permissions.add("xqediicore.*");
        ranks.put("admin", adminRank);
    }

    @SuppressWarnings("unchecked")
    private void loadWarps() {
        if (!warpsFile.exists()) return;
        try (FileInputStream is = new FileInputStream(warpsFile)) {
            Map<String, Object> data = yaml.load(is);
            warps.clear();
            if (data != null) {
                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    warps.put(entry.getKey().toLowerCase(), SavedLocation.fromMap((Map<String, Object>) entry.getValue()));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void saveWarps() {
        if (warps.isEmpty() && warpsFile.exists() && warpsFile.length() > 10) {
            return;
        }

        Map<String, Object> root = new LinkedHashMap<>();
        for (Map.Entry<String, SavedLocation> entry : warps.entrySet()) {
            root.put(entry.getKey(), entry.getValue().toMap());
        }
        writeYaml(warpsFile, root);
    }

    @SuppressWarnings("unchecked")
    private void loadSpawn() {
        if (!spawnFile.exists()) return;
        try (FileInputStream is = new FileInputStream(spawnFile)) {
            Map<String, Object> data = yaml.load(is);
            if (data != null) {
                spawnLocation = SavedLocation.fromMap(data);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void saveSpawn() {
        if (spawnLocation != null) {
            writeYaml(spawnFile, spawnLocation.toMap());
        }
    }

    public UserData getUser(String uuid) {
        if (users.containsKey(uuid)) {
            return users.get(uuid);
        }

        File userFile = new File(USERDATA_FOLDER, uuid + ".yml");
        UserData userData = new UserData();

        if (userFile.exists()) {
            try (FileInputStream is = new FileInputStream(userFile)) {
                Map<String, Object> data = yaml.load(is);
                if (data != null) {
                    userData.rank = (String) data.getOrDefault("rank", "default");
                    Object rawPerms = data.getOrDefault("permissions", new ArrayList<>());

                    if (rawPerms instanceof Collection) {
                        userData.permissions = new HashSet<>((Collection<String>) rawPerms);
                    } else {
                        userData.permissions = new HashSet<>();
                    }

                    if (data.containsKey("homes")) {
                        Map<String, Object> homesMap = (Map<String, Object>) data.get("homes");
                        for (Map.Entry<String, Object> homeEntry : homesMap.entrySet()) {
                            userData.homes.put(homeEntry.getKey(), SavedLocation.fromMap((Map<String, Object>) homeEntry.getValue()));
                        }
                    }

                    userData.tempRank = (String) data.get("tempRank");
                    Object expiry = data.get("tempRankExpiry");
                    if (expiry instanceof Number) {
                        userData.tempRankExpiry = ((Number) expiry).longValue();
                    }
                    if (data.containsKey("balance")) {
                        Object bal = data.get("balance");
                        if (bal instanceof Number) {
                            userData.balance = ((Number) bal).doubleValue();
                        }
                    }
                    userData.job = (String) data.getOrDefault("job", "none");
                    if (data.containsKey("kitCooldowns")) {
                        Map<String, Object> kitsMap = (Map<String, Object>) data.get("kitCooldowns");
                        for (Map.Entry<String, Object> entry : kitsMap.entrySet()) {
                            if (entry.getValue() instanceof Number) {
                                userData.kitCooldowns.put(entry.getKey(), ((Number) entry.getValue()).longValue());
                            }
                        }
                    }
                    if (data.containsKey("crateKeys")) {
                        Map<String, Object> keysMap = (Map<String, Object>) data.get("crateKeys");
                        for (Map.Entry<String, Object> entry : keysMap.entrySet()) {
                            if (entry.getValue() instanceof Number) {
                                userData.crateKeys.put(entry.getKey(), ((Number) entry.getValue()).intValue());
                            }
                        }
                    }
                    userData.msgEnabled = (boolean) data.getOrDefault("msgEnabled", true);
                    Object ignoredRaw = data.get("ignoredPlayers");
                    if (ignoredRaw instanceof Collection) {
                        userData.ignoredPlayers = new HashSet<>((Collection<String>) ignoredRaw);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        users.put(uuid, userData);
        return userData;
    }

    public void saveUser(String uuid) {
        if (!users.containsKey(uuid)) return;
        UserData userData = users.get(uuid);
        File userFile = new File(USERDATA_FOLDER, uuid + ".yml");

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("rank", userData.rank);
        root.put("permissions", userData.permissions);

        Map<String, Object> homesMap = new LinkedHashMap<>();
        for (Map.Entry<String, SavedLocation> home : userData.homes.entrySet()) {
            homesMap.put(home.getKey(), home.getValue().toMap());
        }
        root.put("homes", homesMap);

        if (userData.tempRank != null) {
            root.put("tempRank", userData.tempRank);
            root.put("tempRankExpiry", userData.tempRankExpiry);
        }
        root.put("kitCooldowns", userData.kitCooldowns);
        root.put("balance", userData.balance);
        root.put("job", userData.job);
        root.put("msgEnabled", userData.msgEnabled);
        root.put("crateKeys", userData.crateKeys);
        root.put("ignoredPlayers", new ArrayList<>(userData.ignoredPlayers));

        writeYaml(userFile, root);
    }

    public void setSpawn(SavedLocation loc) {
        this.spawnLocation = loc;
        saveSpawn();
    }

    public SavedLocation getSpawn() {
        return spawnLocation;
    }

    public void setWarp(String name, SavedLocation loc) {
        warps.put(name.toLowerCase(), loc);
        saveWarps();
    }
    public void deleteWarp(String name) {
        warps.remove(name.toLowerCase());
        saveWarps();
    }
    public SavedLocation getWarp(String name) {
        return warps.get(name.toLowerCase());
    }

    public void setHome(String uuid, String homeName, SavedLocation loc) {
        getUser(uuid).homes.put(homeName.toLowerCase(), loc);
        saveUser(uuid);
    }

    public SavedLocation getHome(String uuid, String homeName) {
        return getUser(uuid).homes.get(homeName.toLowerCase());
    }

    public void createRank(String name) {
        if (!ranks.containsKey(name.toLowerCase())) {
            ranks.put(name.toLowerCase(), new Rank(name, "&7", "&7%prefix% %player% > %message%"));
            saveRanks();
        }
    }

    public void deleteRank(String name) {
        ranks.remove(name.toLowerCase());
        saveRanks();
    }

    public Rank getRank(String name) {
        if (name == null) return null;
        return ranks.get(name.toLowerCase());
    }

    public Collection<String> getRanks() {
        return ranks.keySet();
    }

    public java.util.Collection<Region> getRegions() {
        return regions.values();
    }
    public void setPlayerRank(String uuid, String rankName) {
        getUser(uuid).rank = rankName.toLowerCase();
        saveUser(uuid);
    }
    public static class Region {
        public String name;
        public int priority = 0;
        public SavedLocation min;
        public SavedLocation max;
        public Map<String, String> flags = new HashMap<>();

        public Region(String name) {
            this.name = name;
        }
    }
    public Rank getPlayerRank(String uuid) {
        UserData user = getUser(uuid);

        if (user.tempRank != null && user.tempRankExpiry > 0) {
            if (System.currentTimeMillis() > user.tempRankExpiry) {
                user.tempRank = null;
                user.tempRankExpiry = 0;
                saveUser(uuid);
            } else {
                Rank temp = getRank(user.tempRank);
                if (temp != null) return temp;
            }
        }

        return getRank(user.rank) != null ? getRank(user.rank) : getRank("default");
    }

    private void writeYaml(File file, Map<String, Object> data) {
        try (Writer writer = new FileWriter(file)) {
            yaml.dump(data, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static class Rank {
        public String name;
        public String prefix;
        public String chatFormat;
        public List<String> permissions = new ArrayList<>();

        public Rank(String name, String prefix, String chatFormat) {
            this.name = name;
            this.prefix = prefix;
            this.chatFormat = chatFormat;
        }
    }

    public static class UserData {
        public String rank = "default";
        public java.util.Set<String> permissions = new java.util.HashSet<>();
        public String tempRank = null;
        public long tempRankExpiry = 0;
        public double balance = 0.0;
        public String job = "none";
        public java.util.Map<String, SavedLocation> homes = new java.util.HashMap<>();
        public java.util.Map<String, Long> kitCooldowns = new java.util.HashMap<>();
        public java.util.Map<String, Integer> crateKeys = new java.util.HashMap<>();
        public SavedLocation pos1;
        public SavedLocation pos2;
        public boolean msgEnabled = true;
        public java.util.Set<String> ignoredPlayers = new java.util.HashSet<>();
        public SavedLocation lastDeathLocation = null;

        public transient String lastRegionName = null;
    }

    public boolean hasPermission(String uuid, String permissionNode) {
        try {
            if (com.hypixel.hytale.server.core.permissions.PermissionsModule.get()
                    .hasPermission(UUID.fromString(uuid), permissionNode)) {
                return true;
            }
        } catch (Exception ignored) {}

        if (!this.ranksEnabled) {
            return false;
        }

        UserData user = getUser(uuid);
        if (checkList(new ArrayList<>(user.permissions), permissionNode)) return true;

        Rank rank = getPlayerRank(uuid);
        if (rank != null) {
            if (checkRankRecursively(rank, permissionNode, new HashSet<>())) return true;
        }

        return false;
    }

    private boolean checkRankRecursively(Rank rank, String node, Set<String> visitedGroups) {
        if (visitedGroups.contains(rank.name.toLowerCase())) {
            return false;
        }
        visitedGroups.add(rank.name.toLowerCase());

        if (checkList(rank.permissions, node)) return true;

        String inheritancePrefix = "xqediicore.allperms.";
        for (String perm : rank.permissions) {
            if (perm.toLowerCase().startsWith(inheritancePrefix)) {
                String parentGroupName = perm.substring(inheritancePrefix.length());
                Rank parentRank = getRank(parentGroupName);

                if (parentRank != null) {
                    if (checkRankRecursively(parentRank, node, visitedGroups)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private boolean checkList(List<String> permissions, String node) {
        for (String perm : permissions) {
            if (perm.equalsIgnoreCase(node)) return true;
            if (perm.equals("*")) return true;
            if (perm.endsWith("*")) {
                String stub = perm.substring(0, perm.length() - 1);
                if (node.toLowerCase().startsWith(stub.toLowerCase())) return true;
            }
        }
        return false;
    }
    public static class SavedLocation {
        public String world;
        public double x, y, z;
        public double yaw, pitch;

        public SavedLocation(Vector3d pos, Vector3f rot) {
            this("default", pos.x, pos.y, pos.z, rot.getYaw(), rot.getPitch());
        }

        public SavedLocation(String world, double x, double y, double z, double yaw, double pitch) {
            this.world = (world == null ? "default" : world);
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("world", world);
            map.put("x", x);
            map.put("y", y);
            map.put("z", z);
            map.put("yaw", yaw);
            map.put("pitch", pitch);
            return map;
        }

        public static SavedLocation fromMap(Map<String, Object> map) {
            if (map == null) return null;
            return new SavedLocation(
                    (String) map.getOrDefault("world", "default"),
                    ((Number) map.get("x")).doubleValue(),
                    ((Number) map.get("y")).doubleValue(),
                    ((Number) map.get("z")).doubleValue(),
                    ((Number) map.getOrDefault("yaw", 0)).doubleValue(),
                    ((Number) map.getOrDefault("pitch", 0)).doubleValue()
            );
        }
    }
    private final File kitsFile = new File(ROOT_FOLDER, "kits.yml");

    private final File regionsFile = new File(ROOT_FOLDER, "regions.yml");
    private final Map<String, Region> regions = new ConcurrentHashMap<>();

    private final File cratesFolder = new File(ROOT_FOLDER, "crates");
    private final Map<String, Crate> crates = new ConcurrentHashMap<>();


    private final Map<String, Kit> kits = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    private void loadKits() {

        if (!kitsFile.exists()) {
            return;
        }

        try (FileInputStream is = new FileInputStream(kitsFile)) {
            Map<String, Object> data = yaml.load(is);
            kits.clear();

            if (data != null) {
                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    try {
                        String name = entry.getKey();
                        Map<String, Object> values = (Map<String, Object>) entry.getValue();

                        // Optional fields
                        String displayName = null;
                        Object displayObj = values.get("displayName");
                        if (displayObj instanceof String) {
                            displayName = ((String) displayObj).trim();
                            if (displayName.isEmpty()) displayName = null;
                        }

                        String permissionKey = null;
                        Object permObj = values.get("permissionKey");
                        if (permObj instanceof String) {
                            permissionKey = ((String) permObj).trim();
                            if (permissionKey.isEmpty()) permissionKey = null;
                        }

                        Integer order = null;
                        Object orderObj = values.get("order");
                        if (orderObj instanceof Number) {
                            order = ((Number) orderObj).intValue();
                        }

                        List<Map<String, Object>> itemsList = (List<Map<String, Object>>) values.get("items");
                        List<SavedItem> loadedItems = new ArrayList<>();
                        if (itemsList != null) {
                            for (Map<String, Object> itemData : itemsList) {
                                loadedItems.add(SavedItem.fromMap(itemData));
                            }
                        }

                        long cooldown = 0;
                        Object cooldownObj = values.get("cooldown");
                        if (cooldownObj instanceof Number) {
                            cooldown = ((Number) cooldownObj).longValue();
                        }

                        Kit kit = new Kit(name, loadedItems, cooldown);
                        kit.displayName = displayName;
                        kit.permissionKey = permissionKey;
                        kit.order = order;
                        kits.put(name.toLowerCase(), kit);

                    } catch (Exception ex) {
                        System.err.println("[XqediiCore] Failed to load individual kit: " + entry.getKey());
                        ex.printStackTrace();
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("[XqediiCore] Critical error loading kits.yml!");
            e.printStackTrace();
        }
    }

    public void saveKits() {
        if (kits.isEmpty() && kitsFile.exists() && kitsFile.length() > 10) {
            return;
        }

        Map<String, Object> root = new LinkedHashMap<>();
        for (Kit kit : kits.values()) {
            Map<String, Object> kitData = new LinkedHashMap<>();

            if (kit.displayName != null && !kit.displayName.trim().isEmpty()) {
                kitData.put("displayName", kit.displayName);
            }
            if (kit.permissionKey != null && !kit.permissionKey.trim().isEmpty()) {
                kitData.put("permissionKey", kit.permissionKey);
            }
            if (kit.order != null) {
                kitData.put("order", kit.order);
            }

            kitData.put("cooldown", kit.cooldown);

            List<Map<String, Object>> itemsList = new ArrayList<>();
            for (SavedItem item : kit.items) {
                itemsList.add(item.toMap());
            }
            kitData.put("items", itemsList);

            root.put(kit.name.toLowerCase(), kitData);
        }
        writeYaml(kitsFile, root);
    }

    public void createKit(String name, java.util.List<SavedItem> items) {
        kits.put(name.toLowerCase(), new Kit(name, items, 3600));
        saveKits();
    }
    public java.util.Collection<Kit> getKits() {
        return kits.values();
    }
    public void deleteKit(String name) {
        kits.remove(name.toLowerCase());
        saveKits();
    }

    public Kit getKit(String name) {
        return kits.get(name.toLowerCase());
    }

    public Collection<String> getKitNames() {
        return kits.keySet();
    }

    public static class Kit {
        public String name;
        public java.util.List<SavedItem> items;
        public long cooldown;

        /**
         * Optional display label used in GUIs. If null/blank, the GUI will derive a
         * title from {@link #name}.
         */
        public String displayName;

        /**
         * Optional permission key for kit access.
         *
         * The GUI checks: xqediicore.kitaccess.<permissionKey>
         * If null/blank, defaults to {@link #name}.
         */
        public String permissionKey;

        /**
         * Optional sort order for GUI display. Lower = earlier.
         * If null, the GUI falls back to legacy tier ordering.
         */
        public Integer order;

        public Kit(String name, java.util.List<SavedItem> items, long cooldown) {
            this.name = name;
            this.items = items;
            this.cooldown = cooldown;
        }

        public Kit(String name) {
            this.name = name;
            this.items = new java.util.ArrayList<>();
            this.cooldown = 0;
        }
    }

    public static class SavedItem {
        public String material;
        public int amount;

        public SavedItem(String material, int amount) {
            this.material = material;
            this.amount = amount;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("material", material);
            map.put("amount", amount);
            return map;
        }

        public static SavedItem fromMap(Map<String, Object> map) {
            return new SavedItem(
                    (String) map.get("material"),
                    (int) map.get("amount")
            );
        }
    }


    private final File configFile = new File(ROOT_FOLDER, "config.yml");
    private final Map<String, Object> config = new ConcurrentHashMap<>();
    @SuppressWarnings("unchecked")
    public void loadConfig() {
        if (!configFile.exists()) {
            createDefaultConfig();
            return;
        }
        try (FileInputStream is = new FileInputStream(configFile)) {
            Map<String, Object> data = yaml.load(is);
            config.clear();
            if (data != null) {
                config.putAll(data);

                this.ranksEnabled = (boolean) data.getOrDefault("enable-ranks-system", true);

                if (data.containsKey("jobs")) {
                    Map<String, Object> jobsMap = (Map<String, Object>) data.get("jobs");
                    for (Map.Entry<String, Object> entry : jobsMap.entrySet()) {
                        if (entry.getValue() instanceof Number) {
                            jobRates.put(entry.getKey().toLowerCase(), ((Number) entry.getValue()).doubleValue());
                        }
                    }
                }

                if (data.containsKey("afk-area")) {
                    Map<String, Object> afkData = (Map<String, Object>) data.get("afk-area");
                    afkConfig.timeSeconds = (int) afkData.getOrDefault("time", 600);

                    if (afkData.containsKey("region-name")) {
                        afkConfig.regionName = (String) afkData.get("region-name");
                    }

                    if (afkData.containsKey("no-reward-message")) {
                        afkConfig.noRewardMessage = (String) afkData.get("no-reward-message");
                    }

                    afkConfig.drops.clear();
                    if (afkData.containsKey("drops")) {
                        Map<String, Object> dropsMap = (Map<String, Object>) afkData.get("drops");
                        for (Map.Entry<String, Object> entry : dropsMap.entrySet()) {
                            Map<String, Object> dropData = (Map<String, Object>) entry.getValue();
                            double chance = 0;
                            Object chanceObj = dropData.get("chance");
                            if (chanceObj instanceof Number) chance = ((Number) chanceObj).doubleValue();

                            String cmd = (String) dropData.getOrDefault("command", "");
                            String msg = (String) dropData.getOrDefault("message", "&aYou received a reward!");

                            afkConfig.drops.add(new AfkDrop(entry.getKey(), chance, cmd, msg));
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void reloadAll() {
        loadConfig();
        reloadRanks();

        loadKits();
        loadWarps();
        loadSpawn();
        loadRegions();

        loadBlockParticles();
        loadCrates();
        loadNPCs();

        dev.xqedii.xqediicore.holograms.HologramEntityUtil.despawnAll();
        dev.xqedii.xqediicore.holograms.HologramManager.clear();
        dev.xqedii.xqediicore.holograms.HologramSerializer.loadAll();
        for (dev.xqedii.xqediicore.holograms.HologramData data : dev.xqedii.xqediicore.holograms.HologramManager.getHolograms().values()) {
            dev.xqedii.xqediicore.holograms.HologramEntityUtil.spawnHologram(data);
        }
    }
    public void saveConfig() {
        writeYaml(configFile, config);
    }

    private void createDefaultConfig() {
        config.clear();

        config.put("enable-ranks-system", true);

        Map<String, Double> jobsMap = new LinkedHashMap<>();
        jobsMap.put("miner", 0.10);
        jobsMap.put("builder", 0.15);
        jobsMap.put("explorer", 0.05);
        config.put("jobs", jobsMap);

        Map<String, Object> spawnConfig = new java.util.LinkedHashMap<>();
        spawnConfig.put("teleport-on-first-join", true);
        spawnConfig.put("teleport-on-join", true);
        spawnConfig.put("teleport-on-respawn", true);

        config.put("spawn", spawnConfig);

        config.put("broadcast-join-message", false);

        Map<String, Object> rtpConfig = new LinkedHashMap<>();
        rtpConfig.put("world", "default");
        rtpConfig.put("cooldown-seconds", 30);

        Map<String, Object> borderConfig = new LinkedHashMap<>();
        borderConfig.put("world-border", 15000);
        rtpConfig.put("border", borderConfig);

        Map<String, Integer> ranges = new LinkedHashMap<>();
        ranges.put("default", 1000);
        ranges.put("gold", 2500);
        ranges.put("emerald", 5000);

        rtpConfig.put("ranges", ranges);
        config.put("rtp", rtpConfig);

        Map<String, Object> afkMap = new LinkedHashMap<>();
        afkMap.put("time", 600);

        Map<String, Object> dropsMap = new LinkedHashMap<>();
        Map<String, Object> exampleDrop = new LinkedHashMap<>();
        exampleDrop.put("chance", 20);
        exampleDrop.put("command", "admincrate key give %player% Survival 1");
        exampleDrop.put("message", "&aYou received 1x Survival Key!");
        dropsMap.put("ExampleReward", exampleDrop);

        afkMap.put("drops", dropsMap);
        config.put("afk-area", afkMap);

        saveConfig();
    }
    public boolean hasPlayedBefore(String uuid) {
        File userFile = new File(USERDATA_FOLDER, uuid + ".yml");
        return userFile.exists();
    }
    public boolean isRanksEnabled() {
        return ranksEnabled;
    }

    public double getJobRate(String jobName) {
        return jobRates.getOrDefault(jobName.toLowerCase(), 0.1);
    }

    @SuppressWarnings("unchecked")
    public boolean getConfigBoolean(String path) {
        if (!path.contains(".")) {
            Object val = config.get(path);
            return val instanceof Boolean ? (Boolean) val : false;
        }

        String[] parts = path.split("\\.");
        Map<String, Object> currentMap = config;

        for (int i = 0; i < parts.length - 1; i++) {
            Object obj = currentMap.get(parts[i]);
            if (obj instanceof Map) {
                currentMap = (Map<String, Object>) obj;
            } else {
                return false;
            }
        }

        Object val = currentMap.get(parts[parts.length - 1]);
        return val instanceof Boolean ? (Boolean) val : false;
    }
    public static class BlockParticle {
        public String id;
        public SavedLocation location;
        public String particleName;
        public double interval;
        public transient long lastSpawnTime = 0;

        public BlockParticle(String id, SavedLocation location, String particleName, double interval) {
            this.id = id;
            this.location = location;
            this.particleName = particleName;
            this.interval = interval;
        }
    }
    @SuppressWarnings("unchecked")
    public void loadBlockParticles() {
        if (!particlesFile.exists()) return;
        try (FileInputStream is = new FileInputStream(particlesFile)) {
            Map<String, Object> data = yaml.load(is);
            blockParticles.clear();
            if (data != null) {
                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    String id = entry.getKey();
                    Map<String, Object> val = (Map<String, Object>) entry.getValue();

                    SavedLocation loc = SavedLocation.fromMap((Map<String, Object>) val.get("location"));
                    String pName = (String) val.getOrDefault("particleName", "Potion_Signature_Burst");
                    double interval = ((Number) val.getOrDefault("interval", 1.0)).doubleValue();

                    blockParticles.put(id.toLowerCase(), new BlockParticle(id, loc, pName, interval));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void saveBlockParticles() {
        new File(ROOT_FOLDER + "/particles").mkdirs();
        Map<String, Object> root = new LinkedHashMap<>();
        for (BlockParticle bp : blockParticles.values()) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("location", bp.location.toMap());
            data.put("particleName", bp.particleName);
            data.put("interval", bp.interval);
            root.put(bp.id, data);
        }
        writeYaml(particlesFile, root);
    }

    public void createBlockParticle(String id, SavedLocation loc) {
        blockParticles.put(id.toLowerCase(), new BlockParticle(id, loc, "Potion_Signature_Burst", 1.0));
        saveBlockParticles();
    }

    public void removeBlockParticle(String id) {
        blockParticles.remove(id.toLowerCase());
        saveBlockParticles();
    }

    public BlockParticle getBlockParticle(String id) {
        return blockParticles.get(id.toLowerCase());
    }

    public Collection<BlockParticle> getBlockParticles() {
        return blockParticles.values();
    }

    public static class WorldData {
        public String type;
        public Map<String, Boolean> gamerules = new HashMap<>();

        public WorldData(String type) {
            this.type = type;
            this.gamerules.put("doDaylightCycle", true);
            this.gamerules.put("doWeatherCycle", true);
        }
    }
    public void setGamerule(String worldName, String rule, boolean value) {
        WorldData data = createdWorlds.get(worldName);
        if (data == null) {
            data = new WorldData("NORMAL");
            createdWorlds.put(worldName, data);
        }

        data.gamerules.put(rule, value);
        saveWorlds();
    }

    public boolean getGamerule(String worldName, String rule) {
        WorldData data = createdWorlds.get(worldName);
        if (data == null) return true;
        return data.gamerules.getOrDefault(rule, true);
    }

    @SuppressWarnings("unchecked")
    public int getRtpRange(String type) {
        try {
            Map<String, Object> rtp = (Map<String, Object>) config.get("rtp");
            Map<String, Object> ranges = (Map<String, Object>) rtp.get("ranges");
            Object val = ranges.get(type);
            return val instanceof Number ? ((Number) val).intValue() : 1000;
        } catch (Exception e) {
            return 1000;
        }
    }

    @SuppressWarnings("unchecked")
    public String getRtpWorld() {
        try {
            Map<String, Object> rtp = (Map<String, Object>) config.get("rtp");
            return (String) rtp.getOrDefault("world", "default");
        } catch (Exception e) { return "default"; }
    }

    @SuppressWarnings("unchecked")
    public int getRtpCooldown() {
        try {
            Map<String, Object> rtp = (Map<String, Object>) config.get("rtp");
            Object val = rtp.get("cooldown-seconds");
            return val instanceof Number ? ((Number) val).intValue() : 30;
        } catch (Exception e) { return 30; }
    }

    @SuppressWarnings("unchecked")
    public int getWorldBorder() {
        try {
            Map<String, Object> rtp = (Map<String, Object>) config.get("rtp");
            Map<String, Object> border = (Map<String, Object>) rtp.get("border");
            Object val = border.get("world-border");
            return val instanceof Number ? ((Number) val).intValue() : 15000;
        } catch (Exception e) {
            return 15000;
        }
    }

    @SuppressWarnings("unchecked")
    public void loadCrates() {
        if (!cratesFolder.exists()) {
            cratesFolder.mkdirs();
            return;
        }

        File[] files = cratesFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;

        crates.clear();

        for (File file : files) {
            try (FileInputStream is = new FileInputStream(file)) {
                Map<String, Object> data = yaml.load(is);
                if (data == null) continue;

                String id = file.getName().replace(".yml", "");

                String displayName = (String) data.getOrDefault("name", id);

                SavedLocation loc = null;
                if (data.containsKey("location")) {
                    loc = SavedLocation.fromMap((Map<String, Object>) data.get("location"));
                }

                List<SavedItem> items = new ArrayList<>();
                if (data.containsKey("items")) {
                    List<Map<String, Object>> rawItems = (List<Map<String, Object>>) data.get("items");
                    for (Map<String, Object> itemMap : rawItems) {
                        items.add(SavedItem.fromMap(itemMap));
                    }
                }

                Crate crate = new Crate(id, displayName);
                crate.location = loc;
                crate.items = items;

                crates.put(id.toLowerCase(), crate);

            } catch (Exception e) {
                System.err.println("[XqediiCore] Error loading crate file: " + file.getName());
                e.printStackTrace();
            }
        }
    }

    public void saveCrates() {
        for (Crate crate : crates.values()) {
            saveCrate(crate);
        }
    }

    public void saveCrate(Crate crate) {
        if (!cratesFolder.exists()) cratesFolder.mkdirs();

        File file = new File(cratesFolder, crate.id + ".yml");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", crate.displayName);

        if (crate.location != null) {
            data.put("location", crate.location.toMap());
        }

        List<Map<String, Object>> itemsList = new ArrayList<>();
        for (SavedItem item : crate.items) {
            itemsList.add(item.toMap());
        }
        data.put("items", itemsList);

        writeYaml(file, data);
    }

    public void createCrate(String id) {
        Crate crate = new Crate(id, id);
        crates.put(id.toLowerCase(), crate);
        saveCrate(crate);
    }

    public void deleteCrate(String id) {
        crates.remove(id.toLowerCase());

        File file = new File(cratesFolder, id + ".yml");
        if (file.exists()) {
            file.delete();
        }
    }

    public Crate getCrate(String id) {
        return crates.get(id.toLowerCase());
    }

    public Collection<String> getCrateNames() {
        return crates.keySet();
    }

    public Crate getCrateAt(String world, int x, int y, int z) {
        for (Crate c : crates.values()) {
            if (c.location != null && c.location.world.equals(world)) {
                if ((int)c.location.x == x && (int)c.location.y == y && (int)c.location.z == z) {
                    return c;
                }
            }
        }
        return null;
    }

    public static class Crate {
        public String id;
        public String displayName;
        public SavedLocation location;
        public List<SavedItem> items = new ArrayList<>();

        public Crate(String id, String displayName) {
            this.id = id;
            this.displayName = displayName;
        }
    }

    public static class NPCData {
        public String name;
        public SavedLocation location;
        public String command;
        public String skin;

        public NPCData(String name, SavedLocation location, String skin) {
            this.name = name;
            this.location = location;
            this.skin = skin;
        }
    }


    private final File npcsFile = new File(ROOT_FOLDER, "npcs.yml");
    private final Map<String, NPCData> npcs = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    private void loadNPCs() {
        if (!npcsFile.exists()) return;
        try (FileInputStream is = new FileInputStream(npcsFile)) {
            Map<String, Object> data = yaml.load(is);
            npcs.clear();
            if (data != null) {
                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    String name = entry.getKey();
                    Map<String, Object> val = (Map<String, Object>) entry.getValue();

                    SavedLocation loc = SavedLocation.fromMap((Map<String, Object>) val.get("location"));
                    String skin = (String) val.getOrDefault("skin", "avatar:human_male");
                    String cmd = (String) val.getOrDefault("command", null);

                    NPCData npc = new NPCData(name, loc, skin);
                    npc.command = cmd;
                    npcs.put(name.toLowerCase(), npc);
                }
            }
            System.out.println("[XqediiCore] Loaded " + npcs.size() + " NPCs.");
        } catch (Exception e) { e.printStackTrace(); }
    }

    public void saveNPCs() {
        Map<String, Object> root = new LinkedHashMap<>();
        for (NPCData npc : npcs.values()) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("location", npc.location.toMap());
            data.put("skin", npc.skin);
            data.put("command", npc.command);
            root.put(npc.name.toLowerCase(), data);
        }
        writeYaml(npcsFile, root);
    }

    public void addNPC(String name, NPCData data) {
        npcs.put(name.toLowerCase(), data);
        saveNPCs();
    }

    public void removeNPC(String name) {
        npcs.remove(name.toLowerCase());
        saveNPCs();
    }

    public NPCData getNPC(String name) {
        return npcs.get(name.toLowerCase());
    }

    public Collection<NPCData> getAllNPCs() {
        return npcs.values();
    }

    @SuppressWarnings("unchecked")
    private void loadAuctions() {
        if (!auctionsFile.exists()) return;
        try (FileInputStream is = new FileInputStream(auctionsFile)) {
            Map<String, Object> data = yaml.load(is);
            auctions.clear();
            if (data != null) {
                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    auctions.put(entry.getKey(), AuctionItem.fromMap(entry.getKey(), (Map<String, Object>) entry.getValue()));
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    public void saveAuctions() {
        Map<String, Object> root = new LinkedHashMap<>();
        for (AuctionItem auction : auctions.values()) {
            root.put(auction.id, auction.toMap());
        }
        writeYaml(auctionsFile, root);
    }

    public void addAuction(AuctionItem item) {
        auctions.put(item.id, item);
        saveAuctions();
    }

    public void removeAuction(String id) {
        auctions.remove(id);
        saveAuctions();
    }

    public static class AfkConfig {
        public int timeSeconds = 600;
        public String regionName = "AFKArea";
        public String noRewardMessage = "&4Oh no! &cYou didn't get anything!";
        public List<AfkDrop> drops = new ArrayList<>();
    }

    public static class AfkDrop {
        public String name;
        public double chance;
        public String command;
        public String message;

        public AfkDrop(String name, double chance, String command, String message) {
            this.name = name;
            this.chance = chance;
            this.command = command;
            this.message = message;
        }
    }


    public static class AuctionItem {
        public String id;
        public String sellerUuid;
        public String sellerName;
        public double price;
        public long timestamp;
        public SavedItem item;

        public AuctionItem(String id, String sellerUuid, String sellerName, double price, long timestamp, SavedItem item) {
            this.id = id;
            this.sellerUuid = sellerUuid;
            this.sellerName = sellerName;
            this.price = price;
            this.timestamp = timestamp;
            this.item = item;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("sellerUuid", sellerUuid);
            map.put("sellerName", sellerName);
            map.put("price", price);
            map.put("timestamp", timestamp);
            map.put("item", item.toMap());
            return map;
        }

        public static AuctionItem fromMap(String id, Map<String, Object> map) {
            return new AuctionItem(
                    id,
                    (String) map.get("sellerUuid"),
                    (String) map.get("sellerName"),
                    ((Number) map.get("price")).doubleValue(),
                    ((Number) map.get("timestamp")).longValue(),
                    SavedItem.fromMap((Map<String, Object>) map.get("item"))
            );
        }
    }
}