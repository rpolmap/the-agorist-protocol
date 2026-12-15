package com.agoristprotocol.game;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public final class GameRuntime {
    public enum QuestStatus {
        LOCKED, AVAILABLE, ACTIVE, COMPLETED, FAILED
    }

    public record ItemDef(String id, String name, double baseValue, int maxStack, String category) {}
    public record ObjectiveDef(String id, String description, int required) {}
    public record QuestDef(String id, String title, int act, String description, String prerequisite,
                           double rewardXmr, int rewardXp, double rewardRep, double rewardCollapse,
                           String rewardItem, List<ObjectiveDef> objectives) {}
    public record QuestView(String id, String title, int act, String description, QuestStatus status, List<String> progressLines) {}
    public record RecipeDef(String id, String name, String outputId, int outputQty, Map<String, Integer> inputs) {}
    public record BusinessDef(String id, String name, String district, double baseCost, double baseDailyIncome) {}
    public record BusinessView(String id, String name, String district, int level, double dailyIncome, double nextCost) {}
    public record ContractDef(String id, String title, String zone, String description, double cost, double reward,
                              double heatDelta, double repDelta, double collapseDelta, String grantItem, String grantAsset, String completesQuest) {}
    public record DialogueChoice(String text, String nextId, String requiredFlag, double minXmr, double minRep,
                                 double xmrDelta, double goldDelta, double heatDelta, double repDelta, double collapseDelta,
                                 String setFlag, String startQuest, String progressQuest, String progressObjective, String grantItem, String contractId) {}
    public record DialogueNode(String id, String speaker, String text, List<DialogueChoice> choices) {}
    public record NpcContact(String id, String name, String role, String zone, float x, float y, String dialogueId) {}

    public static final int MAX_INVENTORY_CAPACITY = 40;
    public static final List<String> ZONES = List.of("underbelly", "mesh", "borderlands", "high_seas");
    private static final int SAVE_VERSION = 3;
    private static final GameRuntime INSTANCE = new GameRuntime();

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final Map<String, ItemDef> items = new LinkedHashMap<>();
    private final Map<String, QuestDef> quests = new LinkedHashMap<>();
    private final Map<String, RecipeDef> recipes = new LinkedHashMap<>();
    private final Map<String, BusinessDef> businesses = new LinkedHashMap<>();
    private final Map<String, ContractDef> contracts = new LinkedHashMap<>();
    private final Map<String, DialogueNode> dialogues = new LinkedHashMap<>();
    private final List<NpcContact> npcs = new ArrayList<>();

    private final Map<String, Integer> inventory = new LinkedHashMap<>();
    private final Map<String, Double> factionReputation = new LinkedHashMap<>();
    private final Map<String, Integer> questProgress = new LinkedHashMap<>();
    private final Set<String> flags = new LinkedHashSet<>();
    private final Set<String> discoveredDistricts = new LinkedHashSet<>();
    private final Set<String> completedQuests = new LinkedHashSet<>();
    private final Set<String> activeQuests = new LinkedHashSet<>();
    private final Set<String> assets = new LinkedHashSet<>();
    private final Map<String, Integer> businessLevels = new LinkedHashMap<>();
    private final Map<String, Integer> marketStock = new LinkedHashMap<>();
    private final Map<String, Integer> enemyHealth = new LinkedHashMap<>();

    private String location = "Docklands Container Market, New Veridia";
    private String zone = "underbelly";
    private double netWorthXmr = 42.0;
    private double goldGrams = 2.0;
    private double reputation = 50.0;
    private double heat = 5.0;
    private double collapseIndex = 0.0;
    private int health = 100;
    private int maxHealth = 100;
    private int xp = 0;
    private int level = 1;
    private int day = 1;
    private int worldTicks = 0;
    private String lastNotification = "02:13 // Rain over New Veridia Docklands. Speak with Vex or open [M].";

    private GameRuntime() {
        defineContent();
        resetNewGame();
    }

    public static GameRuntime get() {
        return INSTANCE;
    }

    public void resetNewGame() {
        lock.writeLock().lock();
        try {
            location = "Docklands Container Market, New Veridia";
            zone = "underbelly";
            netWorthXmr = 42.0;
            goldGrams = 2.0;
            reputation = 50.0;
            heat = 5.0;
            collapseIndex = 0.0;
            health = 100;
            maxHealth = 100;
            xp = 0;
            level = 1;
            day = 1;
            worldTicks = 0;

            inventory.clear();
            inventory.put("encrypted_phone", 1);
            inventory.put("medical_filters", 2);
            inventory.put("ration_pack", 3);
            inventory.put("scrap_metal", 4);
            inventory.put("copper_wire", 2);
            inventory.put("clean_water", 2);

            flags.clear();
            discoveredDistricts.clear();
            discoveredDistricts.add("underbelly");
            completedQuests.clear();
            activeQuests.clear();
            activeQuests.add("first_exchange");
            assets.clear();
            businessLevels.clear();
            questProgress.clear();

            factionReputation.clear();
            factionReputation.put("free_exchange", 50.0);
            factionReputation.put("ghostline", 45.0);
            factionReputation.put("iron_meridian", 40.0);
            factionReputation.put("helix", 20.0);
            factionReputation.put("ghd", 10.0);

            marketStock.clear();
            for (String id : items.keySet()) {
                marketStock.put(id, 8);
            }

            enemyHealth.clear();
            enemyHealth.put("ghd_sweeper", 45);
            enemyHealth.put("helix_enforcer", 70);

            lastNotification = "02:13 // Rain over New Veridia Docklands. Press [E] near Vex or [M] for Field Menu.";
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void defineContent() {
        addItem("medical_filters", "Medical Filters", 4.0, 16, "medical");
        addItem("clean_water", "Clean Water", 2.0, 16, "supply");
        addItem("scrap_metal", "Scrap Metal", 2.0, 32, "material");
        addItem("circuit_board", "Circuit Board", 6.0, 16, "material");
        addItem("encrypted_phone", "Encrypted Phone", 3.0, 8, "tool");
        addItem("relay_parts", "Relay Parts", 7.0, 12, "material");
        addItem("ration_pack", "Ration Pack", 3.0, 16, "supply");
        addItem("untaxed_crate", "Untaxed Cargo Crate", 10.0, 8, "contraband");
        addItem("repair_kit", "Repair Kit", 5.0, 12, "tool");
        addItem("field_medicine", "Field Medicine", 8.0, 10, "medical");
        addItem("copper_wire", "Copper Wire", 2.5, 32, "material");
        addItem("relay_key", "One-Use Relay Key", 6.0, 10, "tool");
        addItem("weapon_parts", "Defense Hardware", 9.0, 8, "contraband");
        addItem("fuel_canister", "Fuel Canister", 4.5, 12, "supply");
        addItem("contraband_electronics", "Contraband Electronics", 12.0, 8, "contraband");

        businesses.put("clinic", new BusinessDef("clinic", "Clinic Cooperative", "underbelly", 25.0, 2.5));
        businesses.put("salvage", new BusinessDef("salvage", "Salvage Yard", "underbelly", 40.0, 4.0));
        businesses.put("market", new BusinessDef("market", "Night Market Stall", "underbelly", 55.0, 5.5));
        businesses.put("workshop", new BusinessDef("workshop", "Repair Workshop", "borderlands", 70.0, 7.0));

        addRecipe("craft_relay_parts", "Assemble Relay Parts", "relay_parts", 1, Map.of("circuit_board", 1, "copper_wire", 2));
        addRecipe("craft_field_med", "Pack Field Medicine", "field_medicine", 1, Map.of("medical_filters", 1, "clean_water", 1));
        addRecipe("craft_repair_kit", "Build Repair Kit", "repair_kit", 1, Map.of("scrap_metal", 2, "copper_wire", 1));
        addRecipe("craft_encrypted_phone", "Flash Encrypted Phone", "encrypted_phone", 1, Map.of("circuit_board", 1, "relay_key", 1));
        addRecipe("craft_defense_hw", "Machine Defense Hardware", "weapon_parts", 1, Map.of("scrap_metal", 2, "repair_kit", 1));

        addQuest(new QuestDef("first_exchange", "The First Exchange", 1,
            "Complete an off-ledger exchange or smuggle a GPU crate past GHD checkpoints.",
            null, 8.0, 35, 3.0, 1.5, "relay_key",
            List.of(new ObjectiveDef("exchange", "Complete an off-ledger trade or GPU run", 1))));
        addQuest(new QuestDef("signal_static", "A Signal in the Static", 1,
            "Establish a local mesh relay and link the Underbelly to the Mesh.",
            null, 12.0, 50, 5.0, 2.5, "encrypted_phone",
            List.of(new ObjectiveDef("relay", "Deploy mesh relay or reach The Mesh", 1))));
        addQuest(new QuestDef("water_price", "Water Has a Price", 1,
            "Supply Mara's clinic cooperative with medical filters and clean water.",
            null, 5.0, 40, 6.0, 2.0, "field_medicine",
            List.of(new ObjectiveDef("clinic", "Support the clinic cooperative", 1))));
        addQuest(new QuestDef("private_roads", "Roads Without Permission", 2,
            "Seed a private delivery route in the Borderlands free of GHD tolls.",
            "first_exchange", 18.0, 75, 7.0, 4.0, "fuel_canister",
            List.of(new ObjectiveDef("route", "Fund a private delivery route", 1))));
        addQuest(new QuestDef("arbitration", "A Better Court", 2,
            "Charter a trusted Dispute Resolution Organization (DRO) with transparent rules.",
            "first_exchange", 20.0, 85, 8.0, 5.0, null,
            List.of(new ObjectiveDef("dro", "Charter a DRO (requires 55 Rep)", 1))));
        addQuest(new QuestDef("neighbourhood_watch", "Mutual Defence", 3,
            "Fund a civilian-consent mutual defense charter bound by strict NAP rules.",
            "arbitration", 10.0, 100, 8.0, 6.0, "weapon_parts",
            List.of(new ObjectiveDef("defense", "Establish mutual defense (requires 60 Rep)", 1))));
        addQuest(new QuestDef("open_seas", "A Platform of Our Own", 4,
            "Secure an offshore seastead stake or mesh satellite uplink beyond GHD reach.",
            "neighbourhood_watch", 25.0, 130, 10.0, 8.0, "contraband_electronics",
            List.of(new ObjectiveDef("seastead", "Establish high-seas/orbital infrastructure", 1))));
        addQuest(new QuestDef("global_nap", "The Global NAP Protocol", 5,
            "Ratify the Global NAP Protocol to complete the Great Unbundling.",
            "open_seas", 50.0, 200, 15.0, 15.0, null,
            List.of(new ObjectiveDef("nap_compact", "Ratify Global NAP Protocol", 1))));

        contracts.put("gpu_run", new ContractDef("gpu_run", "Legacy GPU Smuggling", "underbelly",
            "Move an untaxed GPU crate through Docklands freight lanes.", 0.0, 15.0, 12.0, 3.0, 1.5,
            "untaxed_crate", "Smuggled GPU Rig", "first_exchange"));
        contracts.put("mesh_relay", new ContractDef("mesh_relay", "Build a Mesh Relay", "underbelly",
            "Fund a low-power relay linking the Docklands to Ghostline.", 12.0, 0.0, 3.0, 5.0, 2.0,
            "relay_key", "Encrypted Mesh Relay", "signal_static"));
        contracts.put("clinic_supply", new ContractDef("clinic_supply", "Supply the Clinic", "underbelly",
            "Deliver filters and clean water to Mara's cooperative clinic.", 8.0, 0.0, 0.0, 6.0, 1.5,
            "clean_water", "Clinic Supply Partnership", "water_price"));
        contracts.put("delivery", new ContractDef("delivery", "Launch a Free Delivery Route", "borderlands",
            "Seed a voluntary courier route across Free Territory 7.", 15.0, 18.0, 4.0, 5.0, 3.0,
            null, "Private Delivery Route", "private_roads"));
        contracts.put("arbitration", new ContractDef("arbitration", "Charter a DRO", "borderlands",
            "Fund an independent dispute-resolution charter backed by reputation.", 20.0, 8.0, 2.0, 8.0, 3.0,
            null, "DRO Charter", "arbitration"));
        contracts.put("security", new ContractDef("security", "Mutual Defence Contract", "borderlands",
            "Fund a consent-bound community protection charter.", 22.0, 0.0, 6.0, 7.0, 3.0,
            "weapon_parts", "Private Defence Contract", "neighbourhood_watch"));
        contracts.put("seastead", new ContractDef("seastead", "Pelagic Platform Stake", "high_seas",
            "Acquire a cooperative stake in offshore Pelagic Station.", 30.0, 0.0, 2.0, 6.0, 4.0,
            null, "Pelagic Seastead Stake", "open_seas"));
        contracts.put("satellite", new ContractDef("satellite", "Mesh Satellite Uplink", "high_seas",
            "Launch an orbital packet uplink bypassing GHD firewalls.", 35.0, 12.0, 5.0, 8.0, 4.0,
            "contraband_electronics", "Satellite Uplink", "open_seas"));
        contracts.put("global_nap", new ContractDef("global_nap", "Ratify the Global NAP", "high_seas",
            "Unite voluntary networks under the Global NAP Protocol.", 25.0, 50.0, 0.0, 12.0, 5.0,
            null, "Global NAP Protocol", "global_nap"));

        npcs.add(new NpcContact("vex", "Vex", "Cypherpunk Broker", "underbelly", 19.5f, 19.5f, "vex_intro"));
        npcs.add(new NpcContact("mara", "Mara", "Clinic Cooperative", "underbelly", 28.0f, 22.0f, "mara_clinic"));
        npcs.add(new NpcContact("ada", "Ada", "Ghostline Nodekeeper", "mesh", 24.0f, 20.0f, "ghostline_contact"));
        npcs.add(new NpcContact("ivo", "Ivo", "Charter Arbitrator", "borderlands", 26.0f, 18.0f, "borderlands_contact"));
        npcs.add(new NpcContact("sol", "Sol", "Pelagic Engineer", "high_seas", 22.0f, 18.0f, "pelagic_contact"));

        dialogues.put("vex_intro", new DialogueNode("vex_intro", "VEX // CYPHERPUNK BROKER",
            "New Veridia. Docklands. 02:13, 2038. Rain lashes the shipping containers while GHD biometric sweeps patrol the quay. \"Every CBDC transfer is logged and taxed. Let's build voluntary exchanges outside their reach.\"",
            List.of(
                new DialogueChoice("\"Show me the first openings.\"", "vex_offer", null, 0, 0, 0, 0, 0, 2.0, 0, "met_vex", null, null, null, null, null),
                new DialogueChoice("\"Not interested.\"", "vex_bye", null, 0, 0, 0, 0, 0, -2.0, 0, "met_vex", null, null, null, null, null)
            )));
        dialogues.put("vex_offer", new DialogueNode("vex_offer", "VEX",
            "Pick an opening play: smuggle a legacy GPU crate, fund a Ghostline mesh relay, or supply Mara's clinic.",
            List.of(
                new DialogueChoice("Take GPU Smuggling Contract (+15 XMR-X, +12% Heat)", "END", null, 0, 0, 0, 0, 0, 0, 0, null, null, null, null, null, "gpu_run"),
                new DialogueChoice("Fund Mesh Relay (-12 XMR-X, +2.0% Collapse)", "END", null, 12.0, 0, 0, 0, 0, 0, 0, null, null, null, null, null, "mesh_relay"),
                new DialogueChoice("Supply Clinic Cooperative (-8 XMR-X, +6 Rep)", "END", null, 8.0, 0, 0, 0, 0, 0, 0, null, null, null, null, null, "clinic_supply"),
                new DialogueChoice("Leave for now.", "END", null, 0, 0, 0, 0, 0, 0, 0, null, null, null, null, null, null)
            )));
        dialogues.put("vex_bye", new DialogueNode("vex_bye", "VEX",
            "Keep your keys offline. Press [M] to open the Field Menu anytime.",
            List.of(new DialogueChoice("\"Alright.\"", "END", null, 0, 0, 0, 0, 0, 0, 0, null, null, null, null, null, null))));
        dialogues.put("mara_clinic", new DialogueNode("mara_clinic", "MARA // CLINIC COOPERATIVE",
            "The state clinic checks social credit before treating a fever. Our cooperative runs on voluntary aid and off-ledger XMR-X.",
            List.of(
                new DialogueChoice("Donate 5 XMR-X (+4 Rep, +1.5% Collapse)", "END", null, 5.0, 0, -5.0, 0, 0, 4.0, 1.5, "clinic_supported", "water_price", "water_price", "clinic", null, null),
                new DialogueChoice("Negotiate partnership (requires 55 Rep)", "END", null, 0, 55.0, 0, 0, 0, 3.0, 1.0, "clinic_contact", null, null, null, "field_medicine", null),
                new DialogueChoice("\"Stay safe, Mara.\"", "END", null, 0, 0, 0, 0, 0, 0, 0, null, null, null, null, null, null)
            )));
        dialogues.put("ghostline_contact", new DialogueNode("ghostline_contact", "ADA // GHOSTLINE NODEKEEPER",
            "The Mesh keeps packets encrypted and resilient against GHD censorship. Keep your nodes patched and your NAP intact.",
            List.of(
                new DialogueChoice("Fund relay reserve (-10 XMR-X, +3 Rep, +1.5% Collapse)", "END", null, 10.0, 0, -10.0, 0, 0, 3.0, 1.5, "ghostline_trusted", "signal_static", "signal_static", "relay", "relay_key", null),
                new DialogueChoice("\"Disconnect.\"", "END", null, 0, 0, 0, 0, 0, 0, 0, null, null, null, null, null, null)
            )));
        dialogues.put("borderlands_contact", new DialogueNode("borderlands_contact", "IVO // CHARTER ARBITRATOR (DRO)",
            "Competing DROs enforce contracts through reputation and escrow rather than state coercion.",
            List.of(
                new DialogueChoice("Pledge 8 XMR-X to arbitration reserve (+4 Rep)", "END", null, 8.0, 0, -8.0, 0, 0, 4.0, 1.5, "arbitration_reserve", "arbitration", "arbitration", "dro", null, null),
                new DialogueChoice("\"Step back.\"", "END", null, 0, 0, 0, 0, 0, 0, 0, null, null, null, null, null, null)
            )));
        dialogues.put("pelagic_contact", new DialogueNode("pelagic_contact", "SOL // PELAGIC ENGINEER",
            "Offshore platforms host untaxed compute and maritime relays out of GHD tax reach.",
            List.of(
                new DialogueChoice("Invest 10 XMR-X in platform stability (+3 Rep)", "END", null, 10.0, 0, -10.0, 0, 0, 3.0, 1.5, "pelagic_stake", "open_seas", "open_seas", "seastead", null, null),
                new DialogueChoice("\"End link.\"", "END", null, 0, 0, 0, 0, 0, 0, 0, null, null, null, null, null, null)
            )));
    }

    private void addItem(String id, String name, double baseValue, int maxStack, String category) {
        items.put(id, new ItemDef(id, name, baseValue, maxStack, category));
    }

    private void addQuest(QuestDef q) {
        quests.put(q.id(), q);
    }

    private void addRecipe(String id, String name, String outId, int outQty, Map<String, Integer> inputs) {
        recipes.put(id, new RecipeDef(id, name, outId, outQty, inputs));
    }

    public ItemDef requireItem(String id) {
        ItemDef def = items.get(id);
        if (def == null) throw new IllegalArgumentException("Unknown item: " + id);
        return def;
    }

    public QuestDef requireQuest(String id) {
        QuestDef q = quests.get(id);
        if (q == null) throw new IllegalArgumentException("Unknown quest: " + id);
        return q;
    }

    public String itemName(String id) {
        ItemDef d = items.get(id);
        return d != null ? d.name() : id;
    }

    public Map<String, ItemDef> items() {
        lock.readLock().lock();
        try { return Collections.unmodifiableMap(new LinkedHashMap<>(items)); }
        finally { lock.readLock().unlock(); }
    }

    public Map<String, Integer> inventory() {
        lock.readLock().lock();
        try { return Collections.unmodifiableMap(new LinkedHashMap<>(inventory)); }
        finally { lock.readLock().unlock(); }
    }

    public int itemCount(String id) {
        lock.readLock().lock();
        try { return inventory.getOrDefault(id, 0); }
        finally { lock.readLock().unlock(); }
    }

    public int carriedCount() {
        lock.readLock().lock();
        try {
            int total = 0;
            for (int v : inventory.values()) total += Math.max(0, v);
            return total;
        } finally { lock.readLock().unlock(); }
    }

    public boolean hasCapacity(String itemId, int amount) {
        if (amount <= 0) return false;
        ItemDef def = requireItem(itemId);
        lock.readLock().lock();
        try {
            int currentTotal = 0;
            for (int v : inventory.values()) currentTotal += Math.max(0, v);
            int currentStack = inventory.getOrDefault(itemId, 0);
            return currentTotal + amount <= MAX_INVENTORY_CAPACITY && currentStack + amount <= def.maxStack();
        } finally { lock.readLock().unlock(); }
    }

    private void addItemInternal(String id, int amount) {
        ItemDef def = requireItem(id);
        if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");
        int total = 0;
        for (int v : inventory.values()) total += Math.max(0, v);
        int current = inventory.getOrDefault(id, 0);
        if (total + amount > MAX_INVENTORY_CAPACITY || current + amount > def.maxStack()) {
            throw new IllegalStateException("Insufficient inventory capacity for " + id);
        }
        inventory.put(id, current + amount);
    }

    private boolean removeItemInternal(String id, int amount) {
        if (amount <= 0) return false;
        int current = inventory.getOrDefault(id, 0);
        if (current < amount) return false;
        int next = current - amount;
        if (next == 0) inventory.remove(id);
        else inventory.put(id, next);
        return true;
    }

    public double contrabandValue() {
        lock.readLock().lock();
        try {
            double total = 0.0;
            for (Map.Entry<String, Integer> e : inventory.entrySet()) {
                ItemDef def = items.get(e.getKey());
                if (def != null && "contraband".equals(def.category())) {
                    total += def.baseValue() * e.getValue();
                }
            }
            return Math.round(total * 10.0) / 10.0;
        } finally { lock.readLock().unlock(); }
    }

    public double price(String id) {
        lock.readLock().lock();
        try { return priceInternal(id); }
        finally { lock.readLock().unlock(); }
    }

    private double priceInternal(String id) {
        ItemDef def = requireItem(id);
        int stock = marketStock.getOrDefault(id, 8);
        double scarcity = Math.clamp(1.7 - stock * 0.08, 0.55, 2.0);
        double cycle = 1.0 + ((day + id.length()) % 5) * 0.035;
        return Math.round(def.baseValue() * scarcity * cycle * 10.0) / 10.0;
    }

    public Map<String, Double> marketSnapshot() {
        lock.readLock().lock();
        try {
            Map<String, Double> snap = new LinkedHashMap<>();
            for (String id : items.keySet()) snap.put(id, priceInternal(id));
            return Collections.unmodifiableMap(snap);
        } finally { lock.readLock().unlock(); }
    }

    public int marketStock(String id) {
        lock.readLock().lock();
        try { return marketStock.getOrDefault(id, 0); }
        finally { lock.readLock().unlock(); }
    }

    public boolean buy(String itemId, int quantity) {
        if (quantity <= 0 || !items.containsKey(itemId)) return false;
        lock.writeLock().lock();
        try {
            int stock = marketStock.getOrDefault(itemId, 0);
            double unitPrice = priceInternal(itemId);
            double cost = Math.round(unitPrice * quantity * 10.0) / 10.0;
            if (stock < quantity || netWorthXmr < cost) {
                lastNotification = "Trade failed: insufficient XMR-X or market stock.";
                return false;
            }
            ItemDef def = items.get(itemId);
            int total = 0;
            for (int v : inventory.values()) total += Math.max(0, v);
            int cur = inventory.getOrDefault(itemId, 0);
            if (total + quantity > MAX_INVENTORY_CAPACITY || cur + quantity > def.maxStack()) {
                lastNotification = "Trade failed: inventory capacity full.";
                return false;
            }
            netWorthXmr = Math.round((netWorthXmr - cost) * 10.0) / 10.0;
            marketStock.put(itemId, stock - quantity);
            addItemInternal(itemId, quantity);
            changeHeatInternal(0.5 * quantity);
            lastNotification = "Bought " + quantity + "x " + def.name() + " (" + cost + " XMR-X).";
            return true;
        } finally { lock.writeLock().unlock(); }
    }

    public boolean sell(String itemId, int quantity) {
        if (quantity <= 0 || !items.containsKey(itemId)) return false;
        lock.writeLock().lock();
        try {
            if (!removeItemInternal(itemId, quantity)) {
                lastNotification = "Sale failed: not enough items.";
                return false;
            }
            double proceeds = Math.round(priceInternal(itemId) * quantity * 0.75 * 10.0) / 10.0;
            netWorthXmr = Math.round((netWorthXmr + proceeds) * 10.0) / 10.0;
            marketStock.put(itemId, Math.min(25, marketStock.getOrDefault(itemId, 0) + quantity));
            if (!completedQuests.contains("first_exchange")) {
                progressInternal("first_exchange", "exchange", 1);
            }
            lastNotification = "Sold " + quantity + "x " + items.get(itemId).name() + " for +" + proceeds + " XMR-X.";
            return true;
        } finally { lock.writeLock().unlock(); }
    }

    public List<RecipeDef> recipes() {
        return List.copyOf(recipes.values());
    }

    public boolean craft(String recipeId) {
        RecipeDef r = recipes.get(recipeId);
        if (r == null) return false;
        lock.writeLock().lock();
        try {
            for (Map.Entry<String, Integer> req : r.inputs().entrySet()) {
                if (inventory.getOrDefault(req.getKey(), 0) < req.getValue()) {
                    lastNotification = "Missing ingredients for " + r.name() + ".";
                    return false;
                }
            }
            int total = 0;
            for (int v : inventory.values()) total += Math.max(0, v);
            int netDelta = r.outputQty();
            for (int reqQty : r.inputs().values()) netDelta -= reqQty;
            ItemDef outDef = requireItem(r.outputId());
            int curOut = inventory.getOrDefault(r.outputId(), 0);
            if (total + netDelta > MAX_INVENTORY_CAPACITY || curOut + r.outputQty() > outDef.maxStack()) {
                lastNotification = "Not enough inventory space to craft " + r.name() + ".";
                return false;
            }
            for (Map.Entry<String, Integer> req : r.inputs().entrySet()) {
                removeItemInternal(req.getKey(), req.getValue());
            }
            addItemInternal(r.outputId(), r.outputQty());
            addXpInternal(15);
            lastNotification = "Crafted " + r.outputQty() + "x " + outDef.name() + ".";
            return true;
        } finally { lock.writeLock().unlock(); }
    }

    public boolean useItem(String id) {
        lock.writeLock().lock();
        try {
            if (health >= maxHealth) {
                lastNotification = "Already at full health.";
                return false;
            }
            int heal = switch (id) {
                case "clean_water" -> 4;
                case "ration_pack" -> 12;
                case "field_medicine" -> 45;
                default -> 0;
            };
            if (heal <= 0) {
                lastNotification = itemName(id) + " cannot be consumed directly.";
                return false;
            }
            if (!removeItemInternal(id, 1)) {
                lastNotification = "No " + itemName(id) + " in inventory.";
                return false;
            }
            health = Math.min(maxHealth, health + heal);
            lastNotification = "Used " + itemName(id) + " (+" + heal + " HP).";
            return true;
        } finally { lock.writeLock().unlock(); }
    }

    public List<BusinessView> businesses() {
        lock.readLock().lock();
        try {
            List<BusinessView> out = new ArrayList<>();
            for (BusinessDef b : businesses.values()) {
                int lvl = businessLevels.getOrDefault(b.id(), 0);
                double income = businessIncomeInternal(b.id(), lvl);
                double nextCost = lvl == 0 ? b.baseCost() : Math.round(b.baseCost() * lvl * 0.75 * 10.0) / 10.0;
                out.add(new BusinessView(b.id(), b.name(), b.district(), lvl, income, nextCost));
            }
            return out;
        } finally { lock.readLock().unlock(); }
    }

    public double businessCost(String id) {
        BusinessDef b = businesses.get(id);
        return b != null ? b.baseCost() : 0.0;
    }

    public String businessName(String id) {
        BusinessDef b = businesses.get(id);
        return b != null ? b.name() : id;
    }

    public double businessIncome(String id, int lvl) {
        lock.readLock().lock();
        try { return businessIncomeInternal(id, lvl); }
        finally { lock.readLock().unlock(); }
    }

    private double businessIncomeInternal(String id, int lvl) {
        if (lvl <= 0) return 0.0;
        BusinessDef b = businesses.get(id);
        double base = b != null ? b.baseDailyIncome() : 2.0;
        return Math.round(base * lvl * 10.0) / 10.0;
    }

    public double totalDailyBusinessIncome() {
        lock.readLock().lock();
        try {
            double total = 0.0;
            for (Map.Entry<String, Integer> e : businessLevels.entrySet()) {
                total += businessIncomeInternal(e.getKey(), e.getValue());
            }
            return Math.round(total * 10.0) / 10.0;
        } finally { lock.readLock().unlock(); }
    }

    public int businessCount() {
        lock.readLock().lock();
        try { return businessLevels.size(); }
        finally { lock.readLock().unlock(); }
    }

    public boolean buyBusiness(String id) {
        BusinessDef b = businesses.get(id);
        if (b == null) return false;
        lock.writeLock().lock();
        try {
            if (businessLevels.containsKey(id)) {
                lastNotification = "Already own " + b.name() + ".";
                return false;
            }
            if (!b.district().equals(zone)) {
                lastNotification = b.name() + " can only be acquired in " + b.district() + ".";
                return false;
            }
            if (netWorthXmr < b.baseCost()) {
                lastNotification = "Need " + b.baseCost() + " XMR-X to acquire " + b.name() + ".";
                return false;
            }
            netWorthXmr = Math.round((netWorthXmr - b.baseCost()) * 10.0) / 10.0;
            businessLevels.put(id, 1);
            assets.add(b.name());
            changeCollapseInternal(1.5);
            addXpInternal(30);
            lastNotification = "Acquired " + b.name() + " (+" + b.baseDailyIncome() + " XMR-X/day).";
            return true;
        } finally { lock.writeLock().unlock(); }
    }

    public boolean upgradeBusiness(String id) {
        BusinessDef b = businesses.get(id);
        if (b == null) return false;
        lock.writeLock().lock();
        try {
            int cur = businessLevels.getOrDefault(id, 0);
            if (cur <= 0) return false;
            double cost = Math.round(b.baseCost() * cur * 0.75 * 10.0) / 10.0;
            if (netWorthXmr < cost) {
                lastNotification = "Need " + cost + " XMR-X to upgrade " + b.name() + ".";
                return false;
            }
            netWorthXmr = Math.round((netWorthXmr - cost) * 10.0) / 10.0;
            businessLevels.put(id, cur + 1);
            changeCollapseInternal(1.0);
            lastNotification = "Upgraded " + b.name() + " to Lv." + (cur + 1) + ".";
            return true;
        } finally { lock.writeLock().unlock(); }
    }

    public List<String> districts() {
        return ZONES;
    }

    public List<String> routesFrom(String d) {
        int idx = ZONES.indexOf(d);
        if (idx < 0) return List.of();
        List<String> out = new ArrayList<>();
        if (idx > 0) out.add(ZONES.get(idx - 1));
        if (idx + 1 < ZONES.size()) out.add(ZONES.get(idx + 1));
        return out;
    }

    public List<String> availableRoutes() {
        lock.readLock().lock();
        try { return routesFrom(zone); }
        finally { lock.readLock().unlock(); }
    }

    public double travelCost(String target) {
        return switch (target) {
            case "underbelly" -> 0.0;
            case "mesh" -> 2.0;
            case "borderlands" -> 5.0;
            case "high_seas" -> 8.0;
            default -> 4.0;
        };
    }

    public String zoneLabel(String z) {
        return switch (z) {
            case "underbelly" -> "The Underbelly (Docklands, New Veridia)";
            case "mesh" -> "The Mesh (Ghostline Relay)";
            case "borderlands" -> "The Borderlands (Free Territory 7)";
            case "high_seas" -> "The High Seas (Pelagic Station)";
            default -> z;
        };
    }

    public boolean travel(String target) {
        if (!ZONES.contains(target)) return false;
        lock.writeLock().lock();
        try {
            if (target.equals(zone)) return false;
            if (!routesFrom(zone).contains(target)) {
                lastNotification = "No direct route from " + zone + " to " + target + ".";
                return false;
            }
            double cost = travelCost(target);
            if (netWorthXmr < cost) {
                lastNotification = "Need " + cost + " XMR-X for transit to " + target + ".";
                return false;
            }
            netWorthXmr = Math.round((netWorthXmr - cost) * 10.0) / 10.0;
            zone = target;
            location = zoneLabel(target);
            discoveredDistricts.add(target);
            if ("mesh".equals(target)) {
                startQuestInternal("signal_static");
                progressInternal("signal_static", "relay", 1);
            } else if ("borderlands".equals(target)) {
                startQuestInternal("private_roads");
            } else if ("high_seas".equals(target)) {
                startQuestInternal("open_seas");
            }
            lastNotification = "Traveled to " + location + ".";
            return true;
        } finally { lock.writeLock().unlock(); }
    }

    public void tickWorld() {
        lock.writeLock().lock();
        try {
            worldTicks++;
            if (worldTicks >= 12000) {
                worldTicks = 0;
                advanceDayInternal();
            }
        } finally { lock.writeLock().unlock(); }
    }

    public void rest() {
        lock.writeLock().lock();
        try {
            health = maxHealth;
            advanceDayInternal();
            lastNotification = "Rested. Day " + day + " — HP restored, Heat eased, passive income collected.";
        } finally { lock.writeLock().unlock(); }
    }

    private void advanceDayInternal() {
        day++;
        double income = 0.0;
        for (Map.Entry<String, Integer> e : businessLevels.entrySet()) {
            income += businessIncomeInternal(e.getKey(), e.getValue());
        }
        if (income > 0.0) {
            netWorthXmr = Math.round((netWorthXmr + income) * 10.0) / 10.0;
        }
        heat = Math.max(0.0, Math.round((heat - 3.0) * 10.0) / 10.0);
        for (String id : items.keySet()) {
            marketStock.put(id, Math.min(25, marketStock.getOrDefault(id, 0) + 1));
        }
    }

    public List<ContractDef> contractsForCurrentZone() {
        lock.readLock().lock();
        try {
            List<ContractDef> list = new ArrayList<>();
            for (ContractDef c : contracts.values()) {
                if (c.zone().equals(zone)) list.add(c);
            }
            return list;
        } finally { lock.readLock().unlock(); }
    }

    public boolean acceptContract(String contractId) {
        ContractDef c = contracts.get(contractId);
        if (c == null) return false;
        lock.writeLock().lock();
        try {
            if (!c.zone().equals(zone)) {
                lastNotification = "Contract only available in " + c.zone() + ".";
                return false;
            }
            QuestDef contractQuest = c.completesQuest() != null ? quests.get(c.completesQuest()) : null;
            if (contractQuest != null) {
                if (completedQuests.contains(contractQuest.id())) {
                    lastNotification = c.title() + " has already been fulfilled.";
                    return false;
                }
                if (contractQuest.prerequisite() != null && !completedQuests.contains(contractQuest.prerequisite())) {
                    lastNotification = c.title() + " is locked until \"" + requireQuest(contractQuest.prerequisite()).title() + "\" is complete.";
                    return false;
                }
            }
            if (netWorthXmr < c.cost()) {
                lastNotification = "Need " + c.cost() + " XMR-X to fund " + c.title() + ".";
                return false;
            }
            if ("arbitration".equals(contractId) && reputation < 55.0) {
                lastNotification = "DRO charter requires at least 55 Reputation.";
                return false;
            }
            if ("security".equals(contractId) && reputation < 60.0) {
                lastNotification = "Mutual defence charter requires at least 60 Reputation.";
                return false;
            }
            netWorthXmr = Math.round((netWorthXmr - c.cost() + c.reward()) * 10.0) / 10.0;
            reputation = Math.clamp(reputation + c.repDelta(), 0.0, 100.0);
            if (c.grantItem() != null && items.containsKey(c.grantItem()) && hasCapacity(c.grantItem(), 1)) {
                addItemInternal(c.grantItem(), 1);
            }
            if (c.grantAsset() != null) {
                assets.add(c.grantAsset());
            }
            if ("mesh_relay".equals(contractId) || "satellite".equals(contractId)) {
                factionReputation.put("ghostline", Math.clamp(factionReputation.getOrDefault("ghostline", 45.0) + 5.0, 0.0, 100.0));
            }
            if ("delivery".equals(contractId) || "arbitration".equals(contractId)) {
                factionReputation.put("free_exchange", Math.clamp(factionReputation.getOrDefault("free_exchange", 50.0) + 4.0, 0.0, 100.0));
            }
            if ("security".equals(contractId)) {
                factionReputation.put("iron_meridian", Math.clamp(factionReputation.getOrDefault("iron_meridian", 40.0) + 6.0, 0.0, 100.0));
            }
            if (c.completesQuest() != null) {
                completeQuestInternal(requireQuest(c.completesQuest()));
            }
            changeCollapseInternal(c.collapseDelta());
            changeHeatInternal(c.heatDelta());
            addXpInternal(25);
            lastNotification = "Completed contract: " + c.title() + ".";
            return true;
        } finally { lock.writeLock().unlock(); }
    }

    public DialogueNode dialogue(String id) {
        return dialogues.get(id);
    }

    public List<NpcContact> npcsInCurrentZone() {
        lock.readLock().lock();
        try {
            List<NpcContact> out = new ArrayList<>();
            for (NpcContact n : npcs) {
                if (n.zone().equals(zone)) out.add(n);
            }
            return out;
        } finally { lock.readLock().unlock(); }
    }

    public String choose(DialogueChoice choice) {
        if (choice == null) return null;
        lock.writeLock().lock();
        try {
            if (choice.requiredFlag() != null && !flags.contains(choice.requiredFlag())) {
                lastNotification = "Requires flag: " + choice.requiredFlag();
                return choice.nextId();
            }
            if (choice.minXmr() > 0 && netWorthXmr < choice.minXmr()) {
                lastNotification = "Requires at least " + choice.minXmr() + " XMR-X.";
                return choice.nextId();
            }
            if (choice.minRep() > 0 && reputation < choice.minRep()) {
                lastNotification = "Requires at least " + choice.minRep() + " Reputation.";
                return choice.nextId();
            }
            if (choice.contractId() != null && !acceptContract(choice.contractId())) {
                return choice.nextId();
            }
            netWorthXmr = Math.max(0.0, Math.round((netWorthXmr + choice.xmrDelta()) * 10.0) / 10.0);
            goldGrams = Math.max(0.0, Math.round((goldGrams + choice.goldDelta()) * 10.0) / 10.0);
            reputation = Math.clamp(reputation + choice.repDelta(), 0.0, 100.0);
            if (choice.collapseDelta() != 0.0) changeCollapseInternal(choice.collapseDelta());
            if (choice.heatDelta() != 0.0) changeHeatInternal(choice.heatDelta());
            if (choice.setFlag() != null) flags.add(choice.setFlag());
            if (choice.startQuest() != null) startQuestInternal(choice.startQuest());
            if (choice.progressQuest() != null && choice.progressObjective() != null) {
                progressInternal(choice.progressQuest(), choice.progressObjective(), 1);
            }
            if (choice.grantItem() != null && items.containsKey(choice.grantItem()) && hasCapacity(choice.grantItem(), 1)) {
                addItemInternal(choice.grantItem(), 1);
            }
            return choice.nextId();
        } finally { lock.writeLock().unlock(); }
    }

    public boolean startQuest(String id) {
        lock.writeLock().lock();
        try { return startQuestInternal(id); }
        finally { lock.writeLock().unlock(); }
    }

    private boolean startQuestInternal(String id) {
        QuestDef q = quests.get(id);
        if (q == null || completedQuests.contains(id) || activeQuests.contains(id)) return false;
        if (q.prerequisite() != null && !completedQuests.contains(q.prerequisite())) return false;
        activeQuests.add(id);
        for (ObjectiveDef o : q.objectives()) {
            questProgress.putIfAbsent(id + ":" + o.id(), 0);
        }
        return true;
    }

    public void progress(String questId, String objectiveId, int amount) {
        if (amount <= 0) return;
        lock.writeLock().lock();
        try { progressInternal(questId, objectiveId, amount); }
        finally { lock.writeLock().unlock(); }
    }

    private void progressInternal(String questId, String objectiveId, int amount) {
        QuestDef q = quests.get(questId);
        if (q == null || completedQuests.contains(questId)) return;
        if (q.prerequisite() != null && !completedQuests.contains(q.prerequisite())) return;
        activeQuests.add(questId);
        ObjectiveDef targetObj = null;
        for (ObjectiveDef o : q.objectives()) {
            if (o.id().equals(objectiveId)) {
                targetObj = o;
                break;
            }
        }
        if (targetObj == null) return;
        String key = questId + ":" + objectiveId;
        int cur = questProgress.getOrDefault(key, 0);
        int next = Math.min(targetObj.required(), cur + amount);
        questProgress.put(key, next);
        if (isQuestCompleteInternal(q)) {
            completeQuestInternal(q);
        }
    }

    private boolean isQuestCompleteInternal(QuestDef q) {
        for (ObjectiveDef o : q.objectives()) {
            if (questProgress.getOrDefault(q.id() + ":" + o.id(), 0) < o.required()) {
                return false;
            }
        }
        return true;
    }

    public void completeQuest(String id) {
        lock.writeLock().lock();
        try {
            QuestDef q = requireQuest(id);
            for (ObjectiveDef o : q.objectives()) {
                questProgress.put(id + ":" + o.id(), o.required());
            }
            completeQuestInternal(q);
        } finally { lock.writeLock().unlock(); }
    }

    private void completeQuestInternal(QuestDef q) {
        if (completedQuests.contains(q.id())) return;
        completedQuests.add(q.id());
        activeQuests.remove(q.id());
        flags.add("quest_done_" + q.id());
        netWorthXmr = Math.round((netWorthXmr + q.rewardXmr()) * 10.0) / 10.0;
        reputation = Math.clamp(reputation + q.rewardRep(), 0.0, 100.0);
        changeCollapseInternal(q.rewardCollapse());
        if (q.rewardItem() != null && items.containsKey(q.rewardItem()) && hasCapacity(q.rewardItem(), 1)) {
            addItemInternal(q.rewardItem(), 1);
        }
        addXpInternal(q.rewardXp());
        for (QuestDef next : quests.values()) {
            if (q.id().equals(next.prerequisite()) && !completedQuests.contains(next.id())) {
                startQuestInternal(next.id());
            }
        }
        lastNotification = "Quest complete: " + q.title() + "!";
    }

    public List<QuestView> questJournal() {
        lock.readLock().lock();
        try {
            List<QuestView> list = new ArrayList<>();
            for (QuestDef q : quests.values()) {
                QuestStatus st;
                if (completedQuests.contains(q.id())) st = QuestStatus.COMPLETED;
                else if (activeQuests.contains(q.id())) st = QuestStatus.ACTIVE;
                else if (q.prerequisite() == null || completedQuests.contains(q.prerequisite())) st = QuestStatus.AVAILABLE;
                else st = QuestStatus.LOCKED;
                List<String> lines = new ArrayList<>();
                for (ObjectiveDef o : q.objectives()) {
                    int val = st == QuestStatus.COMPLETED ? o.required() : questProgress.getOrDefault(q.id() + ":" + o.id(), 0);
                    lines.add(o.description() + " (" + val + "/" + o.required() + ")");
                }
                list.add(new QuestView(q.id(), q.title(), q.act(), q.description(), st, lines));
            }
            return list;
        } finally { lock.readLock().unlock(); }
    }

    public void setFlag(String flag) {
        lock.writeLock().lock();
        try { flags.add(flag); }
        finally { lock.writeLock().unlock(); }
    }

    public boolean hasFlag(String flag) {
        lock.readLock().lock();
        try { return flags.contains(flag); }
        finally { lock.readLock().unlock(); }
    }

    public void changeReputation(String faction, double delta) {
        lock.writeLock().lock();
        try {
            if ("general".equals(faction)) {
                reputation = Math.clamp(reputation + delta, 0.0, 100.0);
            } else {
                double cur = factionReputation.getOrDefault(faction, 50.0);
                factionReputation.put(faction, Math.clamp(cur + delta, 0.0, 100.0));
                if ("free_exchange".equals(faction) || "ghostline".equals(faction) || "iron_meridian".equals(faction)) {
                    reputation = Math.clamp(reputation + delta * 0.5, 0.0, 100.0);
                }
            }
        } finally { lock.writeLock().unlock(); }
    }

    public void nonAggressionViolation() {
        lock.writeLock().lock();
        try {
            reputation = Math.clamp(reputation - 25.0, 0.0, 100.0);
            factionReputation.put("iron_meridian", Math.clamp(factionReputation.getOrDefault("iron_meridian", 40.0) - 30.0, 0.0, 100.0));
            factionReputation.put("free_exchange", Math.clamp(factionReputation.getOrDefault("free_exchange", 50.0) - 20.0, 0.0, 100.0));
            changeHeatInternal(15.0);
            lastNotification = "NAP VIOLATION: legitimate DROs & syndicates penalize civilian aggression (-25 Rep, +15% Heat).";
        } finally { lock.writeLock().unlock(); }
    }

    private void changeHeatInternal(double delta) {
        heat = Math.clamp(heat + delta, 0.0, 100.0);
        if (heat >= 100.0) {
            heat = 55.0;
            netWorthXmr = Math.max(0.0, Math.round((netWorthXmr - 20.0) * 10.0) / 10.0);
            reputation = Math.clamp(reputation - 4.0, 0.0, 100.0);
            lastNotification = "GHD TACTICAL RAID! Safehouse hit: -20 XMR-X evasion cost, -4 Rep, Heat reset to 55%.";
        }
    }

    private void changeCollapseInternal(double delta) {
        collapseIndex = Math.clamp(collapseIndex + delta, 0.0, 100.0);
        if (collapseIndex >= 100.0) {
            lastNotification = "THE GREAT UNBUNDLING COMPLETE: Global Ancapistan achieved (100% Collapse).";
        }
    }

    public void damageEnemy(String enemyId, int damage) {
        lock.writeLock().lock();
        try {
            int cur = enemyHealth.getOrDefault(enemyId, 40);
            int next = Math.max(0, cur - Math.max(1, damage));
            enemyHealth.put(enemyId, next);
            if (next == 0) {
                enemyHealth.put(enemyId, 50);
                addXpInternal(40);
                changeHeatInternal(8.0);
                lastNotification = "Neutralized " + enemyId + " (+40 XP, +8% Heat).";
            }
        } finally { lock.writeLock().unlock(); }
    }

    public void takeDamage(int amount) {
        lock.writeLock().lock();
        try {
            health = Math.max(0, health - Math.max(1, amount));
            if (health == 0) {
                health = Math.max(1, maxHealth / 2);
                netWorthXmr = Math.max(0.0, Math.round((netWorthXmr - 10.0) * 10.0) / 10.0);
                zone = "underbelly";
                location = zoneLabel("underbelly");
                lastNotification = "Extracted to The Underbelly at half HP (-10 XMR-X).";
            }
        } finally { lock.writeLock().unlock(); }
    }

    private void addXpInternal(int amount) {
        xp += Math.max(0, amount);
        recalculateLevelInternal();
    }

    private void recalculateLevelInternal() {
        while (xp >= level * 100) {
            xp -= level * 100;
            level++;
            maxHealth += 8;
            health = Math.min(maxHealth, health + 15);
        }
    }

    public int act() {
        lock.readLock().lock();
        try {
            if (collapseIndex >= 90.0) return 5;
            if (collapseIndex >= 70.0) return 4;
            if (collapseIndex >= 45.0) return 3;
            if (collapseIndex >= 20.0) return 2;
            return 1;
        } finally { lock.readLock().unlock(); }
    }

    public String actName() {
        return switch (act()) {
            case 1 -> "The Grey Market Hustle";
            case 2 -> "Counter-Economics at Scale";
            case 3 -> "Privatizing Defence & Security";
            case 4 -> "Sovereign Seasteads & Orbital Nodes";
            default -> "The Great Unbundling";
        };
    }

    public Map<String, Double> reputation() {
        lock.readLock().lock();
        try { return Collections.unmodifiableMap(new LinkedHashMap<>(factionReputation)); }
        finally { lock.readLock().unlock(); }
    }

    public Set<String> flags() {
        lock.readLock().lock();
        try { return Collections.unmodifiableSet(new LinkedHashSet<>(flags)); }
        finally { lock.readLock().unlock(); }
    }

    public Set<String> assets() {
        lock.readLock().lock();
        try { return Collections.unmodifiableSet(new LinkedHashSet<>(assets)); }
        finally { lock.readLock().unlock(); }
    }

    public double credits() { lock.readLock().lock(); try { return netWorthXmr; } finally { lock.readLock().unlock(); } }
    public double goldGrams() { lock.readLock().lock(); try { return goldGrams; } finally { lock.readLock().unlock(); } }
    public double generalReputation() { lock.readLock().lock(); try { return reputation; } finally { lock.readLock().unlock(); } }
    public double heat() { lock.readLock().lock(); try { return heat; } finally { lock.readLock().unlock(); } }
    public double collapseIndex() { lock.readLock().lock(); try { return collapseIndex; } finally { lock.readLock().unlock(); } }
    public int xp() { lock.readLock().lock(); try { return xp; } finally { lock.readLock().unlock(); } }
    public int level() { lock.readLock().lock(); try { return level; } finally { lock.readLock().unlock(); } }
    public int health() { lock.readLock().lock(); try { return health; } finally { lock.readLock().unlock(); } }
    public int maxHealth() { lock.readLock().lock(); try { return maxHealth; } finally { lock.readLock().unlock(); } }
    public int day() { lock.readLock().lock(); try { return day; } finally { lock.readLock().unlock(); } }
    public String district() { lock.readLock().lock(); try { return zone; } finally { lock.readLock().unlock(); } }
    public String locationName() { lock.readLock().lock(); try { return location; } finally { lock.readLock().unlock(); } }
    public String lastNotification() { lock.readLock().lock(); try { return lastNotification; } finally { lock.readLock().unlock(); } }
    public void notifyStatus(String msg) { lock.writeLock().lock(); try { lastNotification = msg; } finally { lock.writeLock().unlock(); } }

    public String statusLine() {
        lock.readLock().lock();
        try {
            return String.format("Act %d | XMR-X: %.1f | Gold: %.1fg | Rep: %.0f | Heat: %.0f%% | Collapse: %.1f%% | Day %d",
                act(), netWorthXmr, goldGrams, reputation, heat, collapseIndex, day);
        } finally { lock.readLock().unlock(); }
    }

    public void save(Path file) throws IOException {
        lock.readLock().lock();
        Properties props = new Properties();
        try {
            props.setProperty("version", String.valueOf(SAVE_VERSION));
            props.setProperty("credits", Double.toString(netWorthXmr));
            props.setProperty("gold", Double.toString(goldGrams));
            props.setProperty("reputation", Double.toString(reputation));
            props.setProperty("heat", Double.toString(heat));
            props.setProperty("collapse", Double.toString(collapseIndex));
            props.setProperty("xp", Integer.toString(xp));
            props.setProperty("level", Integer.toString(level));
            props.setProperty("health", Integer.toString(health));
            props.setProperty("maxHealth", Integer.toString(maxHealth));
            props.setProperty("day", Integer.toString(day));
            props.setProperty("worldTicks", Integer.toString(worldTicks));
            props.setProperty("district", zone);
            props.setProperty("location", location);
            props.setProperty("activeQuests", writeSet(activeQuests));
            writeMap(props, "inv.", inventory);
            writeMap(props, "biz.", businessLevels);
            writeMap(props, "stock.", marketStock);
            writeMap(props, "qprog.", questProgress);
            props.setProperty("flags", writeSet(flags));
            props.setProperty("districts", writeSet(discoveredDistricts));
            props.setProperty("completedQuests", writeSet(completedQuests));
            props.setProperty("assets", writeSet(assets));
            for (Map.Entry<String, Double> e : factionReputation.entrySet()) {
                props.setProperty("fac." + e.getKey(), Double.toString(e.getValue()));
            }
        } finally { lock.readLock().unlock(); }

        Path abs = file.toAbsolutePath();
        Path parent = abs.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path tmp = abs.resolveSibling(abs.getFileName().toString() + ".tmp");
        try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            props.store(w, "The Agorist Protocol Save v" + SAVE_VERSION);
        }
        Files.move(tmp, abs, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    public void load(Path file) throws IOException {
        if (!Files.exists(file)) throw new IOException("Save file does not exist: " + file);
        Properties props = new Properties();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            props.load(r);
        }
        int ver = integer(props, "version", 0);
        if (ver < 1) throw new IOException("Invalid save version: " + ver);
        if (ver > SAVE_VERSION) throw new IOException("Save was written by a newer version (v" + ver + ")");

        // Parse every numeric value before touching live state so a corrupt save cannot leave a half-loaded game.
        double loadedCredits, loadedGold, loadedRep, loadedHeat, loadedCollapse;
        Map<String, Double> loadedFactions = new LinkedHashMap<>();
        try {
            loadedCredits = Math.max(0.0, Double.parseDouble(props.getProperty("credits", "42.0").trim()));
            loadedGold = Math.max(0.0, Double.parseDouble(props.getProperty("gold", "2.0").trim()));
            loadedRep = Math.clamp(Double.parseDouble(props.getProperty("reputation", "50.0").trim()), 0.0, 100.0);
            loadedHeat = Math.clamp(Double.parseDouble(props.getProperty("heat", "5.0").trim()), 0.0, 100.0);
            loadedCollapse = Math.clamp(Double.parseDouble(props.getProperty("collapse", "0.0").trim()), 0.0, 100.0);
            for (String key : props.stringPropertyNames()) {
                if (key.startsWith("fac.")) {
                    loadedFactions.put(key.substring(4),
                        Math.clamp(Double.parseDouble(props.getProperty(key, "50.0").trim()), 0.0, 100.0));
                }
            }
        } catch (NumberFormatException e) {
            throw new IOException("Malformed numeric value in save file", e);
        }

        lock.writeLock().lock();
        try {
            netWorthXmr = loadedCredits;
            goldGrams = loadedGold;
            reputation = loadedRep;
            heat = loadedHeat;
            collapseIndex = loadedCollapse;
            xp = Math.max(0, integer(props, "xp", 0));
            level = Math.max(1, integer(props, "level", 1));
            maxHealth = Math.max(100, integer(props, "maxHealth", 100));
            health = Math.clamp(integer(props, "health", maxHealth), 1, maxHealth);
            day = Math.max(1, integer(props, "day", 1));
            worldTicks = Math.max(0, integer(props, "worldTicks", 0));

            String loadedZone = props.getProperty("district", "underbelly");
            zone = ZONES.contains(loadedZone) ? loadedZone : "underbelly";
            location = props.getProperty("location", zoneLabel(zone));

            inventory.clear();
            readMap(props, "inv.", inventory);
            inventory.keySet().removeIf(id -> !items.containsKey(id));
            inventory.values().removeIf(v -> v <= 0);
            businessLevels.clear();
            readMap(props, "biz.", businessLevels);
            businessLevels.keySet().removeIf(id -> !businesses.containsKey(id));
            businessLevels.values().removeIf(v -> v <= 0);
            marketStock.clear();
            readMap(props, "stock.", marketStock);
            for (String id : items.keySet()) marketStock.putIfAbsent(id, 8);
            marketStock.replaceAll((id, v) -> Math.clamp(v, 0, 25));
            questProgress.clear();
            readMap(props, "qprog.", questProgress);

            flags.clear();
            flags.addAll(readSet(props.getProperty("flags", "")));
            discoveredDistricts.clear();
            discoveredDistricts.addAll(readSet(props.getProperty("districts", "underbelly")));
            completedQuests.clear();
            completedQuests.addAll(readSet(props.getProperty("completedQuests", "")));
            assets.clear();
            assets.addAll(readSet(props.getProperty("assets", "")));

            activeQuests.clear();
            Set<String> savedActive = props.containsKey("activeQuests")
                ? readSet(props.getProperty("activeQuests", ""))
                : readSet(props.getProperty("activeQuest", "")); // pre-v3 saves stored a single quest
            for (String aq : savedActive) {
                if (quests.containsKey(aq) && !completedQuests.contains(aq)) activeQuests.add(aq);
            }
            if (activeQuests.isEmpty() && !completedQuests.contains("first_exchange")) activeQuests.add("first_exchange");

            factionReputation.clear();
            factionReputation.put("free_exchange", 50.0);
            factionReputation.put("ghostline", 45.0);
            factionReputation.put("iron_meridian", 40.0);
            factionReputation.put("helix", 20.0);
            factionReputation.put("ghd", 10.0);
            factionReputation.putAll(loadedFactions);
            lastNotification = "Loaded save from " + file.getFileName() + " (Day " + day + ").";
        } finally { lock.writeLock().unlock(); }
    }

    private static int integer(Properties p, String key, int fallback) {
        try { return Integer.parseInt(p.getProperty(key, String.valueOf(fallback)).trim()); }
        catch (Exception ex) { return fallback; }
    }

    private static void writeMap(Properties p, String prefix, Map<String, Integer> map) {
        for (Map.Entry<String, Integer> e : map.entrySet()) {
            p.setProperty(prefix + e.getKey(), Integer.toString(e.getValue()));
        }
    }

    private static void readMap(Properties p, String prefix, Map<String, Integer> out) {
        for (String k : p.stringPropertyNames()) {
            if (k.startsWith(prefix)) {
                out.put(k.substring(prefix.length()), integer(p, k, 0));
            }
        }
    }

    private static String writeSet(Set<String> set) {
        return String.join("|", set);
    }

    private static Set<String> readSet(String raw) {
        Set<String> out = new LinkedHashSet<>();
        if (raw == null || raw.isBlank()) return out;
        for (String part : raw.split("\\|")) {
            if (!part.isBlank()) out.add(part.trim());
        }
        return out;
    }
}
