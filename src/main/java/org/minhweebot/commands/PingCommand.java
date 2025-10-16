package org.minhweebot.commands;

import net.dv8tion.jda.api.interactions.commands.SlashCommandInteraction;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;

import java.util.Collections;
import java.util.List;

public class PingCommand implements ICommand{

    @Override
    public String getName() {
        return "ping";
    }

    @Override
    public String getDescription() {
        return "Calculates the latency of the bot.";
    }

    @Override
    public List<OptionData> getOptions() {
        return Collections.emptyList();
    }

    @Override
    public void execute(SlashCommandInteraction event) {
        long time = System.currentTimeMillis();
        event.reply("Pong!").setEphemeral(true)
                .flatMap(v ->
                        event.getHook().editOriginalFormat("Pong: %dms", System.currentTimeMillis() - time)
                ).queue();
    }
}
