#!/usr/bin/env bash
set -euo pipefail
if [[ $1 == view* ]];then exec bash ci/check99.sh "${1#view}";fi
exec bash ci/check94.sh "$1"
