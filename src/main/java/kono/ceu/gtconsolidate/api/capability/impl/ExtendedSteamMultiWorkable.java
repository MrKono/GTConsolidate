package kono.ceu.gtconsolidate.api.capability.impl;

import org.jetbrains.annotations.NotNull;

import gregtech.api.GTValues;
import gregtech.api.capability.impl.SteamMultiWorkable;
import gregtech.api.metatileentity.multiblock.ParallelLogicType;
import gregtech.api.metatileentity.multiblock.RecipeMapSteamMultiblockController;
import gregtech.api.recipes.RecipeBuilder;

public class ExtendedSteamMultiWorkable extends SteamMultiWorkable {

    private final ParallelLogicType type;

    public ExtendedSteamMultiWorkable(RecipeMapSteamMultiblockController tileEntity, double conversionRate,
                                      ParallelLogicType parallelLogicType) {
        super(tileEntity, conversionRate);
        this.type = parallelLogicType;
    }

    public ExtendedSteamMultiWorkable(RecipeMapSteamMultiblockController tileEntity, double conversionRate) {
        super(tileEntity, conversionRate);
        this.type = ParallelLogicType.APPEND_ITEMS;
    }

    @Override
    public @NotNull ParallelLogicType getParallelLogicType() {
        return this.type;
    }

    @Override
    protected long getMaxParallelVoltage() {
        return GTValues.V[GTValues.LV] * getParallelLimit();
    }

    @Override
    public void applyParallelBonus(@NotNull RecipeBuilder<?> builder) {
        int parallel = Math.max(1, parallelRecipesPerformed);

        builder.EUt((int) Math.min(
                getMaxVoltage(),
                Math.ceil(builder.getEUt() * 1.5 / parallel)))
                .duration((int) Math.ceil(builder.getDuration() * 1.5));
    }
}
