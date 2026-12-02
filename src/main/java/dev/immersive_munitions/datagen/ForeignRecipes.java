package dev.immersive_munitions.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.immersive_munitions.ImmersiveMunitions;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Recipes whose result is another mod's item, which isn't registered when the data runs, so they can't be built as
 * recipe objects: smelting our zinc dust into Create's zinc ingot when Create is installed (and Immersive Geology,
 * which hides the dust, isn't). Create has no zinc dust of its own.
 */
public class ForeignRecipes implements DataProvider {
    private final PackOutput.PathProvider recipes;

    public ForeignRecipes(PackOutput output) {
        this.recipes = output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (String kind : List.of("smelting", "blasting"))
            writes.add(DataProvider.saveStable(cache, cooking(kind, kind.equals("smelting") ? 200 : 100),
                    recipes.json(ResourceLocation.fromNamespaceAndPath(ImmersiveMunitions.MODID, "create_zinc_ingot_from_" + kind + "_zinc_dust"))));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private static JsonObject cooking(String kind, int time) {
        JsonArray conditions = new JsonArray();
        conditions.add(modLoaded("create"));
        JsonObject not = new JsonObject();
        not.addProperty("type", "neoforge:not");
        not.add("value", modLoaded("immersivegeology"));
        conditions.add(not);

        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("item", ImmersiveMunitions.MODID + ":zinc_dust");
        JsonObject result = new JsonObject();
        result.addProperty("id", "create:zinc_ingot");

        JsonObject recipe = new JsonObject();
        recipe.add("neoforge:conditions", conditions);
        recipe.addProperty("type", "minecraft:" + kind);
        recipe.addProperty("category", "misc");
        recipe.addProperty("group", "zinc_ingot");
        recipe.add("ingredient", ingredient);
        recipe.add("result", result);
        recipe.addProperty("experience", 0.7f);
        recipe.addProperty("cookingtime", time);
        return recipe;
    }

    private static JsonObject modLoaded(String mod) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "neoforge:mod_loaded");
        condition.addProperty("modid", mod);
        return condition;
    }

    @Override
    public String getName() {
        return "Immersive Munitions recipes for other mods' items";
    }
}
