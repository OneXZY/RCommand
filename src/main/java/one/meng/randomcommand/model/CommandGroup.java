package one.meng.randomcommand.model;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 指令组数据模型
 */
public class CommandGroup {

    private final String name;
    private final String description;
    private final String permission;
    private final int cooldown;
    private final List<RandomCommand> commands;
    private final int totalWeight;

    public CommandGroup(String name, String description, String permission, int cooldown, List<RandomCommand> commands) {
        this.name = name;
        this.description = description;
        this.permission = permission;
        this.cooldown = cooldown;
        this.commands = commands;
        this.totalWeight = commands.stream().mapToInt(RandomCommand::getWeight).sum();
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getPermission() {
        return permission;
    }

    public int getCooldown() {
        return cooldown;
    }

    public List<RandomCommand> getCommands() {
        return commands;
    }

    public int getTotalWeight() {
        return totalWeight;
    }

    /**
     * 根据权重随机选择一个指令
     * @return 随机选中的指令
     */
    public RandomCommand selectRandomCommand() {
        if (commands.isEmpty()) {
            return null;
        }

        if (totalWeight <= 0) {
            return commands.get(ThreadLocalRandom.current().nextInt(commands.size()));
        }

        int randomValue = ThreadLocalRandom.current().nextInt(totalWeight);
        int currentWeight = 0;

        for (RandomCommand cmd : commands) {
            currentWeight += cmd.getWeight();
            if (randomValue < currentWeight) {
                return cmd;
            }
        }

        return commands.get(commands.size() - 1);
    }
}
