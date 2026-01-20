package dev.xqedii.xqediicore;

import com.hypixel.hytale.component.ComponentRegistryProxy;
import com.hypixel.hytale.component.system.ISystem;
import com.hypixel.hytale.event.EventPriority;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.event.events.ShutdownEvent;
import com.hypixel.hytale.server.core.event.events.player.AddPlayerToWorldEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerChatEvent;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.plugin.PluginBase;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.OpenCustomUIInteraction;
import com.hypixel.hytale.assetstore.AssetExtraInfo;

import dev.xqedii.xqediicore.commands.*;
import dev.xqedii.xqediicore.events.AfkSystem;
import dev.xqedii.xqediicore.events.JobSystems;
import dev.xqedii.xqediicore.events.RegionProtectionSystem;
import dev.xqedii.xqediicore.events.SpawnTeleportEvent;
import dev.xqedii.xqediicore.listeners.ChatListener;
import dev.xqedii.xqediicore.listeners.CrateListeners;
import dev.xqedii.xqediicore.listeners.JoinMessageListener;
import dev.xqedii.xqediicore.shop.ShopManager;
import dev.xqedii.xqediicore.utils.*;

import javax.annotation.Nonnull;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

public class XqediiCore extends JavaPlugin {

    public XqediiCore(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        MobListManager.getInstance().loadMobs(this);
        DataManager.getInstance().loadConfig();

        registerInteractions();
        LanguageManager.getInstance().load();

        dev.xqedii.xqediicore.holograms.HologramSerializer.loadAll();
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.HologramCommand());
        ShopManager.getInstance().loadShops();

