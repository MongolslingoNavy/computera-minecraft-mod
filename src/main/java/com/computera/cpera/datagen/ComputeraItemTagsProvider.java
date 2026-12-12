package com.computera.cpera.datagen;

import com.computera.cpera.Computera;
import com.computera.cpera.registry.ModItems;
import com.computera.cpera.registry.ModTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.TagEntry;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ItemTagsProvider;

import java.util.concurrent.CompletableFuture;

public final class ComputeraItemTagsProvider extends ItemTagsProvider {

    public ComputeraItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider, Computera.MODID);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Only the uninsulated cable qualifies. Keep other mods' common wire tags unchanged.
        tag(ModTags.Items.COPPER_CONDUCTORS).add(TagEntry.optionalElement(Computera.COPPER_CABLE));

        // Data cable insulation accepts leather standalone and optionally Machinera/modded rubber.
        tag(ModTags.Items.CABLE_INSULATION)
                .addTag(Tags.Items.LEATHERS)
                .addOptionalTag(ModTags.Items.C_RUBBERS);

        // Mod-scoped groupings.
        tag(ModTags.Items.COMPUTE_CARDS).add(
                ModItems.COMPUTE_CARD_1.get(),
                ModItems.COMPUTE_CARD_2.get(),
                ModItems.COMPUTE_CARD_3.get(),
                ModItems.COMPUTE_CARD_4.get(),
                ModItems.COMPUTE_CARD_5.get()
        );

        tag(ModTags.Items.PROGRAM_STORAGE).add(
                ModItems.HARD_DRIVE.get(),
                ModItems.FLASH_DRIVE.get(),
                ModItems.PUNCHED_CARD.get()
        );

        tag(ModTags.Items.CABLES).add(
                ModItems.CABLE.get(),
                ModItems.LOGISTICS_PIPE.get()
        );

        // Symmetric with block tag c:chests; intentionally excluded from c:chests/wooden.
        tag(ModTags.Items.C_CHESTS).add(
                ModItems.CRATE.get()
        );

        // Network Connector is a wireless linking tool, not a wrench (excluded from c:tools/wrench).
        tag(ModTags.Items.C_TOOLS).add(
                ModItems.NETWORK_CONNECTOR.get()
        );

        tag(ModTags.Items.C_BOOKS).add(
                ModItems.GUIDE_BOOK.get()
        );
    }
}
