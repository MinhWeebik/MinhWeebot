package org.minhweebot.commands;

import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.SlashCommandInteraction;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;

import java.util.Collections;
import java.util.List;

public class GameCommand implements ICommand{
    @Override
    public String getName() {
        return "game";
    }

    @Override
    public String getDescription() {
        return "Find information about a video game.";
    }

    @Override
    public List<OptionData> getOptions() {
        return Collections.singletonList(
                new OptionData(OptionType.STRING, "name", "The name of the game to look up.", true)
                        .setAutoComplete(true)
        );
    }

    @Override
    public void execute(SlashCommandInteraction event) {
        String selectedGame = event.getOption("name").getAsString();
        event.reply("You selected the game: **" + selectedGame + "**").queue();
    }
}
