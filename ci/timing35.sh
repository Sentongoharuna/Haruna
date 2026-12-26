#!/usr/bin/env bash
# 600 seconds of artificial 4K timestamps. Repeat a one-second GOP to keep CI cheap.
set -euo pipefail
work=$(mktemp -d)
ffmpeg -nostdin -loglevel error -f lavfi -i 'color=c=gray:size=3840x2160:rate=30' -frames:v 30 -threads 2 -c:v libx264 -preset veryfast -bf 0 -pix_fmt yuv420p "$work/unit.mp4"
ffmpeg -nostdin -loglevel error -stream_loop 599 -i "$work/unit.mp4" -f lavfi -i anullsrc=r=48000:cl=mono -t 600 -c:v copy -c:a aac -movflags +faststart "$1"
ffprobe -v error -show_entries stream=codec_name,nb_frames,width,height,duration "$1"
