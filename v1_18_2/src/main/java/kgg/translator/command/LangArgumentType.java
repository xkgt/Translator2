package kgg.translator.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import kgg.translator.parser.LanguageParser;
import net.fabricmc.fabric.api.client.command.v1.FabricClientCommandSource;
import net.minecraft.command.CommandSource;
import net.minecraft.text.TranslatableText;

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
            String translation = new TranslatableText("language." + language).getString();
            if (translation.equals(argument)) {
                return language;
            }
        }
        return argument;
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        if (context.getSource() instanceof CommandSource) {
            Set<String> support = LanguageParser.getSupportLanguages();
            return CommandSource.suggestMatching(support.stream().map(c -> '"' + new TranslatableText("language."+c).getString() + '"').toList(), builder);
        }
        return Suggestions.empty();
    }

}
