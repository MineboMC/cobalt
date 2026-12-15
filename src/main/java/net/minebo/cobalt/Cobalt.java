package net.minebo.cobalt;

import com.github.retrooper.packetevents.PacketEvents;
import io.github.retrooper.packetevents.factory.spigot.SpigotPacketEventsBuilder;
import lombok.Getter;
import net.minebo.cobalt.service.ServiceManager;
import net.minebo.cobalt.service.actionbar.ActionBarService;
import net.minebo.cobalt.service.actionbar.example.ExampleActionBarListener;
import net.minebo.cobalt.service.actionbar.example.ExampleActionBarProvider;
import net.minebo.cobalt.service.bossbar.BossBarService;
import net.minebo.cobalt.service.bossbar.example.ExampleBossBarProvider;
import net.minebo.cobalt.service.chat.ChatService;
import net.minebo.cobalt.service.command.CommandService;
import net.minebo.cobalt.service.deathmessage.DeathMessageService;
import net.minebo.cobalt.service.hologram.HologramService;
import net.minebo.cobalt.service.menu.MenuService;
import net.minebo.cobalt.service.nametag.NametagService;
import net.minebo.cobalt.service.nametag.example.ExampleNametagProvider;
import net.minebo.cobalt.service.npc.NpcService;
import net.minebo.cobalt.service.projectile.ProjectileService;
import net.minebo.cobalt.service.projectile.example.ExampleProjectiles;
import net.minebo.cobalt.service.prompt.PromptService;
import net.minebo.cobalt.service.reboot.RebootService;
import net.minebo.cobalt.service.scheduler.SchedulerService;
import net.minebo.cobalt.service.scheduler.example.EnderpearlCooldown;
import net.minebo.cobalt.service.scheduler.example.SaleTimer;
import net.minebo.cobalt.service.scoreboard.ScoreboardService;
import net.minebo.cobalt.service.scoreboard.example.ExampleScoreboardProvider;
import net.minebo.cobalt.service.store.StoreService;
import net.minebo.cobalt.service.tablist.TabListService;
import net.minebo.cobalt.service.tablist.example.ExampleTabListProvider;
import net.minebo.cobalt.service.visibility.VisibilityService;
import net.minebo.cobalt.service.visibility.example.ExampleVisibilityProvider;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.minebo.cobalt.util.Coloring;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.TimeUnit;

public class Cobalt extends JavaPlugin {

    @Getter
    public static Cobalt instance;

    public void onEnable() {
        instance = this;
        this.saveDefaultConfig();
        loadPacketEvents();
        registerServices();
        hookTextEffects();
    }

    /** Lets <texteffect:id> from LeafTextEffects work in anything Coloring parses, like holograms. */
    private void hookTextEffects() {
        Plugin effects = Bukkit.getPluginManager().getPlugin("LeafTextEffects");
        if (effects == null || !effects.isEnabled()) return;
        try {
            Coloring.registerTag((TagResolver) effects.getClass().getMethod("tagResolver").invoke(effects));
        } catch (ReflectiveOperationException | ClassCastException exception) {
            getLogger().warning("Couldn't hook into LeafTextEffects: " + exception);
        }
    }

    @Override
    public void onDisable() {
        ServiceManager.disable(this);
    }

    public void registerServices() {
        ServiceManager.register(this, new StoreService(), new CommandService(), new MenuService(), new PromptService(), new BossBarService(), new TabListService(), new ScoreboardService(), new NametagService(), new SchedulerService(), new HologramService(), new NpcService(), new DeathMessageService(), new ProjectileService(), new ActionBarService(), new VisibilityService(), new ChatService(), new RebootService());

        if (this.getConfig().getBoolean("testing", false)) {
            CobaltAPI.getBossBarService().registerProvider(new ExampleBossBarProvider(), 0);
            CobaltAPI.getTabListService().registerProvider(new ExampleTabListProvider(), 0);
            CobaltAPI.getScoreboardService().registerProvider(new ExampleScoreboardProvider(), 0);
            CobaltAPI.getNametagService().registerProvider(new ExampleNametagProvider(), 0);
            CobaltAPI.getActionBarService().registerProvider(new ExampleActionBarProvider(), 0);
            CobaltAPI.getVisibilityService().registerProvider(new ExampleVisibilityProvider(), 0);
            Bukkit.getPluginManager().registerEvents(new ExampleActionBarListener(CobaltAPI.getActionBarService()), this);
            CobaltAPI.getSchedulerService().register(new SaleTimer());
            CobaltAPI.getSchedulerService().register(new EnderpearlCooldown());
            ExampleProjectiles.registerAll(CobaltAPI.getProjectileService());
            CobaltAPI.getSchedulerService().startGlobalTimer(CobaltAPI.getSchedulerService().getTimer("sale"), 1, TimeUnit.HOURS);
        }
    }

    public void loadPacketEvents() {
        if (PacketEvents.getAPI() == null) {
            PacketEvents.setAPI(SpigotPacketEventsBuilder.build(this));
            PacketEvents.getAPI().load();
            PacketEvents.getAPI().init();
        }
    }

}
