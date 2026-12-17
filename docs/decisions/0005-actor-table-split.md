# 0005 Actor table split

Context: the 100 types of `original/enemies.tsv` (column `tactic`, 0 to 101 without 1 and 9) are written by G08, G12 and G15 to G20, partly at the same time.

Decision: types are grouped by behaviour into packages `actor.<behaviour>`, each with one registry file and one owner batch; bosses in
`actor.boss.<behaviour>`. No world or enemy name in a package or class. `actor.catalog.ActorCatalog` lists the registries and refuses
a type in two of them.

Consequences: parallel batches never share a file. Types 87 and 88 (boss 7) go to G20; pickups 38 to 40 and 54 go to G08 (open points
of game.md). `ActorCatalogTest` keeps the table, the batches and the names in step with `enemies.tsv`.
