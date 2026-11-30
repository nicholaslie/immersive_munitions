# The multi-line conversions after to120.sed (see port-recipes.sh); reads the generator on stdin, writes it to stdout.
undef $/; $_ = <STDIN>;
s|( +)"ammo": "item:%s:%s",\n +"count": 1\n|$1"result": {"ammo": "item:%s:%s", "count": 1}\n|;
s|\\"neoforge:conditions\\":|\\"conditions\\":|;
s|\? "\{\\"id\\": \\"%s\\", \\"count\\": %d\}"|? "{\\"item\\": \\"%s\\", \\"count\\": %d}"|;
s|: "\{\\"id\\": \\"tacz:ammo\\", \\"count\\": %d, \\"components\\": \{\\"minecraft:custom_data\\": \{\\"AmmoId\\": \\"%s\\"\}\}\}"|: "{\\"item\\": \\"tacz:ammo\\", \\"count\\": %d, \\"nbt\\": \\"{AmmoId:\\\\\\"%s\\\\\\"}\\"}"|;
print;
