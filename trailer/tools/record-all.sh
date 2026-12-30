#!/bin/bash
# record-all.sh: records again every take the trailer can use, into clips/, by the TakeRecorder of the engine (.mkv lossless, .wav, .tsv of marks). About 40 minutes on 4 cores, 4.5 GB.
# Run build.sh first. A take is a deterministic replay: the same game gives the same frames, so after a fix of the game
# the edit list still points at the same moments (steps), unless the fix moves them.
set -e
. "$(dirname "$0")/env.sh"
F=$TRAILER/clips/full; S=$TRAILER/clips/special; R=$TRAILER/routes
mkdir -p "$F" "$S" "$R"
ON='"dynamicEffects": true, "swordLevel": true'
OFF='"dynamicEffects": false, "swordLevel": true'
python3 "$HERE/themes.py" "$REPO" "$TRAILER"

# 1. Every stage, wide view (426x240), dynamic effects on
for n in 1-1 1-2 1-3 1-e 2-1 2-2 3-1 3-2 3-3 4-1 7-1 7-2 8-1 u-1 u-2 u-e d-1 d-2 d-e battle training dusk meet-1; do
  "$HERE/rec.sh" "$F/$n-wide.mkv" 426x240 60 playtest=stage-$n.json log="$F/$n-wide.csv"
done
# 2. The stages with a forced scroll, wide too. Their routes hold when the hero is held by the edges of the 320 view, so
#    the recorder holds him there (hold=320, see patch_camera.py): the same steps as in 320x240, drawn 426 wide.
for n in 5-1 5-e 6-1 6-e; do
  "$HERE/rec.sh" "$F/$n-wide.mkv" 426x240 60 playtest=stage-$n.json hold=320 log="$F/$n-wide.csv"
done
# 3. Original mode, base view, colour themes, effects off
"$HERE/rec.sh" "$S/1-1-original.mkv" 280x208 60 size=280x208 playtest=stage-1-1.json options='"originalGame": true' log="$S/1-1-original.csv"
"$HERE/rec.sh" "$S/1-1-original50.mkv" 280x208 50 size=280x208 refresh=50 playtest=stage-1-1.json options='"originalGame": true' to=1500
"$HERE/rec.sh" "$S/1-1-base.mkv" 320x240 60 size=320x240 playtest=stage-1-1.json log="$S/1-1-base.csv"
for th in 1-2 1-3 dusk dawn day cold; do
  "$HERE/rec.sh" "$S/1-1-theme-$th.mkv" 426x240 60 playtest=stage-1-1.json data="$TRAILER/data/swamp-$th" log="$S/1-1-theme-$th.csv"
done
for st in d-1 d-2; do for th in dawn day dusk; do
  "$HERE/rec.sh" "$S/$st-theme-$th.mkv" 426x240 60 playtest=stage-$st.json data="$TRAILER/data/desert-$th"
done; done
for a in "3-1 2700" "2-2 4400" "4-1 1400" "1-3 2700"; do set -- $a
  "$HERE/rec.sh" "$S/$1-noeffects.mkv" 426x240 60 playtest=stage-$1.json options="$OFF" to=$2 log="$S/$1-noeffects.csv"
done
# 4. Zoom, at 1920x1080: the presses are timed on the music (steps of the take; see edit.json, shot "zoom-1-1")
"$HERE/rec2.sh" "$S/zoom-1-1-d.mkv" 1920x1080 60 size=426x240 direct=1 playtest=stage-1-1.json window=1920x1080 outsize=1920x1080 \
  sharp=1 extra=591:zoom-in,595:zoom-in,599:zoom-in,659:zoom-out,663:zoom-out,667:zoom-out,671:zoom-out from=360 to=800
# 5. Launcher menu and modes
"$HERE/rec2.sh" "$S/menu-modes.mkv" 852x480 60 size=426x240 outsize=852x480 menu=520 menuonly=1 \
  menuscript=70:mode+1,120:mode+1,170:mode+1,220:mode+1,270:mode+1,320:mode+1,370:mode+1,420:mode+1
"$HERE/rec2.sh" "$S/speedrun-1-1.mkv" 426x240 60 size=426x240 playtest=stage-1-1.json to=600 \
  options="$ON, \"mode\": \"speedrun\", \"story\": \"lionheart\", \"stage\": \"1-1\", \"difficulty\": \"normal\""
"$HERE/rec2.sh" "$S/battle.mkv" 426x240 60 size=426x240 playtest=stage-battle.json log="$S/battle.csv" \
  options="$ON, \"mode\": \"battle\", \"difficulty\": \"normal\""
"$HERE/rec2.sh" "$S/training.mkv" 426x240 60 size=426x240 playtest=stage-training.json \
  options="$ON, \"mode\": \"training\", \"difficulty\": \"normal\""
