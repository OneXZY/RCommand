package one.meng.randomcommand.model;

/**
 * 随机指令数据模型
 */
public class RandomCommand {

    private final String command;
    private final int weight;
    private final ExecutorType executor;
    private final String message;

    public RandomCommand(String command, int weight, ExecutorType executor, String message) {
        this.command = command;
        this.weight = weight;
        this.executor = executor;
        this.message = message;
    }

    public String getCommand() {
        return command;
    }

    public int getWeight() {
        return weight;
    }

    public ExecutorType getExecutor() {
        return executor;
    }

    public String getMessage() {
        return message;
    }
}
