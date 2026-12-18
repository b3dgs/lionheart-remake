# 0006 Data formats

Context: worlds, stages, themes, actor types, difficulties and stories are data (game.md rule 2, requirements P1, T1, T5, E5, W2), filled later in parallel.

Decision: strict JSON, `format` `lionheart.<name>` and `version` first, read only through the engine `JsonReader`, `Configuration.checkFormat`,
`Schema` and `Parameter`. One record per format holds its schema and reader, in the package of [architecture.md](../architecture.md); it refuses
another format, a newer version, a missing or unknown field, naming file, line and field. Lengths are pixels of the specs in the file, converted
by the reader through `core.Scale`. Theme parts and actor values are free JSON values until G09 and the actor batches give them schemas.

Consequences: the editor registers every format (`validate`, `schema`, agent server); one example each in `game/src/test/resources/data/`, read by a test.