"$HERE/rec2.sh" "$S/coop-shared-1-1.mkv" 426x240 60 size=426x240 players=2 playtest=stage-1-1.json p2delay=30 to=1500 \
  log="$S/coop-shared-1-1.csv" options="$ON, \"mode\": \"coop\", \"story\": \"lionheart\", \"difficulty\": \"normal\""
"$HERE/rec2.sh" "$S/coop-split-1-1.mkv" 426x240 60 size=426x240 players=2 playtest=stage-1-1.json p2delay=120 to=1500 \
  log="$S/coop-split-1-1.csv" options="$ON, \"mode\": \"coop\", \"story\": \"lionheart\", \"difficulty\": \"normal\", \"splitScreen\": true"
# the two players close to each other, so that each half shows both (steps 60 to 150; later the second one falls behind)
"$HERE/rec2.sh" "$S/coop-split-close-1-1.mkv" 426x240 60 size=426x240 players=2 playtest=stage-1-1.json p2delay=22 to=1500 \
  log="$S/coop-split-close-1-1.csv" options="$ON, \"mode\": \"coop\", \"story\": \"lionheart\", \"difficulty\": \"normal\", \"splitScreen\": true"
for seed in 1 2 3; do
  "$HERE/rec2.sh" "$S/versus-$seed.mkv" 426x240 60 size=426x240 players=2 ai=versus seed=$seed steps=1500 log="$S/versus-$seed.csv" \
    options="$ON, \"mode\": \"versus\""
done
# 6. Random levels: the route of the seed is the one the tests of the game prove
CP="$HERE/classes:$REPO/game/target/classes:$REPO/game/target/test-classes:$(cat "$CLASSPATH_FILE")"
for seed in 7 42 1993; do
  (cd "$REPO" && java -cp "$CP" com.b3dgs.lionheart.random.SeedRoute $seed "$R/random-$seed.json")
  "$HERE/rec2.sh" "$S/random-$seed.mkv" 426x240 60 size=426x240 playtest="$R/random-$seed.json" log="$S/random-$seed.csv" \
    options="$ON, \"mode\": \"random\", \"seed\": $seed"
done
# 7. The big spiders, fought from the front: own inputs (scripts/), found with fight.py and cave3_search.py.
#    2-1: three strokes on the open head, the spider dies at step 193. 2-3 (no playtest in the game, 70 hit points):
#    three strokes land at 154, 171 and 193, then the hero leaves before the small spider reaches him.
"$HERE/rec.sh" "$S/spider-front-2-1.mkv" 426x240 60 playtest="$TRAILER/scripts/spider-front-2-1.json" log="$S/spider-front-2-1.csv"
"$HERE/rec.sh" "$S/cave3-front.mkv" 426x240 60 playtest="$TRAILER/scripts/cave3-front.json" log="$S/cave3-front.csv"
# 8. Intro, with the dynamic effects of the cinematics, and without them to compare (diffclips.py)
"$HERE/rec2.sh" "$S/intro.mkv" 426x240 60 size=426x240 intro=1 to=6000 options="$ON, \"mode\": \"story\""
"$HERE/rec2.sh" "$S/intro-off.mkv" 426x240 60 size=426x240 intro=0 to=6000 options="$OFF, \"mode\": \"story\""
echo "all takes recorded"
# 9. The ending with the amulet, played in place of the intro
"$HERE/rec2.sh" "$S/extro.mkv" 426x240 60 size=426x240 intro=1 extro=amulet to=9000 options="$ON, \"mode\": \"story\""
# 10. Own inputs: the first enemy of 1-1 killed by two strokes in the original mode, the underworld boss left to throw
#     its bubbles; the ancient town 3-3 without the dynamic effects, for the lightning at step 5707
"$HERE/rec.sh" "$S/1-1-original-dino.mkv" 280x208 50 size=280x208 refresh=50 playtest="$TRAILER/scripts/dino-original.json" options='"originalGame": true' to=560
"$HERE/rec.sh" "$S/u-e-bubbles.mkv" 426x240 60 playtest="$TRAILER/scripts/ue-bubbles.json" log="$S/u-e-bubbles.csv" to=760
"$HERE/rec.sh" "$S/3-3-noeffects.mkv" 426x240 60 playtest=stage-3-3.json options="$OFF" to=7200
# 11. View and filters, for the 852x480 trailer: the 4:3 view of 1-2, and 1-3 drawn on a window of 852x480 with the
#     HQ2X then the CRT filter of the engine (surface=: the window is captured with its filter, not the logical frame)
"$HERE/rec.sh" "$S/1-2-base.mkv" 320x240 60 size=320x240 playtest=stage-1-2.json from=3430 to=3520
"$HERE/rec.sh" "$S/1-3-hq2x.mkv" 426x240 60 playtest=stage-1-3.json surface=852x480 filter=hq2x from=2886 to=2976
"$HERE/rec.sh" "$S/1-3-crt.mkv" 426x240 60 playtest=stage-1-3.json surface=852x480 filter=crt from=3797 to=3887
