#!/usr/bin/env bash
if (( $# != 1 )) || [[ ! -d "$1" ]]; then
    printf 'usage: %s DIRECTORY\n' "$0" >&2
    exit 2
fi
shopt -s nullglob
count=0
for file in "$1"/*.txt; do
    [[ -f "$file" ]] || continue
    printf 'file=<%s>\n' "$file"
    count=$((count + 1))
done
printf 'count=%d\n' "$count"
