package one.meng.randomcommand.manager;

import one.meng.randomcommand.Randomcommand;
import one.meng.randomcommand.model.CommandGroup;
import one.meng.randomcommand.model.ExecutorType;
import one.meng.randomcommand.model.RandomCommand;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.logging.Level;

/**
 * 配置管理器
 */
public class ConfigManager {

    private final Randomcommand plugin;

    private FileConfiguration config;
    private FileConfiguration commandsConfig;
    private FileConfiguration messagesConfig;

    private File commandsFile;
    private File messagesFile;

    private final Map<String, CommandGroup> commandGroups = new HashMap<>();
    private final Set<String> blacklistedCommands = new HashSet<>();

    private boolean debug;
    private int defaultCooldown;
    private boolean logExecutions;
    private boolean papiEnabled;
    private boolean allowConsole;

    public ConfigManager(Randomcommand plugin) {
        this.plugin = plugin;
    }

    /**
     * 加载所有配置
     */
    public void loadAll() {
        loadConfig();
        loadCommands();
        loadMessages();
    }

    /**
     * 重新加载所有配置
     */
    public void reloadAll() {
        commandGroups.clear();
        blacklistedCommands.clear();
        loadAll();
    }

    private void loadConfig() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        config = plugin.getConfig();

        debug = config.getBoolean("debug", false);
        defaultCooldown = config.getInt("default-cooldown", 5);
        logExecutions = config.getBoolean("log-executions", true);
        papiEnabled = config.getBoolean("placeholder-api.enabled", true);
        allowConsole = config.getBoolean("security.allow-console", true);

        List<String> blacklist = config.getStringList("security.blacklisted-commands");
        for (String cmd : blacklist) {
            blacklistedCommands.add(cmd.toLowerCase());
        }
    }

    private void loadCommands() {
        commandsFile = new File(plugin.getDataFolder(), "commands.yml");
        if (!commandsFile.exists()) {
            plugin.saveResource("commands.yml", false);
        }
        commandsConfig = YamlConfiguration.loadConfiguration(commandsFile);

        ConfigurationSection groupsSection = commandsConfig.getConfigurationSection("groups");
        if (groupsSection == null) {
            return;
        }

        for (String groupName : groupsSection.getKeys(false)) {
            ConfigurationSection groupSection = groupsSection.getConfigurationSection(groupName);
            if (groupSection == null) continue;

            String description = groupSection.getString("description", "");
            String permission = groupSection.getString("permission", "");
            int cooldown = groupSection.getInt("cooldown", defaultCooldown);

            List<RandomCommand> commands = new ArrayList<>();
            List<Map<?, ?>> commandsList = groupSection.getMapList("commands");

            for (Map<?, ?> cmdMap : commandsList) {
                String command = String.valueOf(cmdMap.get("command"));
                int weight = cmdMap.get("weight") instanceof Number ? ((Number) cmdMap.get("weight")).intValue() : 1;
                Object executorObj = cmdMap.get("executor");
                String executorStr = executorObj != null ? String.valueOf(executorObj) : "CONSOLE";
                ExecutorType executor;
                try {
                    executor = ExecutorType.valueOf(executorStr.toUpperCase());
                } catch (IllegalArgumentException e) {
                    executor = ExecutorType.CONSOLE;
                }
                Object messageObj = cmdMap.get("message");
                String message = messageObj != null ? String.valueOf(messageObj) : "";

                commands.add(new RandomCommand(command, weight, executor, message));
            }

            CommandGroup group = new CommandGroup(groupName, description, permission, cooldown, commands);
            commandGroups.put(groupName.toLowerCase(), group);

            if (debug) {
                plugin.getLogger().info("Loaded command group: " + groupName + " with " + commands.size() + " commands");
            }
        }

        plugin.getLogger().info("Loaded " + commandGroups.size() + " command groups");
    }

    private void loadMessages() {
        messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);
    }

    /**
     * 获取消息
     */
    public String getMessage(String path) {
        String prefix = messagesConfig.getString("prefix", "&8[&6RandomCmd&8] ");
        String message = messagesConfig.getString("messages." + path, "&cMessage not found: " + path);
        return colorize(prefix + message);
    }

    /**
     * 获取消息（不带前缀）
     */
    public String getMessageNoPrefix(String path) {
        String message = messagesConfig.getString("messages." + path, "&cMessage not found: " + path);
        return colorize(message);
    }

    /**
     * 获取消息列表
     */
    public List<String> getMessageList(String path) {
        String prefix = messagesConfig.getString("prefix", "&8[&6RandomCmd&8] ");
        List<String> messages = messagesConfig.getStringList("messages." + path);
        List<String> result = new ArrayList<>();
        for (String msg : messages) {
            result.add(colorize(prefix + msg));
        }
        return result;
    }

    /**
     * 颜色代码转换
     */
    public String colorize(String text) {
        if (text == null) return "";
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    /**
     * 获取指令组
     */
    public CommandGroup getCommandGroup(String name) {
        return commandGroups.get(name.toLowerCase());
    }

    /**
     * 获取所有指令组
     */
    public Collection<CommandGroup> getAllCommandGroups() {
        return commandGroups.values();
    }

    /**
     * 获取所有指令组名称
     */
    public Set<String> getCommandGroupNames() {
        return commandGroups.keySet();
    }

    /**
     * 检查指令是否在黑名单中
     */
    public boolean isBlacklisted(String command) {
        String cmd = command.toLowerCase().trim();
        if (cmd.startsWith("/")) {
            cmd = cmd.substring(1);
        }
        String baseCmd = cmd.split(" ")[0];
        return blacklistedCommands.contains(baseCmd);
    }

    // Getters
    public boolean isDebug() {
        return debug;
    }

    public int getDefaultCooldown() {
        return defaultCooldown;
    }

    public boolean isLogExecutions() {
        return logExecutions;
    }

    public boolean isPapiEnabled() {
        return papiEnabled;
    }

    public boolean isAllowConsole() {
        return allowConsole;
    }
}
