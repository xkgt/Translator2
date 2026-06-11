package kgg.translator.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import kgg.translator.parser.LanguageParser;
import kgg.translator.TranslatorManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class LangArgumentType implements ArgumentType<String> {
    public static LangArgumentType lang() {
        return new LangArgumentType();
    }

    @Override
    public String parse(StringReader reader) throws CommandSyntaxException {
        return reader.readQuotedString();
    }

    public static String getLanguage(CommandContext<FabricClientCommandSource> context, String name) {
        String argument = context.getArgument(name, String.class);
        for (String language : LanguageParser.getSupportLanguages()) {
            String translation = Component.translatable("language." + language).getString();
            if (translation.equals(argument)) {
                return language;
            }
        }
        return argument;
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        if (context.getSource() instanceof CommandSource) {
            return CommandSource.suggestMatching(LanguageParser.getSupportLanguages(), builder);
//            Set<String> support = LanguageParser.getTranslatorSupport(TranslatorManager.getCurrent().getLanguageType());
//            return CommandSource.suggestMatching(support.stream().map(c -> '"' + Text.translatable("language."+c).getString() + '"').toList(), builder);
        }
        return Suggestions.empty();
    }

}
