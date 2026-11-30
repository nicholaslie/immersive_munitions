# Converts the 1.21.1 recipe generator (tools/CasingRecipes.java) to the 1.20.1 data format; used by port-recipes.sh.
s|(c:ingots/brass)|(forge:ingots/brass)|g
s|"/recipe")|"/recipes")|g
s|recipe/ammo_assembly/rpg_rocket.json|recipes/ammo_assembly/rpg_rocket.json|g
s|\\"basePredicate\\"|\\"base_ingredient\\"|g
s|"basePredicate"|"base_ingredient"|g
s|"result": {"id": "|"result": {"item": "|g
s|{"id": "%s:projectile_%s", "count": %d}|{"item": "%s:projectile_%s", "count": %d}|g
s|new Part("c:paper", 3)|new Part("item:minecraft:paper", 3)|g
s|"p": {"tag": "c:paper"}|"p": {"item": "minecraft:paper"}|g
s|"c:gunpowders"|"forge:gunpowder"|g
s|\\"c:gunpowders\\"|\\"forge:gunpowder\\"|g
s|"c:\([a-z_/]*\)"|"forge:\1"|g
s|\\"c:\([a-z_/]*\)\\"|\\"forge:\1\\"|g
s|"tag": "c:%s"|"tag": "forge:%s"|g
s|"neoforge:conditions": \[{"type": "neoforge:mod_loaded", "modid": "\([%a-z]*\)"}\],|"conditions": [{"type": "forge:mod_loaded", "modid": "\1"}],|g
s|return "{\\"id\\": \\"tacz:ammo\\", \\"count\\": %d, \\"components\\": {\\"minecraft:custom_data\\": {\\"AmmoId\\": \\"%s:%s\\"}}}".formatted(count, ARMORER, id);|return "{\\"item\\": \\"tacz:ammo\\", \\"nbt\\": \\"{AmmoId:\\\\\\"%s:%s\\\\\\"}\\", \\"count\\": %d}".formatted(ARMORER, id, count);|
s|"result": {"item": "immersiveengineering:blueprint", "components": {"immersiveengineering:blueprint": "%s"}},|"result": {"item": "immersiveengineering:blueprint", "nbt": {"blueprint": "%s"}},|
