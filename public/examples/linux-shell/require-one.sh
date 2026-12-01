#!/usr/bin/env bash
if (( $# != 1 )); then
    printf 'usage: %s FILE\n' "$0" >&2
    exit 2
fi
printf 'selected: %s\n' "$1"
