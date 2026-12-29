package kono.ceu.gtconsolidate.api.recipes.machine;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.Nullable;

import gregtech.api.recipes.Recipe;
import gregtech.api.recipes.RecipeBuilder;
import gregtech.api.recipes.RecipeMap;

/**
 * Recipe map for the Absolute Freezer.
 * <p>
 * The same output can be registered both without a refrigerant (e.g. mold + molten metal) and with one
 * (e.g. mold + cryotheum + molten metal, at a lower EUt). The default ingredient-trie lookup returns
 * whichever of those it reaches first, which depends on the order of the fluid tanks, so the refrigerant
 * recipe may never be selected even when the refrigerant is supplied. Prefer the recipe with the most
 * inputs (and, on a tie, the lower EUt) so that supplying a refrigerant reliably selects its recipe.
 */
public class RecipeMapAbsoluteVacuum<R extends RecipeBuilder<R>> extends RecipeMap<R> {

    public RecipeMapAbsoluteVacuum(String unlocalizedName, int maxInputs, int maxOutputs, int maxFluidInputs,
                                   int maxFluidOutputs, R defaultRecipe, boolean isHidden) {
        super(unlocalizedName, maxInputs, maxOutputs, maxFluidInputs, maxFluidOutputs, defaultRecipe, isHidden);
    }

    @Override
    @Nullable
    public Recipe findRecipe(long voltage, List<ItemStack> inputs, List<FluidStack> fluidInputs,
                             boolean exactVoltage) {
        // The handler-backed lists contain empty stacks and empty tanks; the default lookup
        // filters those out, and findRecipeCollisions does not, so do it here as well.
        List<ItemStack> items = inputs.stream().filter(stack -> !stack.isEmpty()).collect(Collectors.toList());
        List<FluidStack> fluids = fluidInputs.stream()
                .filter(fluid -> fluid != null && fluid.amount != 0)
                .collect(Collectors.toList());
        // A refrigerant recipe only competes with its refrigerant-free counterpart when at least
        // two fluids are present, so keep the default lookup for everything else.
        if (fluids.size() >= 2) {
            Set<Recipe> candidates = findRecipeCollisions(items, fluids);
            if (candidates != null && !candidates.isEmpty()) {
                Recipe preferred = candidates.stream()
                        .filter(recipe -> exactVoltage ? recipe.getEUt() == voltage : recipe.getEUt() <= voltage)
                        .filter(recipe -> recipe.matches(false, items, fluids))
                        .max(Comparator
                                .comparingInt((Recipe recipe) -> recipe.getInputs().size() +
                                        recipe.getFluidInputs().size())
                                .thenComparing(Comparator.comparingInt(Recipe::getEUt).reversed()))
                        .orElse(null);
                if (preferred != null) {
                    return preferred;
                }
            }
        }
        return super.findRecipe(voltage, inputs, fluidInputs, exactVoltage);
    }
}
