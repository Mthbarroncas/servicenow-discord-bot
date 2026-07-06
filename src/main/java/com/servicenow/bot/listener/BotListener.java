package com.servicenow.bot.listener;

import com.servicenow.bot.service.AiService;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.EnumSet;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

@Component
public class BotListener extends ListenerAdapter {

    private static final String STUDY_GROUPS_CATEGORY = "GRUPOS DE ESTUDO";
    private static final String GROUP_COMMAND = "grupo";
    private static final String SEARCH_COMMAND = "pesquisar";
    private static final String PUBLIC_TYPE = "publico";
    private static final String PRIVATE_TYPE = "privado";

    private final AiService aiService;

    public BotListener(AiService aiService) {
        this.aiService = aiService;
    }

    @Override
    public void onReady(ReadyEvent event) {
        event.getJDA().getGuilds().forEach(servidor -> {
            ensureStudyGroupsCategory(servidor);
            registerGuildCommands(servidor);
        });
    }

    private void ensureStudyGroupsCategory(Guild servidor) {
        boolean categoryExists = servidor.getCategoriesByName(STUDY_GROUPS_CATEGORY, true)
                .stream()
                .findFirst()
                .isPresent();

        if (!categoryExists) {
            servidor.createCategory(STUDY_GROUPS_CATEGORY).queue();
        }
    }

    private void registerGuildCommands(Guild servidor) {
        OptionData temaOption = new OptionData(OptionType.STRING, "tema", "O tema do grupo", true);
        OptionData tipoOption = new OptionData(OptionType.STRING, "tipo", "Visibilidade da sala", true)
                .addChoice("Publico", PUBLIC_TYPE)
                .addChoice("Privado", PRIVATE_TYPE);
        OptionData perguntaOption = new OptionData(OptionType.STRING, "pergunta", "A sua duvida sobre ServiceNow", true);

        servidor.updateCommands()
                .addCommands(
                        Commands.slash(GROUP_COMMAND, "Cria um grupo de estudo")
                                .addOptions(temaOption, tipoOption),
                        Commands.slash(SEARCH_COMMAND, "Pesquisa informacoes sobre ServiceNow")
                                .addOptions(perguntaOption)
                )
                .queue();
    }

    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        if (SEARCH_COMMAND.equals(event.getName())) {
            handleSearchCommand(event);
            return;
        }

        if (GROUP_COMMAND.equals(event.getName())) {
            handleGroupCommand(event);
        }
    }

    private void handleSearchCommand(SlashCommandInteractionEvent event) {
        event.deferReply().queue();

        OptionMapping perguntaOption = event.getOption("pergunta");
        if (perguntaOption == null) {
            event.getHook().sendMessage("Informe uma pergunta sobre ServiceNow.").queue();
            return;
        }

        CompletableFuture
                .supplyAsync(() -> aiService.responderPergunta(perguntaOption.getAsString()))
                .thenAccept(respostaDaIa -> event.getHook().sendMessage(respostaDaIa).queue())
                .exceptionally(exception -> {
                    event.getHook()
                            .sendMessage("Nao foi possivel consultar a IA no momento. Tente novamente em alguns instantes.")
                            .queue();
                    return null;
                });
    }

    private void handleGroupCommand(SlashCommandInteractionEvent event) {
        event.deferReply().queue();

        Guild servidor = event.getGuild();
        Member membro = event.getMember();
        OptionMapping temaOption = event.getOption("tema");
        OptionMapping tipoOption = event.getOption("tipo");

        if (servidor == null || membro == null || temaOption == null || tipoOption == null) {
            event.getHook().sendMessage("Nao foi possivel criar o grupo neste contexto.").queue();
            return;
        }

        String tema = temaOption.getAsString();
        String tipo = tipoOption.getAsString();
        String nomeCanal = formatChannelName(tema);

        Category categoria = servidor.getCategoriesByName(STUDY_GROUPS_CATEGORY, true)
                .stream()
                .findFirst()
                .orElse(null);

        if (categoria == null) {
            event.getHook().sendMessage("Categoria \"GRUPOS DE ESTUDO\" nao encontrada.").queue();
            return;
        }

        var textChannelAction = servidor.createTextChannel(nomeCanal, categoria);
        var voiceChannelAction = servidor.createVoiceChannel(nomeCanal, categoria);

        if (PRIVATE_TYPE.equals(tipo)) {
            Member bot = servidor.getSelfMember();

            textChannelAction
                    .addPermissionOverride(servidor.getPublicRole(), null, EnumSet.of(Permission.VIEW_CHANNEL))
                    .addPermissionOverride(membro, EnumSet.of(Permission.VIEW_CHANNEL, Permission.MESSAGE_SEND), null)
                    .addPermissionOverride(bot, EnumSet.of(Permission.VIEW_CHANNEL, Permission.MESSAGE_SEND), null);

            voiceChannelAction
                    .addPermissionOverride(servidor.getPublicRole(), null, EnumSet.of(Permission.VIEW_CHANNEL))
                    .addPermissionOverride(membro, EnumSet.of(Permission.VIEW_CHANNEL, Permission.VOICE_CONNECT), null)
                    .addPermissionOverride(bot, EnumSet.of(Permission.VIEW_CHANNEL, Permission.VOICE_CONNECT), null);
        }

        textChannelAction.queue(textChannel -> voiceChannelAction.queue(voiceChannel ->
                event.getHook()
                        .sendMessage(String.format(
                                "Sala de estudo criada: %s | Visibilidade: %s",
                                textChannel.getAsMention(),
                                formatVisibility(tipo)))
                        .queue()));
    }

    private String formatChannelName(String tema) {
        String normalized = Normalizer.normalize(tema, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");

        if (normalized.isBlank()) {
            return "grupo-de-estudo";
        }

        return normalized;
    }

    private String formatVisibility(String tipo) {
        if (PRIVATE_TYPE.equals(tipo)) {
            return "Privada";
        }

        return "Publica";
    }
}
