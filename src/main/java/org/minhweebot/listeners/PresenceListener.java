package org.minhweebot.listeners;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import lombok.extern.log4j.Log4j2;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.OnlineStatus;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.GenericEvent;
import net.dv8tion.jda.api.events.user.UserActivityStartEvent;
import net.dv8tion.jda.api.events.user.update.UserUpdateOnlineStatusEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.minhweebot.Main;

import java.awt.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.entities.RichPresence;
@Log4j2
public class PresenceListener extends ListenerAdapter {
    private final Cache<String, Boolean> recentlyProcessed = CacheBuilder.newBuilder()
            .expireAfterWrite(10, TimeUnit.SECONDS)
            .build();

    private final Cache<String, Boolean> recentlyProcessedActions = CacheBuilder.newBuilder()
            .expireAfterWrite(10, TimeUnit.SECONDS) // An action can't be re-processed for 15s
            .build();

    @Override
    public void onUserUpdateOnlineStatus(@NotNull UserUpdateOnlineStatusEvent event) {
        Member member = event.getMember();
        if (member == null || member.getUser().isBot()) {
            return; // Ignore bots
        }
        OnlineStatus oldStatus = event.getOldOnlineStatus();
        OnlineStatus newStatus = event.getNewOnlineStatus();

        // We only care about the user coming online from being offline.
        if (oldStatus == OnlineStatus.OFFLINE && newStatus != OnlineStatus.OFFLINE) {
            Guild guild = event.getGuild();
            String eventKey = "online:" + member.getId();
            if (recentlyProcessed.getIfPresent(eventKey) != null) {
                log.trace("Ignoring duplicate ONLINE event for {} from server '{}'", member.getEffectiveName(), event.getGuild().getName());
                return; // Already processed, stop here.
            }
            recentlyProcessed.put(eventKey, true);
            log.info(">>>> {} just came ONLINE! (First detected in server '{}')", member.getEffectiveName(), event.getGuild().getName());
            List<Long> memberToDm = Main.getDataManager().findUserIdsByFavorite(event.getUser().getIdLong());
            log.info(memberToDm);
            EmbedBuilder embed = new EmbedBuilder();
            embed.setColor(Color.GREEN);
            embed.setTitle(member.getUser().getName() + " đã online");
            long currentTimeEpoch = Instant.now().getEpochSecond();
            String longFormat = "<t:" + currentTimeEpoch + ":F>";
            embed.setDescription(longFormat);
            embed.setThumbnail(member.getEffectiveAvatarUrl());
            for(Long id : memberToDm)
            {
                guild.retrieveMemberById(id).queue(member1 -> {
                    member1.getUser().openPrivateChannel()
                            .flatMap(channel -> channel.sendMessageEmbeds(embed.build()))
                            .queue();
                }, failure -> {
                    log.error("Can't find member");
                });

            }
        }
    }

    @Override
    public void onUserActivityStart(@NotNull UserActivityStartEvent event) {
        log.info(event);
        Member member = event.getMember();
        Activity newActivity = event.getNewActivity();

        // Always ignore bots
        if (member == null || member.getUser().isBot()) {
            return;
        }

        if(newActivity.getType() != Activity.ActivityType.CUSTOM_STATUS && newActivity.getType() != Activity.ActivityType.WATCHING)
        {
            String eventKey = "game:" + member.getId() + ":" + newActivity.getName();

            // Check if we've already processed this exact event recently.
            if (recentlyProcessedActions.getIfPresent(eventKey) != null) {
                log.trace("Ignoring duplicate GAME_START event for {} from server '{}'",
                        member.getEffectiveName(), event.getGuild().getName());
                return; // Already processed, so we stop.
            }

            // This is a new event. Mark it as processed to block duplicates.
            recentlyProcessedActions.put(eventKey, true);


            // --- YOUR CUSTOM ACTION GOES HERE ---
            log.info(">>>> {} just started playing '{}'! (Detected in server '{}')",
                    member.getEffectiveName(),
                    newActivity.getName(),
                    event.getGuild().getName()
            );
            Guild guild = event.getGuild();
            List<Long> memberToDm = Main.getDataManager().findUserIdsByFavorite(event.getUser().getIdLong());
            log.info(memberToDm);
            EmbedBuilder embed = new EmbedBuilder();
            embed.setColor(Color.GREEN);
            String activityType = "";
            String activityDetails = "";

            if(newActivity.getType() == Activity.ActivityType.LISTENING)
            {
                activityType = " đang nghe";
                // Check if the activity is a Rich Presence activity (like Spotify)
                if (newActivity.isRich() && newActivity.asRichPresence() != null) {
                    RichPresence richPresence = newActivity.asRichPresence();
                    // For Spotify, getDetails() is the song name and getState() is the artist(s)
                    if (richPresence.getDetails() != null && richPresence.getState() != null) {
                        activityDetails = richPresence.getDetails() + " bởi " + richPresence.getState() + " trên " + newActivity.getName();
                    } else {
                        activityDetails = newActivity.getName();
                    }
                } else {
                    activityDetails = newActivity.getName();
                }
            }
            else if(newActivity.getType() == Activity.ActivityType.STREAMING)
            {
                activityType = " đang stream";
                activityDetails = newActivity.getName();
            }
            else
            {
                activityType = " đang chơi";
                activityDetails = newActivity.getName();
            }
            embed.setTitle(member.getUser().getName() + activityType);
            embed.setDescription(activityDetails);
            embed.setThumbnail(member.getEffectiveAvatarUrl());
            for(Long id : memberToDm)
            {
                guild.retrieveMemberById(id).queue(member1 -> {
                    member1.getUser().openPrivateChannel()
                            .flatMap(channel -> channel.sendMessageEmbeds(embed.build()))
                            .queue();
                }, failure -> {
                    log.error("Can't find member");
                });

            }
        }
    }

}
