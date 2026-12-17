# Structure templates

Drop your `.nbt` structure templates here. Each file's name is its **type key**:

```
data/recruitsvillages/structures/town_hall.nbt   → type "town_hall"
data/recruitsvillages/structures/house.nbt       → type "house"
data/recruitsvillages/structures/farm.nbt        → type "farm"
data/recruitsvillages/structures/barracks.nbt    → type "barracks"
data/recruitsvillages/structures/market.nbt       → type "market"
```

They are loaded at runtime as the resource `recruitsvillages:<name>` and placed by
`materialize/StructurePlacer`. If a file is missing, a colored placeholder block is
placed instead, so development is never blocked on art.

**After adding or changing a file you must rebuild** (`./gradlew build`) or, in a dev
run, restart the client — resources are copied at build time. Then found/materialize a
village to see it placed.

See `docs/STRUCTURE-AUTHORING.md` for the full build-and-export guide and the rules
each template must follow (origin at the bottom corner, footprint under the spacing,
own foundation, etc.).
