#!/bin/sh
# Encodes the synthesized WAV stems from tools/out/audio into the mod's OGG sounds.
# Requires ffmpeg. Run from vellum/:  sh tools/build-audio.sh
set -e
OUT=src/main/resources/assets/vellum/sounds
mkdir -p "$OUT"
for wav in tools/out/audio/*.wav; do
    [ -e "$wav" ] || continue
    base=$(basename "$wav" .wav)
    case "$base" in
        tier*|mega*|stamp|tick|streak_end|rank_up|new_best|paydex|mythic|legendary|hype_stinger|ambient_coin|tease|resolve|combo|overdrive|rarity_reveal|new_entry)
            # stems from the older sound set: not part of Vellum
            continue
            ;;
    esac
    ffmpeg -y -loglevel error -i "$wav" \
        -af "pan=stereo|c0=c0|c1=c0" -c:a vorbis -strict experimental -q:a 4 -ar 48000 \
        "$OUT/$base.ogg"
    echo "encoded $base.ogg"
done
