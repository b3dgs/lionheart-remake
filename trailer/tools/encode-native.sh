#!/bin/bash
# encode-native.sh <lossless 852x480 render> <out folder> [megabytes of the file, default 49]
# The trailer from the lossless render of
#   python3 -I ../../lionengine/scripts/trailer.py edit.json out/native-lossless.mp4 --profile p480 --pix rgb
# Two files of the size asked, two passes of x264 each, the sound copied:
#   lionheart-remake-trailer-480p.mp4  852x480, H.264 High 4:4:4: a colour for each pixel. To scale by a whole number
#                                      with the nearest pixel (ffmpeg, mpv, VLC, Chromium). Not for Safari or for a
#                                      hardware decoder: they read 4:2:0 only.
#   lionheart-remake-trailer-480p-web.mp4  the same in H.264 High 4:2:0, for a web page and every player.
set -e
SRC=$1; OUT=$2; MB=${3:-49}
C='in_range=full:out_range=tv:out_color_matrix=bt709'
TAGS="-colorspace bt709 -color_primaries bt709 -color_trc bt709 -color_range tv"
# pixel art: no psychovisual noise, and the colour as good as the light (x264 lowers it by 6 in 4:4:4)
P444='psy-rd=0,0:chroma-qp-offset=-4'
DUR=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$SRC")
ABITS=$(ffprobe -v error -select_streams a:0 -show_entries stream=bit_rate -of csv=p=0 "$SRC")
# video rate: the size asked, less the sound and 12 kb/s for the container
RATE=$(python3 -c "print(int($MB * 8000 / $DUR - $ABITS / 1000 - 12))")
mkdir -p "$OUT"
LOG=$(mktemp -u "$OUT/pass-XXXXXX")

encode() { # <out> <scale and format filter> <profile> <x264 params>
  ffmpeg -loglevel error -y -i "$SRC" -vf "$2" -c:v libx264 -preset veryslow -b:v ${RATE}k -profile:v $3 -g 120 \
    -x264-params "$4" -pass 1 -passlogfile "$LOG" -an -f null /dev/null
  ffmpeg -loglevel error -y -i "$SRC" -vf "$2" -c:v libx264 -preset veryslow -b:v ${RATE}k -profile:v $3 -g 120 \
    -x264-params "$4" -pass 2 -passlogfile "$LOG" $TAGS -c:a copy -movflags +faststart "$1"
  rm -f "$LOG"*
  echo "$1: $(stat -c %s "$1") bytes, video ${RATE} kb/s, $(ffmpeg -loglevel info -i "$1" -i "$SRC" \
    -lavfi "[1:v]$2[r];[0:v][r]psnr" -f null - 2>&1 | grep -o 'PSNR.*')"
}

encode "$OUT/lionheart-remake-trailer-480p.mp4" \
  "scale=$C:flags=accurate_rnd+full_chroma_inp,format=yuv444p" high444 "$P444"
# For a web page: browsers and hardware decoders read 4:2:0 only, and show the 4:4:4 file as a broken picture.
encode "$OUT/lionheart-remake-trailer-480p-web.mp4" \
  "scale=$C:flags=accurate_rnd+full_chroma_inp,format=yuv420p" high "psy-rd=0,0"
true
