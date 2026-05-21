package de.chatgpt.ranks;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RankPlugin extends JavaPlugin implements Listener {
    private final Map<UUID, Rank> rankMap = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadRanksFromConfig();
        Bukkit.getPluginManager().registerEvents(this, this);
        if (getCommand("setrank") != null) {
            getCommand("setrank").setExecutor(this);
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            applyRankDisplay(player);
        }
    }

    @Override
    public void onDisable() {
        saveRanksToConfig();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        rankMap.putIfAbsent(player.getUniqueId(), Rank.PLAYER);
        Bukkit.getScheduler().runTask(this, () -> {
            for (Player online : Bukkit.getOnlinePlayers()) {
                applyRankDisplay(online);
            }
        });
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        Rank rank = getRank(player);
        String format = rank.getDisplay() + " §8| §f" + player.getName() + "§7: §r" + event.getMessage();
        event.setFormat(format.replace("%", "%%"));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("setrank")) {
            return false;
        }

        if (args.length != 2) {
            sender.sendMessage("§cVerwendung: /setrank <spieler> <Owner|ADMIN|VIP|Elite|Pro|Player>");
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        Rank newRank = Rank.fromInput(args[1]);

        if (newRank == null) {
            sender.sendMessage("§cUngültiger Rang. Erlaubt: Owner, ADMIN, VIP, Elite, Pro, Player");
            return true;
        }

        rankMap.put(target.getUniqueId(), newRank);
        saveRanksToConfig();

        Player onlineTarget = target.getPlayer();
        if (onlineTarget != null) {
            applyRankDisplay(onlineTarget);
            for (Player online : Bukkit.getOnlinePlayers()) {
                applyRankDisplay(online);
            }
        }

        sender.sendMessage("§aRang von §e" + target.getName() + " §aauf " + newRank.getDisplay() + " §agesetzt.");
        return true;
    }

    private Rank getRank(Player player) {
        return rankMap.getOrDefault(player.getUniqueId(), Rank.PLAYER);
    }

    private void applyRankDisplay(Player player) {
        Rank rank = getRank(player);

        player.setPlayerListName(rank.getDisplay() + " §7" + player.getName());

        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        Team team = board.getTeam(teamName(rank));
        if (team == null) {
            team = board.registerNewTeam(teamName(rank));
            team.setPrefix(rank.getDisplay() + " §7");
            team.setColor(ChatColor.GRAY);
        }

        for (Team existing : board.getTeams()) {
            existing.removeEntry(player.getName());
        }

        team.addEntry(player.getName());
    }

    private String teamName(Rank rank) {
        return String.format("%02d_%s", rank.getWeight(), rank.name().toLowerCase());
    }

    private void loadRanksFromConfig() {
        if (!getConfig().isConfigurationSection("ranks")) {
            return;
        }

        getConfig().getConfigurationSection("ranks").getKeys(false).stream()
                .sorted(Comparator.naturalOrder())
                .forEach(uuid -> {
                    try {
                        Rank rank = Rank.fromInput(getConfig().getString("ranks." + uuid, "PLAYER"));
                        if (rank != null) {
                            rankMap.put(UUID.fromString(uuid), rank);
                        }
                    } catch (IllegalArgumentException ignored) {
                        getLogger().warning("Ungültige UUID in config übersprungen: " + uuid);
                    }
                });
    }

    private void saveRanksToConfig() {
        getConfig().set("ranks", null);
        for (Map.Entry<UUID, Rank> entry : rankMap.entrySet()) {
            getConfig().set("ranks." + entry.getKey(), entry.getValue().name());
        }
        saveConfig();
    }
}
