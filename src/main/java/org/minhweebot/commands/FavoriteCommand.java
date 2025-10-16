package org.minhweebot.commands;

import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.SlashCommandInteraction;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.minhweebot.Main;
import org.minhweebot.Model.UserDetail;

import java.awt.*;
import java.util.Collections;
import java.util.List;

public class FavoriteCommand implements ICommand{

    @Override
    public String getName() {
        return "favorite";
    }

    @Override
    public String getDescription() {
        return "Đánh dấu yêu thích ai đó để nhận thông báo";
    }

    @Override
    public List<OptionData> getOptions() {
        return Collections.singletonList(
                new OptionData(OptionType.STRING, "name", "Tên người dùng muốn yêu thích.", true)
                        .setAutoComplete(true)
        );
    }

    @Override
    public void execute(SlashCommandInteraction event) {
        Guild guild = event.getGuild();
        if (guild == null) {
            event.reply("This command can only be used in a server.").setEphemeral(true).queue();
            return;
        }
        OptionMapping memberOption = event.getOption("name");
        if (memberOption == null) {
            event.reply("Error: You must select a member.").setEphemeral(true).queue();
            return;
        }
        String memberId = memberOption.getAsString();
        long userId = event.getUser().getIdLong();
        if(userId!=Long.parseLong(memberId))
        {
            Main.getDataManager().addFavorite(userId, Long.parseLong(memberId));
            Main.getDataManager().saveData();
            guild.retrieveMemberById(memberId).queue(selectedMember -> {
                String effectiveName = selectedMember.getEffectiveName();
                EmbedBuilder embed = new EmbedBuilder();
                embed.setColor(Color.GREEN);
                embed.setTitle("Lưu thành công thành viên yêu thích!");
                embed.setDescription("Bạn đã chọn **" + effectiveName + "** là thành viên yêu thích.");
                embed.setThumbnail(selectedMember.getEffectiveAvatarUrl());

                event.replyEmbeds(embed.build()).setEphemeral(true).queue();

            }, failure -> {
                event.reply("Error: Could not find a member with that ID. They may have left the server.")
                        .setEphemeral(true).queue();
            });
        }
        else {
            event.reply("Error: Bạn không thể tự yêu thích bản thân </3").setEphemeral(true).queue();
        }
    }
}
