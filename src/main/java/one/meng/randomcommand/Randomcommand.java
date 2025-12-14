package one.meng.randomcommand;

import one.meng.randomcommand.command.RandomCommandExecutor;
import one.meng.randomcommand.command.RandomCommandTabCompleter;
import one.meng.randomcommand.manager.ConfigManager;
import one.meng.randomcommand.manager.CooldownManager;
import one.meng.randomcommand.service.CommandExecutorService;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class Randomcommand extends JavaPlugin {

    private static Randomcommand instance;

    private ConfigManager configManager;
    private CooldownManager cooldownManager;
    private CommandExecutorService commandExecutorService;

    @Override
    public void onEnable() {
        instance = this;

        // 初始化管理器
        configManager = new ConfigManager(this);
        cooldownManager = new CooldownManager();

        // 加载配置
        configManager.loadAll();

        // 检查 PlaceholderAPI
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            getLogger().info("已检测到 PlaceholderAPI，变量解析已启用");
        } else {
            getLogger().warning("未检测到 PlaceholderAPI，部分变量功能将不可用");
        }

        // 初始化指令执行服务
        commandExecutorService = new CommandExecutorService(this, configManager, cooldownManager);

        // 注册命令
        registerCommands();

        // 启动冷却清理任务（每5分钟清理一次过期记录）
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> {
            cooldownManager.cleanup();
        }, 6000L, 6000L);

        getLogger().info("RandomCommand 插件已启用！");
        getLogger().info("已加载 " + configManager.getCommandGroupNames().size() + " 个指令组");
    }

    @Override
    public void onDisable() {
        // 清理资源
        if (cooldownManager != null) {
            cooldownManager.clearAll();
        }

        getLogger().info("RandomCommand 插件已禁用！");
    }

    private void registerCommands() {
        PluginCommand rcCommand = getCommand("randomcommand");
        if (rcCommand != null) {
            RandomCommandExecutor executor = new RandomCommandExecutor(this, configManager, commandExecutorService);
            RandomCommandTabCompleter tabCompleter = new RandomCommandTabCompleter(configManager);

            rcCommand.setExecutor(executor);
            rcCommand.setTabCompleter(tabCompleter);
        } else {
            getLogger().severe("无法注册命令！请检查 plugin.yml 配置");
        }
    }

    /**
     * 获取插件实例
     */
    public static Randomcommand getInstance() {
        return instance;
    }

    /**
     * 获取配置管理器
     */
    public ConfigManager getConfigManager() {
        return configManager;
    }

    /**
     * 获取冷却管理器
     */
    public CooldownManager getCooldownManager() {
        return cooldownManager;
    }

    /**
     * 获取指令执行服务
     */
    public CommandExecutorService getCommandExecutorService() {
        return commandExecutorService;
    }
}
