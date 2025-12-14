package one.meng.randomcommand.command;

import one.meng.randomcommand.Randomcommand;
import one.meng.randomcommand.manager.ConfigManager;
import one.meng.randomcommand.model.CommandGroup;
import one.meng.randomcommand.service.CommandExecutorService;
import one.meng.randomcommand.service.CommandExecutorService.ExecutionResult;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * 主命令处理器
 */
public class RandomCommandExecutor implements CommandExecutor {

    private final Randomcommand plugin;
    private final ConfigManager configManager;
    private final CommandExecutorService executorService;

    public RandomCommandExecutor(Randomcommand plugin, ConfigManager configManager, CommandExecutorService executorService) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.executorService = executorService;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "run":
            case "execute":
            case "exec":
                return handleRun(sender, args);
            case "list":
            case "ls":
                return handleList(sender);
            case "info":
                return handleInfo(sender, args);
            case "reload":
                return handleReload(sender);
            case "help":
            case "?":
            default:
                sendHelp(sender);
                return true;
        }
    }

    private boolean handleRun(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(configManager.getMessage("group-not-found").replace("%group%", ""));
            return true;
        }

        String groupName = args[1];
        ExecutionResult result = executorService.execute(sender, groupName);

        switch (result) {
            case SUCCESS:
                // 消息已在 executorService 中发送
                break;
            case GROUP_NOT_FOUND:
                sender.sendMessage(configManager.getMessage("group-not-found").replace("%group%", groupName));
                break;
            case NO_PERMISSION:
                sender.sendMessage(configManager.getMessage("no-permission"));
                break;
            case ON_COOLDOWN:
                if (sender instanceof Player) {
                    long remaining = executorService.getRemainingCooldown((Player) sender, groupName);
                    sender.sendMessage(configManager.getMessage("cooldown").replace("%time%", String.valueOf(remaining)));
                }
                break;
            case BLACKLISTED:
                sender.sendMessage(configManager.getMessage("blacklisted-command"));
                break;
            case CONSOLE_NOT_ALLOWED:
                sender.sendMessage(configManager.getMessage("console-not-allowed"));
                break;
            case NO_COMMANDS:
            case EXECUTION_FAILED:
                sender.sendMessage(configManager.getMessage("group-not-found").replace("%group%", groupName));
                break;
        }

        return true;
    }

    private boolean handleList(CommandSender sender) {
        if (!sender.hasPermission("randomcommand.list")) {
            sender.sendMessage(configManager.getMessage("no-permission"));
            return true;
        }

        var groups = configManager.getAllCommandGroups();
        if (groups.isEmpty()) {
            sender.sendMessage(configManager.getMessage("list-empty"));
            return true;
        }

        sender.sendMessage(configManager.getMessageNoPrefix("list-header"));
        for (CommandGroup group : groups) {
            // 只显示有权限的组
            if (group.getPermission().isEmpty() || sender.hasPermission(group.getPermission())) {
                String item = configManager.getMessageNoPrefix("list-item")
                        .replace("%group%", group.getName())
                        .replace("%description%", group.getDescription());
                sender.sendMessage(item);
            }
        }

        return true;
    }

    private boolean handleInfo(CommandSender sender, String[] args) {
        if (!sender.hasPermission("randomcommand.info")) {
            sender.sendMessage(configManager.getMessage("no-permission"));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(configManager.getMessage("group-not-found").replace("%group%", ""));
            return true;
        }

        String groupName = args[1];
        CommandGroup group = configManager.getCommandGroup(groupName);

        if (group == null) {
            sender.sendMessage(configManager.getMessage("group-not-found").replace("%group%", groupName));
            return true;
        }

        sender.sendMessage(configManager.getMessageNoPrefix("info-header").replace("%group%", group.getName()));
        sender.sendMessage(configManager.getMessageNoPrefix("info-description").replace("%description%", group.getDescription()));
        sender.sendMessage(configManager.getMessageNoPrefix("info-permission").replace("%permission%",
                group.getPermission().isEmpty() ? "无" : group.getPermission()));
        sender.sendMessage(configManager.getMessageNoPrefix("info-cooldown").replace("%cooldown%", String.valueOf(group.getCooldown())));
        sender.sendMessage(configManager.getMessageNoPrefix("info-commands").replace("%count%", String.valueOf(group.getCommands().size())));

        return true;
    }

    private boolean handleReload(CommandSender sender) {
        if (!sender.hasPermission("randomcommand.reload")) {
            sender.sendMessage(configManager.getMessage("no-permission"));
            return true;
        }

        configManager.reloadAll();
        sender.sendMessage(configManager.getMessage("reload-success"));
        return true;
    }

    private void sendHelp(CommandSender sender) {
        List<String> helpMessages = configManager.getMessageList("help");
        for (String msg : helpMessages) {
            sender.sendMessage(msg);
        }
    }
}
