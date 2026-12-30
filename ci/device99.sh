#!/usr/bin/env bash
set -euo pipefail
if [[ $1 == scan* ]];then exec bash ci/scan108.sh "${1#scan}";fi
if [[ $1 == actions || $1 == cameras || $1 == privacy ]];then exec bash ci/actions1074.sh "$1";fi
if [[ $1 == widgetfold ]];then exec bash ci/check99.sh fold widgets;fi
if [[ $1 == widgets ]];then exec bash ci/check99.sh phone widgets;fi
if [[ $1 == interview* ]];then exec bash ci/interview116.sh "${1#interview}";fi
if [[ $1 == view* ]];then exec bash ci/check99.sh "${1#view}";fi
exec bash ci/check94.sh "$1"