        getCommandRegistry().registerCommand(new RegionCommands.RgCommand());
        getCommandRegistry().registerCommand(new SummonCommand());
        getCommandRegistry().registerCommand(new KillAllCommand("killall"));
        getCommandRegistry().registerCommand(new KillAllCommand("kill"));
        getCommandRegistry().registerCommand(new CoreCommand("xqedii"));
        getCommandRegistry().registerCommand(new SpawnCommands.SetSpawnCommand());
        getCommandRegistry().registerCommand(new SpawnCommands.SpawnCommand());
        getCommandRegistry().registerCommand(new WarpCommands.SetWarpCommand());
        getCommandRegistry().registerCommand(new WarpCommands.DelWarpCommand());
        getCommandRegistry().registerCommand(new WarpCommands.WarpCommand());
        getCommandRegistry().registerCommand(new MultiWorldCommand());
        getCommandRegistry().registerCommand(new HomeCommands.SetHomeCommand());
        getCommandRegistry().registerCommand(new HomeCommands.HomeCommand());
        getCommandRegistry().registerCommand(new SetupCommand("xqediisetup"));
        getCommandRegistry().registerCommand(new SetupCommand("xqsetup"));
        getCommandRegistry().registerCommand(new SetupCommand("xqconfig"));
        getCommandRegistry().registerCommand(new SetupCommand("xqcore"));
        getCommandRegistry().registerCommand(new SetupCommand("xqediicore"));
        getCommandRegistry().registerCommand(new SetupCommand("xqediiconfig"));
        getCommandRegistry().registerCommand(new SetupCommand("config"));
        getCommandRegistry().registerCommand(new HomeCommands.DelHomeCommand("delhome"));
        getCommandRegistry().registerCommand(new HomeCommands.DelHomeCommand("deletehome"));
        getCommandRegistry().registerCommand(new HomeCommands.HomesCommand());
        getCommandRegistry().registerCommand(new TpaCommands.TpaCommand());
        getCommandRegistry().registerCommand(new TpaCommands.TpaHereCommand());
        getCommandRegistry().registerCommand(new TpaCommands.TpAcceptCommand());
        getCommandRegistry().registerCommand(new TpaCommands.TpDenyCommand());
        getCommandRegistry().registerCommand(new KitCommands.KitCommand("kit"));
        getCommandRegistry().registerCommand(new KitCommands.KitCommand("kits"));
        getCommandRegistry().registerCommand(new RankCommands.RankCommand("perm"));
        getCommandRegistry().registerCommand(new RankCommands.RankCommand("perms"));
        getCommandRegistry().registerCommand(new RankCommands.RankCommand("ranks"));
        getCommandRegistry().registerCommand(new RankCommands.RankCommand("rank"));
        getCommandRegistry().registerCommand(new RankCommands.RankCommand("group"));
        getCommandRegistry().registerCommand(new RankCommands.RankCommand("groups"));
        getCommandRegistry().registerCommand(new MsgCommands.MsgCommand());
        getCommandRegistry().registerCommand(new MsgCommands.IgnoreCommand());
        getCommandRegistry().registerCommand(new MsgCommands.MsgToggleCommand());
        getCommandRegistry().registerCommand(new BackCommand());
        getCommandRegistry().registerCommand(new NPCCommand());
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.RtpCommand("rtp"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.RtpCommand("randomtp"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.RtpCommand("randomteleport"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.EconomyCommands.BalCommand("bal"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.EconomyCommands.BalCommand("balance"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.EconomyCommands.BalCommand("money"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.EconomyCommands.BalCommand("cash"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.EconomyCommands.EcoCommand("eco"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.EconomyCommands.EcoCommand("economy"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.EconomyCommands.PayCommand());
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.ShopCommand());
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.BlockParticleCommand("bp"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.BlockParticleCommand("blockparticle"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.BlockParticleCommand("blockparticles"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.GameruleCommand());
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.CrateCommands("crates"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.CrateCommands("crate"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.AdminCrateCommand());
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.AutoRtpCommand());
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.JobCommand("job"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.JobCommand("jobs"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.AuctionCommand("ah"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.AuctionCommand("auctions"));
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.AuctionCommand("auction"));

        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.InfoCommands.StoreCommand());
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.InfoCommands.KeysCommand());
        getCommandRegistry().registerCommand(new dev.xqedii.xqediicore.commands.InfoCommands.DiscordCommand());

        HytaleServer.get().getEventBus().register(EventPriority.NORMAL, PlayerChatEvent.class, (String) null, new ChatListener());

        SpawnTeleportEvent spawnEvent = new SpawnTeleportEvent(DataManager.getInstance());

        if (DataManager.getInstance().isRanksEnabled()) {
            PermissionsModule.get().addProvider(new XqediiPermissionProvider());
        } else {
            System.out.println("[XqediiCore] Ranks system disabled in config!");
        }

        spawnEvent.registerEvents(this.getEventRegistry());
        spawnEvent.registerSystems((ComponentRegistryProxy<EntityStore>) this.getEntityStoreRegistry());

        this.getEventRegistry().registerGlobal(AddPlayerToWorldEvent.class, new JoinMessageListener());

        HytaleServer.get().getEventBus().register(ShutdownEvent.class, (ShutdownEvent event) -> {
            dev.xqedii.xqediicore.holograms.HologramEntityUtil.despawnAll();
            System.out.println("Saving XqediiCore data...");
            DataManager.getInstance().saveData();
        });

        new RegionProtectionSystem().register((ComponentRegistryProxy<EntityStore>) this.getEntityStoreRegistry());
        new CrateListeners().register((ComponentRegistryProxy<EntityStore>) this.getEntityStoreRegistry());
        new dev.xqedii.xqediicore.events.JobSystems().register((ComponentRegistryProxy<EntityStore>) this.getEntityStoreRegistry());

        ((ComponentRegistryProxy<EntityStore>) this.getEntityStoreRegistry())
                .registerSystem((ISystem) new dev.xqedii.xqediicore.events.DeathLocationSystem());

        new dev.xqedii.xqediicore.utils.WorldBorderManager().start();
        new BlockParticleSystem().start();
        GameRuleManager.start();
        new AfkSystem().start();

        com.hypixel.hytale.server.core.universe.Universe universe = com.hypixel.hytale.server.core.universe.Universe.get();
        if (universe != null) {
            java.util.concurrent.CompletableFuture<Void> universeReady = universe.getUniverseReady();
            if (universeReady != null) {
                universeReady.thenRun(() -> {
                    try { Thread.sleep(2000L); } catch (InterruptedException e) {}
                    NPCManager.getInstance().spawnAll();
                });
            }
        }

        java.util.concurrent.Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(() -> {
            try {
                NPCManager.getInstance().maintainNPCs();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, 1, 1, TimeUnit.SECONDS);
        java.util.concurrent.Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(() -> {
            try {
                dev.xqedii.xqediicore.utils.JobManager.getInstance().runExplorerTask();
            } catch (Exception e) { e.printStackTrace(); }
        }, 1, 1, java.util.concurrent.TimeUnit.SECONDS);
        System.out.println("[XqediiCore] Events and commands registered.");
    }

    private void registerInteractions() {
        try {
            OpenCustomUIInteraction interaction = new OpenCustomUIInteraction();
            try {
                Field pageSupplierField = OpenCustomUIInteraction.class.getDeclaredField("customPageSupplier");
                pageSupplierField.setAccessible(true);
                pageSupplierField.set(interaction, new MyNPCInteractionSupplier());
            } catch (Exception e) {
            }

            try {
                Field idField = Interaction.class.getDeclaredField("id");
                idField.setAccessible(true);
                idField.set(interaction, "XqediiNPC_Action");

                Field dataField = Interaction.class.getDeclaredField("data");
                dataField.setAccessible(true);
                dataField.set(interaction, new AssetExtraInfo.Data(Interaction.class, "XqediiNPC_Action", null));
            } catch (Exception e) {
                System.err.println("Failed to set interaction ID via reflection");
                e.printStackTrace();
            }

            Interaction.getAssetStore().loadAssets("XqediiNPC", Collections.singletonList(interaction));

            RootInteraction rootInteraction = new RootInteraction("XqediiNPC", new String[]{"XqediiNPC_Action"});
            rootInteraction.build();
            RootInteraction.getAssetStore().loadAssets("XqediiNPC", Collections.singletonList(rootInteraction));

            System.out.println("[XqediiCore] Registered NPC interactions.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void start() {
        System.out.println("[XqediiCore] Server fully started!");
        DataManager.getInstance().loadData();
        new RegionVisualizer().start();
        new dev.xqedii.xqediicore.utils.RegionMovementTask().start();
    }
}