package org.minhweebot.commands;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.SlashCommandInteraction;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;

import java.awt.Color;
import java.util.Collections;
import java.util.List;

public class CacheCheckCommand implements ICommand {

    @Override
    public String getName() {
        return "cachecheck";
    }

    @Override
    public String getDescription() {
        return "Checks the bot's internal member cache for this server.";
    }

    @Override
    public List<OptionData> getOptions() {
        // Add a 'user' option so we can check for a specific person.
        return Collections.singletonList(
                new OptionData(OptionType.USER, "user", "The user to check for in the cache.", true)
        );
    }

    // In CacheCheckCommand.java

    @Override
    public void execute(SlashCommandInteraction event) {
        Guild guild = event.getGuild();
        if (guild == null) {
            event.reply("This command must be used in a server.").setEphemeral(true).queue();
            return;
        }

        User userToCheck = event.getOption("user").getAsUser();

        // --- THE CORRECTED CORE LOGIC ---

        // 1. Check for the specific user in the cache.
        Member cachedMember = guild.getMemberById(userToCheck.getIdLong());
        boolean isUserCached = (cachedMember != null);

        // 2. Get the current size of the cache by getting the size of the member list.
        // guild.getMembers() returns a list of all currently cached members.
        int cachedMemberCount = guild.getMembers().size();

        // 3. Get the TRUE member count from the Guild's metadata.
        // This value is provided by Discord and is generally accurate.
        int actualMemberCount = guild.getMemberCount();

        // --- All checks are now synchronous, so we don't need a .queue() callback ---

        EmbedBuilder embed = new EmbedBuilder();
        embed.setColor(isUserCached && (cachedMemberCount > 1) ? Color.GREEN : Color.RED);
        embed.setTitle("🔍 Member Cache Status");
        embed.setDescription("This diagnostic tool shows the state of the bot's in-memory cache for **" + guild.getName() + "**.");

        embed.addField("Is '" + userToCheck.getName() + "' Cached?",
                isUserCached ? "✅ Yes" : "❌ No",
                false);

        embed.addField("Current Cache Size (from getMembers().size())",
                String.format("`%d` members", cachedMemberCount),
                true);

        embed.addField("Actual Server Member Count (from getMemberCount())",
                String.format("`%d` members", actualMemberCount),
                true);

        // Provide a helpful diagnosis
        if (cachedMemberCount <= 1 && actualMemberCount > 1) {
            embed.setFooter("CRITICAL: Cache is empty. This confirms guild chunking is NOT working. The 'Server Members Intent' toggle in the Developer Portal is the most likely cause.");
        } else if (cachedMemberCount < actualMemberCount * 0.9) {
            embed.setFooter("WARNING: Cache is incomplete. Chunking may have failed or is still in progress.");
        } else {
            embed.setFooter("SUCCESS: Cache appears to be fully populated.");
        }

        event.replyEmbeds(embed.build()).setEphemeral(true).queue();
    }
}
