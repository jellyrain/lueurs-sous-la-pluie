#!/usr/bin/env bash
printf 'script=%s\n' "$0"
printf 'count=%d\n' "$#"
for item in "$@"; do
    printf 'item=<%s>\n' "$item"
done
