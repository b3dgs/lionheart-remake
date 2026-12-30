#!/bin/bash
# strip.sh <video> <out.png> <cols> <thumb_w> t1 t2 ...  -> pictures of the video at these seconds, with their time
V=$1; OUT=$2; COLS=$3; TW=$4; shift 4
D=$(mktemp -d); i=0
for t in "$@"; do
  ffmpeg -loglevel error -y -ss $t -i "$V" -frames:v 1 -vf "scale=$TW:-1:flags=area,drawtext=fontfile=/usr/share/fonts/opentype/inter/Inter-Bold.otf:text='$t':x=4:y=h-16:fontsize=13:fontcolor=white:box=1:boxcolor=black@0.7" $D/$(printf %04d $i).png; i=$((i+1))
done
ROWS=$(( (i + COLS - 1) / COLS ))
ffmpeg -loglevel error -y -pattern_type glob -i "$D/*.png" -vf "tile=${COLS}x${ROWS}:padding=3" -frames:v 1 "$OUT"; rm -rf $D
