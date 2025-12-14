package one.meng.randomcommand.manager;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 冷却时间管理器
 */
public class CooldownManager {

    // 存储格式: "UUID:groupName" -> 过期时间戳
    private final Map<String, Long> cooldowns = new ConcurrentHashMap<>();

    /**
     * 检查玩家是否在冷却中
     * @param playerId 玩家UUID
     * @param groupName 指令组名称
     * @return 是否在冷却中
     */
    public boolean isOnCooldown(UUID playerId, String groupName) {
        String key = buildKey(playerId, groupName);
        Long expireTime = cooldowns.get(key);
        if (expireTime == null) {
            return false;
        }
        if (System.currentTimeMillis() >= expireTime) {
            cooldowns.remove(key);
            return false;
        }
        return true;
    }

    /**
     * 获取剩余冷却时间（秒）
     * @param playerId 玩家UUID
     * @param groupName 指令组名称
     * @return 剩余秒数，如果不在冷却中返回0
     */
    public long getRemainingCooldown(UUID playerId, String groupName) {
        String key = buildKey(playerId, groupName);
        Long expireTime = cooldowns.get(key);
        if (expireTime == null) {
            return 0;
        }
        long remaining = (expireTime - System.currentTimeMillis()) / 1000;
        return Math.max(0, remaining);
    }

    /**
     * 设置冷却时间
     * @param playerId 玩家UUID
     * @param groupName 指令组名称
     * @param seconds 冷却秒数
     */
    public void setCooldown(UUID playerId, String groupName, int seconds) {
        if (seconds <= 0) {
            return;
        }
        String key = buildKey(playerId, groupName);
        long expireTime = System.currentTimeMillis() + (seconds * 1000L);
        cooldowns.put(key, expireTime);
    }

    /**
     * 清除玩家的冷却时间
     * @param playerId 玩家UUID
     * @param groupName 指令组名称
     */
    public void clearCooldown(UUID playerId, String groupName) {
        String key = buildKey(playerId, groupName);
        cooldowns.remove(key);
    }

    /**
     * 清除玩家所有冷却时间
     * @param playerId 玩家UUID
     */
    public void clearAllCooldowns(UUID playerId) {
        String prefix = playerId.toString() + ":";
        cooldowns.keySet().removeIf(key -> key.startsWith(prefix));
    }

    /**
     * 清除所有冷却时间
     */
    public void clearAll() {
        cooldowns.clear();
    }

    /**
     * 清理过期的冷却记录
     */
    public void cleanup() {
        long now = System.currentTimeMillis();
        cooldowns.entrySet().removeIf(entry -> entry.getValue() <= now);
    }

    private String buildKey(UUID playerId, String groupName) {
        return playerId.toString() + ":" + groupName.toLowerCase();
    }
}
