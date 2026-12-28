package ru.kvassmp.prefix;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class PrefixGuiListener implements Listener {

    private static final String PLAYER_TITLE = "Выбор суффикса";
    private static final String ADMIN_TITLE = "Админ-панель суффиксов";

    private final KvasSMPPrefixPlugin plugin;
    private final Map<UUID, String> adminEditingId = new HashMap<>();

    public PrefixGuiListener(KvasSMPPrefixPlugin plugin) {
        this.plugin = plugin;
    }

    public void openPlayerMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text(PLAYER_TITLE, NamedTextColor.DARK_PURPLE));
        int slot = 10;
        double phase = (System.currentTimeMillis() % 4000L) / 4000.0;

        for (PrefixDefinition def : plugin.getManager().getAll()) {
            if (slot >= 17) break;
            boolean unlocked = player.hasPermission(def.permission()) || player.hasPermission("kvassmp.prefix.admin");
            Material mat = Material.matchMaterial(def.icon());
            ItemStack item = new ItemStack(mat != null ? mat : Material.NAME_TAG);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(GradientUtil.animatedGradient(def.suffix(), def.colors(), phase));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("ID: " + def.id(), NamedTextColor.GRAY));
            lore.add(Component.text(unlocked ? "Нажмите, чтобы надеть" : "Недоступно (нужен донат/право)",
                    unlocked ? NamedTextColor.GREEN : NamedTextColor.RED));
            meta.lore(lore);
            item.setItemMeta(meta);
            inv.setItem(slot++, item);
        }

        ItemStack clear = new ItemStack(Material.BARRIER);
        ItemMeta cMeta = clear.getItemMeta();
        cMeta.displayName(Component.text("Снять суффикс", NamedTextColor.RED));
        clear.setItemMeta(cMeta);
        inv.setItem(22, clear);

        player.openInventory(inv);
    }

    public void openAdminMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, Component.text(ADMIN_TITLE, NamedTextColor.DARK_RED));
        int slot = 0;
        double phase = (System.currentTimeMillis() % 4000L) / 4000.0;

        for (PrefixDefinition def : plugin.getManager().getAll()) {
            if (slot >= 45) break;
            Material mat = Material.matchMaterial(def.icon());
            ItemStack item = new ItemStack(mat != null ? mat : Material.NAME_TAG);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(GradientUtil.animatedGradient(def.suffix(), def.colors(), phase));
            meta.lore(List.of(
                    Component.text("ID: " + def.id(), NamedTextColor.GRAY),
                    Component.text("Цвета: " + String.join(" -> ", def.colors()), NamedTextColor.YELLOW),
                    Component.text("ЛКМ: добавить цвет #FF0055", NamedTextColor.GREEN),
                    Component.text("ПКМ: ускорить перелив (+0.02)", NamedTextColor.AQUA)
            ));
            item.setItemMeta(meta);
            inv.setItem(slot++, item);
        }

        ItemStack createBtn = new ItemStack(Material.EMERALD_BLOCK);
        ItemMeta crMeta = createBtn.getItemMeta();
        crMeta.displayName(Component.text("Создать новый префикс", NamedTextColor.GREEN));
        crMeta.lore(List.of(Component.text("Используйте /apref create <id> <текст> <#hex1,#hex2>", NamedTextColor.GRAY)));
        createBtn.setItemMeta(crMeta);
        inv.setItem(49, createBtn);

        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        if (title.equals("Выбор суффикса")) {
            event.setCancelled(true);
            if (clicked.getType() == Material.BARRIER) {
                plugin.getManager().setPlayerPrefix(player.getUniqueId(), null);
                plugin.refreshTab(player);
                player.sendMessage(Component.text("Суффикс снят.", NamedTextColor.YELLOW));
                player.closeInventory();
                return;
            }
            int idx = event.getRawSlot() - 10;
            List<PrefixDefinition> list = new ArrayList<>(plugin.getManager().getAll());
            if (idx >= 0 && idx < list.size()) {
                PrefixDefinition def = list.get(idx);
                if (!player.hasPermission(def.permission()) && !player.hasPermission("kvassmp.prefix.admin")) {
                    player.sendMessage(Component.text("У вас нет прав на этот суффикс.", NamedTextColor.RED));
                    return;
                }
                plugin.getManager().setPlayerPrefix(player.getUniqueId(), def.id());
                plugin.refreshTab(player);
                player.sendMessage(Component.text("Выбран суффикс: ", NamedTextColor.GRAY)
                        .append(GradientUtil.animatedGradient(def.suffix(), def.colors(), 0)));
                player.closeInventory();
            }
        } else if (title.equals("Админ-панель суффиксов")) {
            event.setCancelled(true);
            int slot = event.getRawSlot();
            List<PrefixDefinition> list = new ArrayList<>(plugin.getManager().getAll());
            if (slot >= 0 && slot < list.size()) {
                PrefixDefinition def = list.get(slot);
                if (event.isLeftClick()) {
                    plugin.getManager().addColor(def.id(), "#FF0055");
                    player.sendMessage(Component.text("Добавлен цвет #FF0055 к " + def.id(), NamedTextColor.GREEN));
                } else if (event.isRightClick()) {
                    PrefixDefinition updated = new PrefixDefinition(
                            def.id(), def.label(), def.suffix(), def.colors(),
                            Math.min(0.5, def.speed() + 0.02), def.permission(), def.icon()
                    );
                    plugin.getManager().createOrUpdatePrefix(updated);
                    player.sendMessage(Component.text("Скорость перелива " + def.id() + ": " + updated.speed(), NamedTextColor.AQUA));
                }
                openAdminMenu(player);
            }
        }
    }
}
