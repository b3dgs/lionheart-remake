#!/bin/bash
# sheet.sh <clip.mp4> <out.png> <start_s> <interval_s> <cols> <rows> [thumb_w]
T=$(cd "$(dirname "$0")/.." && pwd)
CLIP=$1; OUT=$2; SS=$3; IV=$4; COLS=$5; ROWS=$6; TW=${7:-284}
ffmpeg -loglevel error -y -ss $SS -i $CLIP -vf "fps=1/$IV,scale=$TW:-1:flags=area,drawtext=fontfile=/usr/share/fonts/opentype/inter/Inter-Bold.otf:text='%{eif\:(t+$SS)*50\:d}':x=3:y=h-13:fontsize=11:fontcolor=white:box=1:boxcolor=black@0.7,tile=${COLS}x${ROWS}:padding=2" -frames:v 1 $OUT
