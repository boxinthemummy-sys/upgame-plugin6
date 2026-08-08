package com.example.upgame;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;

public class UpGamePlugin extends JavaPlugin implements Listener, TabExecutor {

    private boolean gameRunning = false;
    private boolean gamePaused = false;
    private String playerAName = null;
    private String playerBName = null;
    private Player playerA = null;
    private Player playerB = null;
    private BukkitRunnable gameTask = null;

    private float originalWalkSpeed = 0.2f;
    private float originalFlySpeed = 0.1f;

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getCommand("upgame").setExecutor(this);
        getCommand("upgame").setTabCompleter(this);
        getLogger().info("UpGame 플러그인이 활성화되었습니다.");
    }

    @Override
    public void onDisable() {
        stopGame();
        getLogger().info("UpGame 플러그인이 비활성화되었습니다.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§c사용법: /upgame <start|stop|restart|set|status>");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "set":
                if (args.length < 3) {
                    sender.sendMessage("§c사용법: /upgame set <플레이어A> <플레이어B>");
                    return true;
                }
                Player targetA = Bukkit.getPlayerExact(args[1]);
                Player targetB = Bukkit.getPlayerExact(args[2]);
                if (targetA == null || targetB == null) {
                    sender.sendMessage("§c플레이어를 찾을 수 없습니다. (접속 중인 플레이어만 지정 가능)");
                    return true;
                }
                if (targetA.equals(targetB)) {
                    sender.sendMessage("§c같은 플레이어를 A와 B로 지정할 수 없습니다.");
                    return true;
                }
                if (gameRunning) {
                    stopGame();
                }
                playerA = targetA;
                playerB = targetB;
                playerAName = playerA.getName();
                playerBName = playerB.getName();
                sender.sendMessage("§a플레이어 A: " + playerAName + ", 플레이어 B: " + playerBName + " 로 설정되었습니다.");
                break;

            case "start":
                if (playerAName == null || playerBName == null) {
                    sender.sendMessage("§c먼저 /upgame set <A> <B> 로 플레이어를 설정하세요.");
                    return true;
                }
                if (gameRunning && !gamePaused) {
                    sender.sendMessage("§c이미 게임이 진행 중입니다.");
                    return true;
                }
                refreshPlayers();
                if (playerA == null || playerB == null) {
                    sender.sendMessage("§c설정된 플레이어가 접속 중이 아닙니다. 재접속 후 다시 시도하세요.");
                    return true;
                }
                startGame();
                Bukkit.broadcastMessage("§6[UpGame] §e게임이 시작되었습니다! " + playerAName + "(A) & " + playerBName + "(B)");
                break;

            case "stop":
                if (!gameRunning) {
                    sender.sendMessage("§c게임이 진행 중이 아닙니다.");
                    return true;
                }
                stopGame();
                Bukkit.broadcastMessage("§6[UpGame] §c게임이 종료되었습니다.");
                break;

            case "restart":
                if (playerAName == null || playerBName == null) {
                    sender.sendMessage("§c먼저 /upgame set <A> <B> 로 플레이어를 설정하세요.");
                    return true;
                }
                refreshPlayers();
                if (playerA == null || playerB == null) {
                    sender.sendMessage("§c설정된 플레이어가 접속 중이 아닙니다. 재접속 후 다시 시도하세요.");
                    return true;
                }
                if (gameRunning) {
                    stopGame();
                }
                startGame();
                Bukkit.broadcastMessage("§6[UpGame] §e게임이 재시작되었습니다! " + playerAName + "(A) & " + playerBName + "(B)");
                break;

            case "status":
                if (playerAName == null || playerBName == null) {
                    sender.sendMessage("§e설정된 플레이어가 없습니다.");
                } else {
                    String aStatus = (playerA != null && playerA.isOnline()) ? "§a접속중" : "§c오프라인";
                    String bStatus = (playerB != null && playerB.isOnline()) ? "§a접속중" : "§c오프라인";
                    String gameStatus;
                    if (!gameRunning) gameStatus = "§7[대기중]";
                    else if (gamePaused) gameStatus = "§6[일시정지 - 재접속 대기중]";
                    else gameStatus = "§a[진행중]";
                    sender.sendMessage("§eA: " + playerAName + " (" + aStatus + "§e)");
                    sender.sendMessage("§eB: " + playerBName + " (" + bStatus + "§e)");
                    sender.sendMessage("§e상태: " + gameStatus);
                }
                break;

            default:
                sender.sendMessage("§c알 수 없는 명령어입니다. 사용법: /upgame <start|stop|restart|set|status>");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> list = new ArrayList<>();
        if (args.length == 1) {
            list.addAll(Arrays.asList("start", "stop", "restart", "set", "status"));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("set")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                list.add(p.getName());
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("set")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                list.add(p.getName());
            }
        }
        return list;
    }

    private void refreshPlayers() {
        if (playerAName != null) {
            playerA = Bukkit.getPlayerExact(playerAName);
        }
        if (playerBName != null) {
            playerB = Bukkit.getPlayerExact(playerBName);
        }
    }

    private void startGame() {
        gameRunning = true;
        gamePaused = false;

        originalWalkSpeed = playerB.getWalkSpeed();
        originalFlySpeed = playerB.getFlySpeed();
        playerB.setWalkSpeed(0f);
        playerB.setFlySpeed(0f);
        playerB.setGravity(false);
        playerB.setAllowFlight(true);
        playerB.setFlying(false);

        if (gameTask != null) {
            gameTask.cancel();
        }

        gameTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!gameRunning) {
                    stopGame();
                    return;
                }
                if (gamePaused) {
                    return;
                }

                refreshPlayers();
                if (playerA == null || playerB == null || !playerA.isOnline() || !playerB.isOnline()) {
                    return;
                }

                Location aLoc = playerA.getLocation();

                // === B를 A 위 3칸 + 보는 방향 0.4블록 앞으로 텔레포트 ===
                Vector lookDir = aLoc.getDirection().setY(0).normalize();
                Location targetLoc = aLoc.clone()
                    .add(0, 3.0, 0)
                    .add(lookDir.multiply(0.4));
                targetLoc.setYaw(aLoc.getYaw());
                targetLoc.setPitch(aLoc.getPitch());

                // 벽을 뚫고 텔레포트 (PLUGIN cause로 이벤트 무시 가능)
                playerB.teleport(targetLoc, PlayerTeleportEvent.TeleportCause.PLUGIN);

                // 낙하 데미지 제거
                playerB.setFallDistance(0);

                // 체력 동기화
                if (playerA.getHealth() != playerB.getHealth()) {
                    playerB.setHealth(Math.min(playerA.getHealth(), playerB.getMaxHealth()));
                }
                // 허기 동기화
                if (playerA.getFoodLevel() != playerB.getFoodLevel()) {
                    playerB.setFoodLevel(playerA.getFoodLevel());
                }
                playerB.setSaturation(playerA.getSaturation());
            }
        };
        gameTask.runTaskTimer(this, 0L, 1L);
    }

    private void stopGame() {
        gameRunning = false;
        gamePaused = false;
        if (gameTask != null) {
            gameTask.cancel();
            gameTask = null;
        }
        if (playerB != null && playerB.isOnline()) {
            playerB.setGravity(true);
            playerB.setAllowFlight(false);
            playerB.setFlying(false);
            playerB.setWalkSpeed(originalWalkSpeed);
            playerB.setFlySpeed(originalFlySpeed);
        }
    }

    // ========== 이벤트 핸들러 ==========

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        if (!gameRunning) return;
        Player quitPlayer = event.getPlayer();
        if (quitPlayer.getName().equals(playerAName) || quitPlayer.getName().equals(playerBName)) {
            gamePaused = true;
            Bukkit.broadcastMessage("§6[UpGame] §e" + quitPlayer.getName() + " 님이 접속을 종료하여 게임이 일시정지되었습니다. 재접속 시 자동으로 재개됩니다.");
            if (quitPlayer.getName().equals(playerBName) && quitPlayer.isOnline()) {
                quitPlayer.setGravity(true);
                quitPlayer.setAllowFlight(false);
                quitPlayer.setFlying(false);
                quitPlayer.setWalkSpeed(originalWalkSpeed);
                quitPlayer.setFlySpeed(originalFlySpeed);
            }
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!gameRunning) return;
        Player joinPlayer = event.getPlayer();
        if (joinPlayer.getName().equals(playerAName) || joinPlayer.getName().equals(playerBName)) {
            refreshPlayers();
            if (playerA != null && playerA.isOnline() && playerB != null && playerB.isOnline()) {
                gamePaused = false;
                playerB.setWalkSpeed(0f);
                playerB.setFlySpeed(0f);
                playerB.setGravity(false);
                playerB.setAllowFlight(true);
                playerB.setFlying(false);
                Bukkit.broadcastMessage("§6[UpGame] §a" + joinPlayer.getName() + " 님이 재접속하여 게임이 재개되었습니다!");
            }
        }
    }

    // A는 블록 부수기 불가
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (!gameRunning || gamePaused) return;
        if (event.getPlayer().equals(playerA)) {
            event.setCancelled(true);
            playerA.sendMessage("§c당신은 블록을 부술 수 없습니다! B만 부술 수 있습니다.");
        }
    }

    // 체력 공유
    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        if (!gameRunning || gamePaused) return;
        if (!(event.getEntity() instanceof Player)) return;

        Player damaged = (Player) event.getEntity();
        double damage = event.getFinalDamage();

        if (damaged.equals(playerA) && playerB != null && playerB.isOnline()) {
            Bukkit.getScheduler().runTask(this, () -> {
                if (playerB != null && playerB.isOnline()) {
                    double newHealth = playerB.getHealth() - damage;
                    playerB.setHealth(Math.max(newHealth, 0));
                }
            });
        } else if (damaged.equals(playerB) && playerA != null && playerA.isOnline()) {
            Bukkit.getScheduler().runTask(this, () -> {
                if (playerA != null && playerA.isOnline()) {
                    double newHealth = playerA.getHealth() - damage;
                    playerA.setHealth(Math.max(newHealth, 0));
                }
            });
        }
    }

    // 허기 공유
    @EventHandler
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (!gameRunning || gamePaused) return;
        if (!(event.getEntity() instanceof Player)) return;

        Player p = (Player) event.getEntity();
        int newLevel = event.getFoodLevel();

        if (p.equals(playerA) && playerB != null && playerB.isOnline()) {
            playerB.setFoodLevel(newLevel);
        } else if (p.equals(playerB) && playerA != null && playerA.isOnline()) {
            playerA.setFoodLevel(newLevel);
        }
    }
}
