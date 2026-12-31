package kono.ceu.gtconsolidate.common;

import static gregtech.api.GTValues.UEV;
import static gregtech.api.GTValues.UV;
import static gregtech.api.GTValues.VA;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.fluids.store.FluidStorageKeys;
import gregtech.api.recipes.RecipeBuilder;
import gregtech.api.recipes.RecipeMaps;
import gregtech.api.recipes.builders.SimpleRecipeBuilder;
import gregtech.api.recipes.ingredients.GTRecipeInput;
import gregtech.api.recipes.recipeproperties.TemperatureProperty;
import gregtech.api.unification.material.Materials;

import gregicality.multiblocks.api.recipes.GCYMRecipeMaps;

import kono.ceu.gtconsolidate.api.recipes.GTConsolidateRecipeMaps;

public class RecipeMapModify {

    public static void modifyRecipeMap() {
        // Compressor
        if (RecipeMaps.COMPRESSOR_RECIPES.getMaxFluidInputs() < 1) {
            RecipeMaps.COMPRESSOR_RECIPES.setMaxFluidInputs(1);
        }
    }

    public static void modifyRecipeBuild() {
        RecipeMaps.BLAST_RECIPES.onRecipeBuild(
                recipeBuilder -> {
                    GTConsolidateRecipeMaps.TURBO_BLAST_RECIPE.recipeBuilder()
                            .inputs(recipeBuilder.getInputs().toArray(new GTRecipeInput[0]))
                            .fluidInputs(recipeBuilder.getFluidInputs())
                            .outputs(recipeBuilder.getOutputs())
                            .fluidOutputs(recipeBuilder.getFluidOutputs())
                            .chancedOutputs(recipeBuilder.getChancedOutputs())
                            .blastFurnaceTemp(recipeBuilder.getBlastFurnaceTemp())
                            .duration(recipeBuilder.getDuration())
                            .EUt(recipeBuilder.getEUt())
                            .buildAndRegister();
                });

        RecipeMaps.VACUUM_RECIPES.onRecipeBuild(builder -> {
            RecipeBuilder<SimpleRecipeBuilder> vfBuilder = GTConsolidateRecipeMaps.ABSOLUTE_VACUUM_RECIPE
                    .recipeBuilder()
                    .inputs(builder.getInputs().toArray(new GTRecipeInput[0]))
                    .outputs(builder.getOutputs())
                    .chancedOutputs(builder.getChancedOutputs());
            // Remove Liquid Helium from input, keeping every other fluid (e.g. cryotheum).
            // The order must be deterministic and put non-molten fluids first: GTCEu registers a
            // recipe by its exact input sequence and rejects it when an already registered recipe
            // is a prefix of that sequence, so "mold + molten + cryotheum" is rejected after
            // "mold + molten" (the liquid-helium recipe with the helium removed), while
            // "mold + cryotheum + molten" registers fine. Iterating a HashMap made this depend
            // on the launch, so those recipes randomly disappeared.
            Fluid liquidHelium = Materials.Helium.getFluid(FluidStorageKeys.LIQUID);
            List<GTRecipeInput> fluidInputs = builder.getFluidInputs().stream()
                    .filter(input -> !input.getInputFluidStack().getFluid().equals(liquidHelium))
                    .sorted(Comparator
                            .comparing((GTRecipeInput input) -> isMolten(input.getInputFluidStack().getFluid()))
                            .thenComparing(input -> input.getInputFluidStack().getFluid().getName()))
                    .map(input -> input.copyWithAmount(input.getAmount()))
                    .collect(Collectors.toList());
            vfBuilder.fluidInputs(fluidInputs);
            // A recipe that still needs an extra fluid on top of the material being cooled
            // (e.g. cryotheum) runs two voltage tiers cheaper than the refrigerant-free one.
            vfBuilder.EUt(fluidInputs.size() >= 2 ? VA[UV] : VA[UEV]);
            // Remove Helium from output
            Fluid helium = Materials.Helium.getFluid(FluidStorageKeys.GAS);
            List<FluidStack> fluidOutputs = builder.getFluidOutputs().stream()
                    .filter(fluid -> !fluid.getFluid().equals(helium))
                    .map(FluidStack::copy)
                    .collect(Collectors.toList());
            vfBuilder.fluidOutputs(fluidOutputs);
            vfBuilder.buildAndRegister();
        });
    }

    private static boolean isMolten(Fluid fluid) {
        return fluid.getName().startsWith("molten.");
    }

    public static void modifyRecipeBuildLow() {
        GCYMRecipeMaps.ALLOY_BLAST_RECIPES.getRecipeList().forEach(recipe -> {
            GTConsolidateRecipeMaps.TURBO_BLAST_RECIPE.recipeBuilder()
                    .inputs(recipe.getInputs().toArray(new GTRecipeInput[0]))
                    .fluidInputs(recipe.getFluidInputs())
                    .outputs(recipe.getOutputs())
                    .fluidOutputs(recipe.getFluidOutputs())
                    .chancedOutputs(recipe.getChancedOutputs().getChancedEntries())
                    .blastFurnaceTemp(recipe.getProperty(TemperatureProperty.getInstance(),
                            recipe.getRecipePropertyStorage().getRecipePropertyValue(TemperatureProperty.getInstance(),
                                    0)))
                    .duration(recipe.getDuration())
                    .EUt(recipe.getEUt())
                    .buildAndRegister();
        });
    }
}
