package org.minhweebot;

import com.google.gson.Gson;
import io.javalin.Javalin;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import net.dv8tion.jda.api.OnlineStatus;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.sharding.DefaultShardManagerBuilder;
import net.dv8tion.jda.api.sharding.ShardManager;
import net.dv8tion.jda.api.utils.ChunkingFilter;
import net.dv8tion.jda.api.utils.MemberCachePolicy;
import net.dv8tion.jda.api.utils.cache.CacheFlag;
import org.minhweebot.Model.Config;
import org.minhweebot.commands.CommandManager;
import org.minhweebot.listeners.PresenceListener;
import org.minhweebot.util.DataManager;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.*;
import java.io.Reader;

@Log4j2
public class Main {

    private final ShardManager shardManager;
    private static DataManager dataManager;
    private static Config config;

    public Main() throws Exception {
        dataManager = new DataManager();
        loadConfig();

        String token = config.getToken();
        if (token == null || token.isEmpty()) {
            log.error("Bot token is missing from config.json! The bot cannot start.");
            throw new IllegalStateException("Bot token is missing from config.json!");
        }

        DefaultShardManagerBuilder builder = DefaultShardManagerBuilder.createDefault(token);
        builder.setStatus(OnlineStatus.ONLINE);

        builder.enableIntents(GatewayIntent.GUILD_MESSAGES, GatewayIntent.MESSAGE_CONTENT, GatewayIntent.GUILD_MEMBERS, GatewayIntent.GUILD_PRESENCES);
        builder.setMemberCachePolicy(MemberCachePolicy.ALL);
        builder.setChunkingFilter(ChunkingFilter.ALL);
        builder.enableCache(CacheFlag.ACTIVITY);
        builder.addEventListeners(new CommandManager(), new PresenceListener());
        this.shardManager = builder.build();
    }

    public static Config getConfig() {
        return config;
    }

    public static DataManager getDataManager() {
        return dataManager;
    }

    public static void main(String[] args) {
        try {
            new Main();
            Javalin webServer = Javalin.create().start(8080);

            // Tell the server what to do when someone visits the main page ("/")
            webServer.get("/", ctx -> {
                // It will simply reply with a confirmation message.
                // This is what UptimeRobot will see.
                ctx.result("MinhWeebot is alive and running!");
            });

            log.info("Keep-alive web server started successfully on port 8080.");
        } catch (Exception e) {
            log.error("An exception occurred while starting the bot:", e);
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutdown hook initiated. Saving data...");
            if (dataManager != null) {
                dataManager.saveData();
            }
        }));
    }

    private void loadConfig() throws Exception {
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream("config.json")) {
            if (inputStream == null) {
                throw new Exception("Cannot find config.json in resources folder");
            }
            Reader reader = new InputStreamReader(inputStream);
            config = new Gson().fromJson(reader, Config.class);
            log.info("Configuration loaded successfully!");
        }
    }
}