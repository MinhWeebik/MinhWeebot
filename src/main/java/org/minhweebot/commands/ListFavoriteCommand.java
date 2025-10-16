package org.minhweebot.commands;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.commands.SlashCommandInteraction;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.minhweebot.Main;
import org.minhweebot.Model.UserDetail;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class ListFavoriteCommand implements ICommand{
    @Override
    public String getName() {
        return "list_favorite";
    }

    @Override
    public String getDescription() {
        return "Danh sách yêu thích.";
    }

    @Override
    public List<OptionData> getOptions() {
        return new ArrayList<>();
    }

    @Override
    public void execute(SlashCommandInteraction event) {
        User commandUser = event.getUser();
        long userId =  commandUser.getIdLong();
        UserDetail userDetail = Main.getDataManager().getUserProfile(userId);
        Guild guild = event.getGuild();
        EmbedBuilder embed = new EmbedBuilder();
        embed.setColor(Color.PINK);
        embed.setTitle("⭐ Các thành viên yêu thích");
        embed.setAuthor(commandUser.getName(), null, commandUser.getEffectiveAvatarUrl());
        StringBuilder description = new StringBuilder();
        for(Long id : userDetail.getFavorites()){
            guild.retrieveMemberById(id).queue(member -> {
                String line = String.format("🔹 %s (`%s`)\n",
                        member.getAsMention(),
                        member.getUser().getName()
                );

                description.append(line);
            }, failure -> {
                // --- FAILURE CALLBACK ---
                // This code runs if a member with that ID does not exist in the server.
                event.reply("A member with the ID `" + id + "` could not be found in this server.")
                        .setEphemeral(true).queue();
            });
            if (description.length() > 4096) {
                description.append("\n...and more!");
                break;
            }
        }
        embed.setDescription(description.toString());
        embed.setFooter("Tổng: " + userDetail.getFavorites().size());

        event.replyEmbeds(embed.build()).setEphemeral(true).queue();
    }
}
