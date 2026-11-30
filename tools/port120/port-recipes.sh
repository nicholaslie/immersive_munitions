#!/bin/sh
# Carries tools/CasingRecipes.java from the 1.21.1 branch to main (Forge 1.20.1) and rewrites the recipes with it.
#
#   sh tools/port120/port-recipes.sh [ref]     (from the root of a main checkout or worktree; Git Bash on Windows)
#
# ref is the 1.21.1 commit to take the generator from (default: 1.21.1). to120.sed turns 1.21 recipe JSON into
# 1.20.1's (c: tags to forge:, basePredicate to base_ingredient, result "id" to "item", NeoForge conditions to Forge's,
# data components to NBT); to120post.pl makes the multi-line changes sed can't (the assembler's nested "result", the
# hand-loading recipes' outputs). Check afterwards that `git diff` only shows the changes you meant to carry over.
set -e
ref=${1:-1.21.1}
here=$(dirname "$0")
git show "$ref:tools/CasingRecipes.java" | sed -f "$here/to120.sed" | perl "$here/to120post.pl" > tools/CasingRecipes.java
java tools/CasingRecipes.java
