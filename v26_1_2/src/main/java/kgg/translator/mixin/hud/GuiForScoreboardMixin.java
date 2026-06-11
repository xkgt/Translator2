package kgg.translator.mixin.hud;

import kgg.translator.handler.TranslateHelper;
import kgg.translator.handler.TooltipHandler;
import kgg.translator.option.Options;
import kgg.translator.translator.Source;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonColors;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Mixin(Gui.class)
public abstract class GuiForScoreboardMixin {
    @Shadow public abstract Font getFont();

    @Shadow @Final private static String SPACER;

    @Shadow @Final private Minecraft minecraft;

    @Shadow @Final private static Comparator<PlayerScoreEntry> SCORE_DISPLAY_ORDER;

    /**
     * @author KGG_Xing_Kong
     * @reason 翻译计分板
     * AI重写的
     */
    @Overwrite
    private void displayScoreboardSidebar(GuiGraphics context, Objective objective) {
        Scoreboard scoreboard = objective.getScoreboard();
        NumberFormat numberFormat = objective.getNumberFormatOr(StyledFormat.RED);


        // Stream operations to create an array of SidebarEntry instances.
        List<TooltipHandler.SidebarEntry> sidebarEntries = scoreboard.getScoreboardEntries(objective).stream()
                .filter(score -> !score.hidden())
                .sorted(SCORE_DISPLAY_ORDER)
                .limit(15L)
                .map(scoreboardEntry -> {
                    PlayerTeam team = scoreboard.getScoreHolderTeam(scoreboardEntry.owner());
                    MutableComponent text = scoreboardEntry.name();
                    MutableComponent text2 = PlayerTeam.decorateName(team, text);
                    MutableComponent text3 = scoreboardEntry.formatted(numberFormat);

                    // 翻译
                    if (Options.autoScoreboard.getValue()) {
                        text2 = (MutableComponent) TranslateHelper.translateNoWait(text2, Source.SCOREBOARD);
                    }
//                    text3 = (MutableText) ScreenOptions.getTranslateText(text3);

                    int scoreWidth = this.getFont().getWidth(text3);
                    return new TooltipHandler.SidebarEntry(text2, text3, scoreWidth);
                })
                .toList();

        MutableComponent text = objective.getDisplayName();

        // 翻译
        if (Options.autoScoreboard.getValue()) {
            text = TranslateHelper.translateNoWait(text, Source.SCOREBOARD);
        }

        int textWidth = this.getFont().getWidth(text);
        int joinerWidth = this.getFont().getWidth(SPACER);

        // Determine the maximum width required for rendering.
        int maxWidth = this.getFont().getWidth(text);
        for (TooltipHandler.SidebarEntry sidebarEntry : sidebarEntries) {
            maxWidth = Math.max(maxWidth, this.getFont().getWidth(sidebarEntry.name()) + (sidebarEntry.scoreWidth() > 0 ? joinerWidth + sidebarEntry.scoreWidth() : 0));
        }

        // Rendering logic
        MutableComponent finalText = text;
        int finalMaxWidth = maxWidth;
        context.draw(vertexConsumerProvider ->{
            int entryCount = sidebarEntries.size();
            Objects.requireNonNull(getFont());
            int totalHeight = entryCount * this.getFont().fontHeight;
            int startY = context.getScaledWindowHeight() / 2 + totalHeight / 3;
            int paddingX = 3;
            int xStart = context.getScaledWindowWidth() - finalMaxWidth - paddingX;
            int xEnd = context.getScaledWindowWidth() - paddingX + 2;
            int bgColorLight = this.minecraft.options.getTextBackgroundColor(0.3f);
            int bgColorDark = this.minecraft.options.getTextBackgroundColor(0.4f);
            int topOffset = startY - entryCount * this.getFont().fontHeight;
            Objects.requireNonNull(getFont());
            context.fill(xStart - 2, topOffset - this.getFont().fontHeight - 1, xEnd, topOffset - 1, bgColorDark);
            context.fill(xStart - 2, topOffset - 1, xEnd, startY, bgColorLight);
            context.drawText(this.getFont(), finalText, xStart + finalMaxWidth / 2 - textWidth / 2, topOffset - this.getFont().fontHeight, CommonColors.WHITE, false);

            for (int i = 0; i < entryCount; ++i) {
                TooltipHandler.SidebarEntry sidebarEntry = sidebarEntries.get(i);
                int yPosition = startY - (entryCount - i) * this.getFont().fontHeight;
                context.drawText(this.getFont(), sidebarEntry.name(), xStart, yPosition, CommonColors.WHITE, false);
                context.drawText(this.getFont(), sidebarEntry.score(), xEnd - sidebarEntry.scoreWidth(), yPosition, CommonColors.WHITE, false);
            }
        });
    }
}
