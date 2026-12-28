package ru.kvassmp.prefix;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class PrefixManager {

    private final KvasSMPPrefixPlugin plugin;
    private final Map<String, PrefixDefinition> prefixes = new LinkedHashMap<>();
    private final Map<UUID, String> playerSelection = new HashMap<>();

    private File playersFile;
    private FileConfiguration playersCfg;

    public PrefixManager(KvasSMPPrefixPlugin plugin) {
        this.plugin = plugin;
        loadPrefixes();
        loadPlayers();
    }

    public void loadPrefixes() {
        prefixes.clear();
        FileConfiguration cfg = plugin.getConfig();
        ConfigurationSection section = cfg.getConfigurationSection("prefixes");
        if (section == null) return;

        for (String id : section.getKeys(false)) {
            ConfigurationSection item = section.getConfigurationSection(id);
            if (item == null) continue;
            prefixes.put(id.toLowerCase(Locale.ROOT), new PrefixDefinition(
                    id.toLowerCase(Locale.ROOT),
                    item.getString("label", id),
                    item.getString("suffix", "[" + id + "]"),
                    item.getStringList("colors"),
                    item.getDouble("speed", 0.08),
                    item.getString("permission", "kvassmp.prefix." + id),
                    item.getString("icon", "NAME_TAG")
            ));
        }
    }

    public void createOrUpdatePrefix(PrefixDefinition def) {
        prefixes.put(def.id().toLowerCase(Locale.ROOT), def);
        String base = "prefixes." + def.id().toLowerCase(Locale.ROOT);
        FileConfiguration cfg = plugin.getConfig();
        cfg.set(base + ".label", def.label());
        cfg.set(base + ".suffix", def.suffix());
        cfg.set(base + ".colors", def.colors());
        cfg.set(base + ".speed", def.speed());
        cfg.set(base + ".permission", def.permission());
        cfg.set(base + ".icon", def.icon());
        plugin.saveConfig();
    }

    public void addColor(String id, String hex) {
        PrefixDefinition current = prefixes.get(id.toLowerCase(Locale.ROOT));
        if (current == null) return;
        List<String> updated = new ArrayList<>(current.colors());
        updated.add(hex);
        createOrUpdatePrefix(new PrefixDefinition(
                current.id(), current.label(), current.suffix(),
                updated, current.speed(), current.permission(), current.icon()
        ));
    }

    public Collection<PrefixDefinition> getAll() {
        return prefixes.values();
    }

    public PrefixDefinition get(String id) {
        return id == null ? null : prefixes.get(id.toLowerCase(Locale.ROOT));
    }

    public void setPlayerPrefix(UUID uuid, String prefixId) {
        if (prefixId == null) {
            playerSelection.remove(uuid);
            playersCfg.set(uuid.toString(), null);
        } else {
            String key = prefixId.toLowerCase(Locale.ROOT);
            playerSelection.put(uuid, key);
            playersCfg.set(uuid.toString(), key);
        }
        savePlayers();
    }

    public PrefixDefinition getPlayerPrefix(UUID uuid) {
        String id = playerSelection.get(uuid);
        return id == null ? null : prefixes.get(id);
    }

    private void loadPlayers() {
        playersFile = new File(plugin.getDataFolder(), "players.yml");
        if (!playersFile.exists()) {
            try {
                playersFile.getParentFile().mkdirs();
                playersFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Не удалось создать players.yml: " + e.getMessage());
            }
        }
        playersCfg = YamlConfiguration.loadConfiguration(playersFile);
        for (String key : playersCfg.getKeys(false)) {
            try {
                playerSelection.put(UUID.fromString(key), playersCfg.getString(key));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    private void savePlayers() {
        try {
            playersCfg.save(playersFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Не удалось сохранить players.yml: " + e.getMessage());
        }
    }
}
