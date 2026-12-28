package ru.kvassmp.prefix;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public class KvasSMPPrefixPlugin extends JavaPlugin implements Listener {

    private PrefixManager manager;
    private PrefixGuiListener guiListener;
    private double globalPhase = 0.0;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.manager = new PrefixManager(this);
        this.guiListener = new PrefixGuiListener(this);

        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getPluginManager().registerEvents(guiListener, this);

        long interval = getConfig().getLong("settings.update-interval-ticks", 4L);
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            globalPhase = (globalPhase + 0.03) % 1.0;
            for (Player online : Bukkit.getOnlinePlayers()) {
                refreshTab(online);
            }
        }, interval, interval);
    }

    public PrefixManager getManager() {
        return manager;
    }

    // Удобный метод для будущего плагина донатов
    public void grantPrefix(UUID playerId, String prefixId) {
        manager.setPlayerPrefix(playerId, prefixId);
        Player p = Bukkit.getPlayer(playerId);
        if (p != null) refreshTab(p);
    }

    public void refreshTab(Player player) {
        PrefixDefinition def = manager.getPlayerPrefix(player.getUniqueId());
        Component name = Component.text(player.getName(), NamedTextColor.WHITE);
        if (def != null) {
            double phase = (globalPhase * (def.speed() / 0.08)) % 1.0;
            String space = getConfig().getString("settings.space-before-suffix", " ");
            name = name.append(Component.text(space))
                    .append(GradientUtil.animatedGradient(def.suffix(), def.colors(), phase));
        }
        player.playerListName(name);
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        PrefixDefinition def = manager.getPlayerPrefix(player.getUniqueId());
        final Component suffixComp;

        if (def != null) {
            String space = getConfig().getString("settings.space-before-suffix", " ");
            suffixComp = Component.text(space)
                    .append(GradientUtil.animatedGradient(def.suffix(), def.colors(), globalPhase));
        } else {
            suffixComp = Component.empty();
        }

        event.renderer((source, sourceDisplayName, message, viewer) ->
                Component.text(source.getName(), NamedTextColor.WHITE)
                        .append(suffixComp)
                        .append(Component.text(": ", NamedTextColor.GRAY))
                        .append(message)
        );
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Команда только для игроков.");
            return true;
        }

        String cmd = command.getName().toLowerCase(Locale.ROOT);
        if (cmd.equals("pref")) {
            guiListener.openPlayerMenu(player);
            return true;
        }

        if (cmd.equals("apref")) {
            if (!player.hasPermission("kvassmp.prefix.admin")) {
                player.sendMessage(Component.text("Нет прав.", NamedTextColor.RED));
                return true;
            }
            if (args.length >= 4 && args[0].equalsIgnoreCase("create")) {
                String id = args[1].toLowerCase(Locale.ROOT);
                String suffix = args[2];
                List<String> colors = Arrays.asList(args[3].split(","));
                manager.createOrUpdatePrefix(new PrefixDefinition(
                        id, id, suffix, colors, 0.08, "kvassmp.prefix." + id, "NAME_TAG"
                ));
                player.sendMessage(Component.text("Префикс " + id + " создан.", NamedTextColor.GREEN));
                return true;
            }
            guiListener.openAdminMenu(player);
            return true;
        }
        return false;
    }
}
