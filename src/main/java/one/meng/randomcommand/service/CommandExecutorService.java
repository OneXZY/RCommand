package one.meng.randomcommand.service;

import me.clip.placeholderapi.PlaceholderAPI;
import one.meng.randomcommand.Randomcommand;
import one.meng.randomcommand.manager.ConfigManager;
import one.meng.randomcommand.manager.CooldownManager;
import one.meng.randomcommand.model.CommandGroup;
import one.meng.randomcommand.model.ExecutorType;
import one.meng.randomcommand.model.RandomCommand;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * 指令执行服务
 */
public class CommandExecutorService {

    private final Randomcommand plugin;
    private final ConfigManager configManager;
    private final CooldownManager cooldownManager;
    private final boolean papiAvailable;

    public CommandExecutorService(Randomcommand plugin, ConfigManager configManager, CooldownManager cooldownManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.cooldownManager = cooldownManager;
        this.papiAvailable = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
    }

    /**
     * 执行随机指令组
     * @param sender 命令发送者
     * @param groupName 指令组名称
     * @return 执行结果
     */
    public ExecutionResult execute(CommandSender sender, String groupName) {
        // 获取指令组
        CommandGroup group = configManager.getCommandGroup(groupName);
        if (group == null) {
            return ExecutionResult.GROUP_NOT_FOUND;
        }

        // 检查权限
        if (!group.getPermission().isEmpty() && !sender.hasPermission(group.getPermission())) {
            return ExecutionResult.NO_PERMISSION;
        }

        // 检查是否为玩家
        Player player = null;
        if (sender instanceof Player) {
            player = (Player) sender;
        } else {
            // 控制台执行
            if (!configManager.isAllowConsole()) {
                return ExecutionResult.CONSOLE_NOT_ALLOWED;
            }
        }

        // 检查冷却（仅对玩家，且没有绕过权限）
        if (player != null) {
            if (!player.hasPermission("randomcommand.bypass.cooldown")
                    && cooldownManager.isOnCooldown(player.getUniqueId(), groupName)) {
                return ExecutionResult.ON_COOLDOWN;
            }
        }

        // 选择随机指令
        RandomCommand randomCmd = group.selectRandomCommand();
        if (randomCmd == null) {
            return ExecutionResult.NO_COMMANDS;
        }

        // 检查黑名单
        if (configManager.isBlacklisted(randomCmd.getCommand())) {
            return ExecutionResult.BLACKLISTED;
        }

        // 解析变量
        String command = randomCmd.getCommand();
        String message = randomCmd.getMessage();

        if (player != null) {
            command = parsePlaceholders(command, player);
            message = parsePlaceholders(message, player);
        }

        // 执行指令
        boolean success = executeCommand(sender, player, command, randomCmd.getExecutor());

        if (success) {
            // 设置冷却（仅对玩家）
            if (player != null && group.getCooldown() > 0) {
                cooldownManager.setCooldown(player.getUniqueId(), groupName, group.getCooldown());
            }

            // 发送消息
            if (message != null && !message.isEmpty()) {
                sender.sendMessage(configManager.colorize(message));
            }

            // 记录日志
            if (configManager.isLogExecutions()) {
                plugin.getLogger().info(String.format(
                        "[执行] %s 执行了指令组 '%s' -> %s",
                        sender.getName(),
                        groupName,
                        command
                ));
            }

            return ExecutionResult.SUCCESS;
        }

        return ExecutionResult.EXECUTION_FAILED;
    }

    /**
     * 获取剩余冷却时间
     */
    public long getRemainingCooldown(Player player, String groupName) {
        return cooldownManager.getRemainingCooldown(player.getUniqueId(), groupName);
    }

    /**
     * 解析 PlaceholderAPI 变量
     */
    private String parsePlaceholders(String text, Player player) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        // 内置变量替换
        text = text.replace("%player_name%", player.getName());
        text = text.replace("%player_uuid%", player.getUniqueId().toString());
        text = text.replace("%player_world%", player.getWorld().getName());

        // PlaceholderAPI 变量替换
        if (papiAvailable && configManager.isPapiEnabled()) {
            text = PlaceholderAPI.setPlaceholders(player, text);
        }

        return text;
    }

    /**
     * 执行指令
     */
    private boolean executeCommand(CommandSender sender, Player player, String command, ExecutorType executorType) {
        try {
            // 移除开头的斜杠（如果有）
            if (command.startsWith("/")) {
                command = command.substring(1);
            }

            switch (executorType) {
                case PLAYER:
                    if (player != null) {
                        return Bukkit.dispatchCommand(player, command);
                    } else {
                        // 控制台无法以玩家身份执行
                        plugin.getLogger().warning("控制台无法以玩家身份执行指令: " + command);
                        return false;
                    }
                case CONSOLE:
                default:
                    return Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            }
        } catch (Exception e) {
            plugin.getLogger().severe("执行指令时发生错误: " + command);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 执行结果枚举
     */
    public enum ExecutionResult {
        SUCCESS,
        GROUP_NOT_FOUND,
        NO_PERMISSION,
        ON_COOLDOWN,
        NO_COMMANDS,
        BLACKLISTED,
        CONSOLE_NOT_ALLOWED,
        EXECUTION_FAILED
    }
}
