package com.craftwar.holograms;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class CraftWarHolograms extends JavaPlugin {

    private HologramManager manager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        manager = new HologramManager(this);
        manager.load();
        manager.spawnAll();
        manager.startTask();

        HologramCommand handler = new HologramCommand(this);
        PluginCommand command = getCommand("cwh");
        if (command != null) {
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }
        getLogger().info("CraftWarHolograms activado con " + manager.all().size() + " hologramas.");
    }

    @Override
    public void onDisable() {
        if (manager != null) {
            manager.stopTask();
            manager.save();
            manager.despawnAll();
        }
    }

    public HologramManager getManager() {
        return manager;
    }
}
