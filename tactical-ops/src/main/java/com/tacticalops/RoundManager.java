package com.tacticalops;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;
import net.minecraft.world.Heightmap;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class RoundManager {
    public enum Team {
        ALPHA,
        BRAVO
    }

    private static final int START_MONEY = 800;
    private static final int FREEZE_TICKS = 100;
    private static final int ROUND_TICKS = 3600;
    private static final int RESTART_TICKS = 100;
    private static final Map<UUID, Team> TEAMS = new HashMap<>();
    private static final Map<UUID, Integer> MONEY = new HashMap<>();
    private static final Map<Team, Integer> SCORES = new EnumMap<>(Team.class);

    private static boolean roundActive;
    private static int freezeTicks;
    private static int roundTicks;
    private static int restartTicks;

    static {
        for (Team team : Team.values()) {
            SCORES.put(team, 0);
        }
    }

    private RoundManager() {
    }

    public static boolean join(ServerPlayerEntity player, Team team) {
        if (roundActive) {
            player.sendMessage(Text.translatable("message.tacticalops.join_during_round"), true);
            return false;
        }
        TEAMS.put(player.getUuid(), team);
        MONEY.putIfAbsent(player.getUuid(), START_MONEY);
        removeTacticalItems(player);
        giveStarter(player);
        player.sendMessage(Text.translatable("message.tacticalops.joined", teamText(team)), false);
        status(player);
        return true;
    }

    public static void leave(ServerPlayerEntity player) {
        TEAMS.remove(player.getUuid());
        MONEY.remove(player.getUuid());
        removeTacticalItems(player);
        player.sendMessage(Text.translatable("message.tacticalops.left"), false);
        MinecraftServer server = player.getServer();
        if (server != null) {
            checkRoundEnd(server);
        }
    }

    public static boolean buy(ServerPlayerEntity player, String id) {
        if (!TEAMS.containsKey(player.getUuid())) {
            player.sendMessage(Text.translatable("message.tacticalops.join_required"), true);
            return false;
        }
        if (roundActive && freezeTicks == 0) {
            player.sendMessage(Text.translatable("message.tacticalops.buy_closed"), true);
            return false;
        }
        if (TacticalItems.byBuyId(id) == null) {
            player.sendMessage(Text.translatable("message.tacticalops.unknown_item"), true);
            return false;
        }
        int price = TacticalItems.price(id);
        int money = getMoney(player.getUuid());
        if (money < price) {
            player.sendMessage(Text.translatable("message.tacticalops.not_enough_money", price, money), true);
            return false;
        }
        MONEY.put(player.getUuid(), money - price);
        ItemStack stack = new ItemStack(TacticalItems.byBuyId(id));
        if (stack.getItem() == TacticalItems.VEST) {
            player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, stack);
        } else if (stack.getItem() == TacticalItems.HELMET) {
            player.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, stack);
        } else {
            give(player, stack);
        }
        player.sendMessage(Text.translatable("message.tacticalops.bought", stack.getName(), money - price), false);
        return true;
    }

    public static void practice(ServerPlayerEntity player) {
        if (roundActive) {
            player.sendMessage(Text.translatable("message.tacticalops.join_during_round"), true);
            return;
        }
        TEAMS.putIfAbsent(player.getUuid(), Team.ALPHA);
        MONEY.put(player.getUuid(), 10000);
        removeTacticalItems(player);
        give(player, new ItemStack(TacticalItems.RIFLE));
        give(player, new ItemStack(TacticalItems.SMG));
        give(player, new ItemStack(TacticalItems.PISTOL));
        give(player, new ItemStack(TacticalItems.KNIFE));
        player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(TacticalItems.VEST));
        player.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new ItemStack(TacticalItems.HELMET));
        player.sendMessage(Text.translatable("message.tacticalops.practice_given"), false);
    }

    public static boolean start(MinecraftServer server) {
        if (roundActive || onlineCount(server, Team.ALPHA) == 0 || onlineCount(server, Team.BRAVO) == 0) {
            return false;
        }
        roundActive = true;
        freezeTicks = FREEZE_TICKS;
        roundTicks = ROUND_TICKS;
        restartTicks = 0;
        preparePlayers(server, Team.ALPHA);
        preparePlayers(server, Team.BRAVO);
        announce(server, "message.tacticalops.round_started");
        return true;
    }

    public static boolean stop(MinecraftServer server) {
        if (!roundActive) {
            return false;
        }
        roundActive = false;
        freezeTicks = 0;
        roundTicks = 0;
        restartTicks = 0;
        announce(server, "message.tacticalops.round_stopped");
        return true;
    }

    public static boolean canShoot(PlayerEntity player) {
        return TEAMS.containsKey(player.getUuid()) && (!roundActive || freezeTicks == 0) && restartTicks == 0;
    }

    public static boolean canDamage(Entity attacker, Entity target) {
        if (!roundActive || !(attacker instanceof PlayerEntity player) || !(target instanceof PlayerEntity victim)) {
            return true;
        }
        Team attackerTeam = TEAMS.get(player.getUuid());
        Team victimTeam = TEAMS.get(victim.getUuid());
        return attackerTeam == null || victimTeam == null || attackerTeam != victimTeam;
    }

    public static int getMoney(UUID uuid) {
        return MONEY.getOrDefault(uuid, 0);
    }

    public static void status(ServerPlayerEntity player) {
        Team team = TEAMS.get(player.getUuid());
        if (team == null) {
            player.sendMessage(Text.translatable("message.tacticalops.join_required"), false);
        } else {
            player.sendMessage(Text.translatable("message.tacticalops.team", teamText(team)), false);
            player.sendMessage(Text.translatable("message.tacticalops.money", getMoney(player.getUuid())), false);
        }
        player.sendMessage(Text.translatable("message.tacticalops.score", SCORES.get(Team.ALPHA), SCORES.get(Team.BRAVO)), false);
        if (roundActive) {
            if (freezeTicks > 0) {
                player.sendMessage(Text.translatable("message.tacticalops.freeze", (freezeTicks + 19) / 20), false);
            } else {
                player.sendMessage(Text.translatable("message.tacticalops.round_active", roundTicks / 20), false);
            }
        } else {
            player.sendMessage(Text.translatable("message.tacticalops.round_idle"), false);
        }
    }

    public static void onServerTick(MinecraftServer server) {
        if (restartTicks > 0) {
            restartTicks--;
            if (restartTicks == 0) {
                start(server);
            }
            return;
        }
        if (!roundActive) {
            return;
        }
        if (freezeTicks > 0) {
            freezeTicks--;
            if (freezeTicks == 0) {
                announce(server, "message.tacticalops.fight");
            }
            return;
        }
        roundTicks--;
        if (roundTicks <= 0) {
            endByTime(server);
            return;
        }
        checkRoundEnd(server);
    }

    public static void onDeath(LivingEntity entity, DamageSource damageSource) {
        if (!(entity instanceof ServerPlayerEntity player) || !roundActive || !TEAMS.containsKey(player.getUuid())) {
            return;
        }
        if (damageSource.getAttacker() instanceof ServerPlayerEntity killer && canDamage(killer, player)) {
            addMoney(killer, 300);
        }
        MinecraftServer server = player.getServer();
        if (server != null) {
            checkRoundEnd(server);
        }
    }

    public static void onDisconnect(ServerPlayerEntity player, MinecraftServer server) {
        TEAMS.remove(player.getUuid());
        MONEY.remove(player.getUuid());
        checkRoundEnd(server);
    }

    public static void reset() {
        TEAMS.clear();
        MONEY.clear();
        for (Team team : Team.values()) {
            SCORES.put(team, 0);
        }
        roundActive = false;
        freezeTicks = 0;
        roundTicks = 0;
        restartTicks = 0;
    }

    private static void preparePlayers(MinecraftServer server, Team team) {
        ServerWorld world = server.getOverworld();
        BlockPos spawn = world.getSpawnPos();
        int index = 0;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (TEAMS.get(player.getUuid()) != team) {
                continue;
            }
            player.setHealth(player.getMaxHealth());
            player.clearStatusEffects();
            player.extinguish();
            player.changeGameMode(GameMode.SURVIVAL);
            player.getInventory().clear();
            MONEY.putIfAbsent(player.getUuid(), START_MONEY);
            giveStarter(player);
            int direction = team == Team.ALPHA ? 1 : -1;
            int x = spawn.getX() + direction * (6 + index * 2);
            int z = spawn.getZ() + direction * 6;
            int y = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z);
            float yaw = team == Team.ALPHA ? 90.0F : -90.0F;
            player.teleport(world, x + 0.5, y + 0.1, z + 0.5, yaw, 0.0F);
            index++;
        }
    }

    private static void checkRoundEnd(MinecraftServer server) {
        if (!roundActive || freezeTicks > 0) {
            return;
        }
        int alphaAlive = aliveCount(server, Team.ALPHA);
        int bravoAlive = aliveCount(server, Team.BRAVO);
        if (alphaAlive == 0 || bravoAlive == 0) {
            if (alphaAlive == 0 && bravoAlive == 0) {
                endRound(server, null);
            } else {
                endRound(server, alphaAlive > 0 ? Team.ALPHA : Team.BRAVO);
            }
        }
    }

    private static void endByTime(MinecraftServer server) {
        int alphaAlive = aliveCount(server, Team.ALPHA);
        int bravoAlive = aliveCount(server, Team.BRAVO);
        if (alphaAlive == bravoAlive) {
            endRound(server, null);
        } else {
            endRound(server, alphaAlive > bravoAlive ? Team.ALPHA : Team.BRAVO);
        }
    }

    private static void endRound(MinecraftServer server, Team winner) {
        roundActive = false;
        freezeTicks = 0;
        roundTicks = 0;
        if (winner == null) {
            announce(server, "message.tacticalops.draw");
        } else {
            SCORES.put(winner, SCORES.get(winner) + 1);
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (TEAMS.containsKey(player.getUuid())) {
                    addMoney(player, TEAMS.get(player.getUuid()) == winner ? 3000 : 1900);
                }
            }
            announce(server, "message.tacticalops.round_won", teamText(winner));
        }
        restartTicks = RESTART_TICKS;
    }

    private static int onlineCount(MinecraftServer server, Team team) {
        int count = 0;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (TEAMS.get(player.getUuid()) == team) {
                count++;
            }
        }
        return count;
    }

    private static int aliveCount(MinecraftServer server, Team team) {
        int count = 0;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (TEAMS.get(player.getUuid()) == team && player.isAlive() && !player.isSpectator()) {
                count++;
            }
        }
        return count;
    }

    private static void addMoney(ServerPlayerEntity player, int amount) {
        MONEY.put(player.getUuid(), getMoney(player.getUuid()) + amount);
    }

    private static void giveStarter(ServerPlayerEntity player) {
        give(player, new ItemStack(TacticalItems.KNIFE));
        give(player, new ItemStack(TacticalItems.PISTOL));
    }

    private static void give(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    private static void removeTacticalItems(ServerPlayerEntity player) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && TacticalItems.isTactical(stack.getItem())) {
                player.getInventory().removeStack(i, stack.getCount());
            }
        }
    }

    private static Text teamText(Team team) {
        return Text.translatable("team.tacticalops." + team.name().toLowerCase(Locale.ROOT)).formatted(team == Team.ALPHA ? Formatting.AQUA : Formatting.RED);
    }

    private static void announce(MinecraftServer server, String key, Object... args) {
        server.getPlayerManager().broadcast(Text.translatable(key, args), false);
    }
}
