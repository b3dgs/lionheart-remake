# Convert
The converters of `original/` to the resources of `game`: a development tool, never shipped.
No launcher, the editor or the Android build depends on it. One converter per package
(`convert.level`, `picture`, `theme`, `sound`, `text`, `menu`, `cinematic`, `cave`, `underworld`, `desert`, `beginner`, `arena`), each registered in `Converters`.
A converter writes its whole output through `Output`, the same bytes for the same input; a
converted file is never edited by hand: change the converter, or write an override next to it
(docs/decisions/0008-converted-files.md). Build `convert/target/lionheart-remake-convert.jar`
with `mvn -q -DskipTests package`, run it from the root with
`java -jar convert/target/lionheart-remake-convert.jar <converter...|all> [--check]`.
`--check` must pass before a commit that changes a converter or a converted file.
