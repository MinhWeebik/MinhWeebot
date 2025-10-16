package org.minhweebot.commands;

import lombok.extern.log4j.Log4j2;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.command.CommandAutoCompleteInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.requests.restaction.CommandListUpdateAction;
import org.jetbrains.annotations.NotNull;
import org.minhweebot.Main;
import org.minhweebot.Model.UserDetail;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Log4j2
public class CommandManager extends ListenerAdapter
{
    private final Map<String, ICommand> commands = new ConcurrentHashMap<>();

    // Example autocomplete choices
//    private final String[] games = new String[]{"The Witcher 3", "Red Dead Redemption 2", "Minecraft", "Elden Ring"};

    public CommandManager() {
//        addCommand(new PingCommand());
//        addCommand(new GameCommand());
        addCommand(new FavoriteCommand());
        addCommand(new RemoveFavoriteCommand());
        addCommand(new ListFavoriteCommand());
    }

    private void addCommand(ICommand command) {
        commands.put(command.getName(), command);
    }

    @Override
    public void onReady(@NotNull ReadyEvent event) {
        String testGuildId = Main.getConfig().getTestGuideId();

        CommandListUpdateAction commandUpdater;
        if (testGuildId != null && !testGuildId.isEmpty()) {
            // Development Mode: Use the test guild
            Guild testGuild = event.getJDA().getGuildById(testGuildId);
            if (testGuild == null) {
                log.error("Test guild with ID '{}' not found!", testGuildId);
                return;
            }
            log.info("Registering commands to test guild: {}", testGuild.getName());
            commandUpdater = testGuild.updateCommands();
        } else {
            // Production Mode: Use global commands
            log.info("Registering commands globally.");
            commandUpdater = event.getJDA().updateCommands();
        }

        // Add all current commands from our code to the updater
        for (ICommand command : commands.values()) {
            // Create the slash command data object from your ICommand interface
            SlashCommandData commandData = Commands.slash(command.getName(), command.getDescription())
                    .addOptions(command.getOptions());

            // --- THIS IS THE ADDITION ---
            // Set the command to be guild-only.
            // This will disable it in DMs for the user.
            commandData.setGuildOnly(true);

            // Now, add the fully configured command data to the updater
            commandUpdater.addCommands(commandData);
        }
        commandUpdater.queue(
                registeredCommands -> log.info("Successfully registered {} commands.", registeredCommands.size()),
                error -> log.error("Failed to register commands!", error)
        );
    }

    @Override
    public void onSlashCommandInteraction(@NotNull SlashCommandInteractionEvent event) {
        ICommand command = commands.get(event.getName());
        if (command != null) {
            command.execute(event);
        } else {
            event.reply("Error: Command not found.").setEphemeral(true).queue();
        }
    }

    @Override
    public void onCommandAutoCompleteInteraction(@NotNull CommandAutoCompleteInteractionEvent event) {
        if (event.getName().equals("favorite") && event.getFocusedOption().getName().equals("name")) {
            String userInput = event.getFocusedOption().getValue();
            Guild guild = event.getGuild();
            Set<Long> ignoreIds = new HashSet<>();
            ignoreIds.add(event.getUser().getIdLong());
            UserDetail userDetail = Main.getDataManager().getUserProfile(event.getUser().getIdLong());
            ignoreIds.addAll(userDetail.getFavorites());
            if (guild == null) return;
            guild.findMembers(member ->
                    !member.getUser().isBot() && !ignoreIds.contains(member.getIdLong()) &&
                            (member.getEffectiveName() + " - " + member.getUser().getName()).toLowerCase().startsWith(userInput.toLowerCase())
            ).onSuccess(foundMembers -> {
                List<Command.Choice> options = foundMembers.stream()
                        .limit(25)
                        .map(member -> new Command.Choice(
                                member.getEffectiveName() + " - " + member.getUser().getName(),
                                member.getId()))
                        .collect(Collectors.toList());

                event.replyChoices(options).queue();

            }).onError(error -> {
                log.error("Failed to find members for autocomplete", error);
            });
        }
        else if (event.getName().equals("remove_favorite") && event.getFocusedOption().getName().equals("name")) {
            String userInput = event.getFocusedOption().getValue();
            Guild guild = event.getGuild();
            Set<Long> searchIds = new HashSet<>();
            UserDetail userDetail = Main.getDataManager().getUserProfile(event.getUser().getIdLong());
            searchIds.addAll(userDetail.getFavorites());
            if (guild == null) return;
            guild.findMembers(member ->
                    searchIds.contains(member.getIdLong()) &&
                            (member.getEffectiveName() + " - " + member.getUser().getName()).toLowerCase().startsWith(userInput.toLowerCase())
            ).onSuccess(foundMembers -> {
                List<Command.Choice> options = foundMembers.stream()
                        .limit(25)
                        .map(member -> new Command.Choice(
                                member.getEffectiveName() + " - " + member.getUser().getName(),
                                member.getId()))
                        .collect(Collectors.toList());

                event.replyChoices(options).queue();

            }).onError(error -> {
                log.error("Failed to find members for autocomplete", error);
            });
        }
    }
}
