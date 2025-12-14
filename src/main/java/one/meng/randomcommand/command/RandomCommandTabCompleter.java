package one.meng.randomcommand.command;

import one.meng.randomcommand.manager.ConfigManager;
import one.meng.randomcommand.model.CommandGroup;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Tab 补全处理器
 */
public class RandomCommandTabCompleter implements TabCompleter {

    private final ConfigManager configManager;

    private static final List<String> SUB_COMMANDS = Arrays.asList(
            "run", "list", "info", "reload", "help"
    );

    public RandomCommandTabCompleter(ConfigManager configManager) {
        this.configManager = configManager;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                 @NotNull String alias, @NotNull String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            // 第一个参数：子命令
            String input = args[0].toLowerCase();
            completions = SUB_COMMANDS.stream()
                    .filter(cmd -> cmd.startsWith(input))
                    .collect(Collectors.toList());
        } else if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            String input = args[1].toLowerCase();

            if (subCommand.equals("run") || subCommand.equals("execute") ||
                subCommand.equals("exec") || subCommand.equals("info")) {
                // 第二个参数：指令组名称
                completions = getAvailableGroups(sender).stream()
                        .filter(group -> group.toLowerCase().startsWith(input))
                        .collect(Collectors.toList());
            }
        }

        return completions;
    }

    /**
     * 获取发送者有权限使用的指令组
     */
    private List<String> getAvailableGroups(CommandSender sender) {
        List<String> groups = new ArrayList<>();
        for (CommandGroup group : configManager.getAllCommandGroups()) {
            if (group.getPermission().isEmpty() || sender.hasPermission(group.getPermission())) {
                groups.add(group.getName());
            }
        }
        return groups;
    }
}
