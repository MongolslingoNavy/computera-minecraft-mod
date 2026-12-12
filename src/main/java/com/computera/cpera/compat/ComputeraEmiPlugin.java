package com.computera.cpera.compat;

import com.computera.cpera.Computera;
import com.computera.cpera.compat.ComputeraInfoCatalog.InfoEntry;
import com.computera.cpera.compat.ComputeraInfoCatalog.PunchRecipe;
import com.computera.cpera.registry.ModItems;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Optional EMI plugin exposing Computera hardware info pages and the Card Punch recipe category.
 * Loaded exclusively by EMI when EMI is installed.
 */
@EmiEntrypoint
public final class ComputeraEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {
        EmiRecipeCategory cardPunchCategory = new EmiRecipeCategory(
                Identifier.fromNamespaceAndPath(Computera.MODID, "card_punch"),
                EmiStack.of(ModItems.PUNCH_MACHINE.get())
        );
        registry.addCategory(cardPunchCategory);
        registry.addWorkstation(cardPunchCategory, EmiStack.of(ModItems.PUNCH_MACHINE.get()));
        for (PunchRecipe recipe : ComputeraInfoCatalog.punchRecipes()) {
            registry.addRecipe(new CardPunchEmiRecipe(cardPunchCategory, recipe));
        }

        for (InfoEntry entry : ComputeraInfoCatalog.infoEntries()) {
            List<EmiStack> stacks = entry.stacks().stream().map(EmiStack::of).toList();
            registry.addRecipe(new EmiInfoRecipe(
                    List.copyOf(stacks),
                    List.of(Component.translatable(entry.translationKey())),
                    Identifier.fromNamespaceAndPath(Computera.MODID, "/info/" + entry.id())
            ));
        }
    }

    private static final class CardPunchEmiRecipe extends BasicEmiRecipe {
        private static final EmiTexture BACKGROUND = new EmiTexture(
                Identifier.fromNamespaceAndPath(Computera.MODID, "textures/gui/card_punch.png"),
                0, 0, 160, 56, 160, 56, 160, 56);
        private static final EmiTexture PROGRESS = new EmiTexture(
                Identifier.fromNamespaceAndPath(Computera.MODID, "textures/gui/card_punch_progress.png"),
                0, 0, 28, 12, 28, 12, 28, 12);
        private final String noteKey;

        CardPunchEmiRecipe(EmiRecipeCategory category, PunchRecipe recipe) {
            super(
                    category,
                    Identifier.fromNamespaceAndPath(Computera.MODID, "/card_punch/" + recipe.id()),
                    160,
                    56
            );
            this.inputs.add(EmiStack.of(recipe.input()));
            this.outputs.add(EmiStack.of(recipe.output()));
            this.noteKey = recipe.noteKey();
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            widgets.addTexture(BACKGROUND, 0, 0);
            widgets.addAnimatedTexture(PROGRESS, 64, 10, 3000, true, false, false);
            widgets.addSlot(inputs.get(0), 28, 8);
            widgets.addSlot(outputs.get(0), 114, 8).recipeContext(this);
            var font = Minecraft.getInstance().font;
            int y = 31;
            for (var line : font.split(Component.translatable(noteKey), 144)) {
                widgets.addText(line, (160 - font.width(line)) / 2, y, 0xFF202D3E, false);
                y += 10;
            }
        }
    }
}
