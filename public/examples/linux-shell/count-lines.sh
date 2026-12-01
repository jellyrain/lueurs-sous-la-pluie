#!/usr/bin/env bash
if (( $# != 2 )); then
    printf 'usage: %s INPUT OUTPUT\n' "$0" >&2
    exit 2
fi
if [[ $1 == *$'\n'* || $2 == *$'\n'* ]]; then
    printf 'newline in path is unsupported\n' >&2
    exit 2
fi
input=$1
if [[ $input != /* ]]; then
    input=./$input
fi
if [[ ! -f "$input" || ! -r "$input" ]]; then
    printf 'input must be a readable regular file\n' >&2
    exit 2
fi
if ! out_dir=$(CDPATH= cd -P -- "$(dirname -- "$2")" >/dev/null && printf '%s/.' "$PWD"); then
    printf 'output directory is unavailable\n' >&2
    exit 2
fi
out_dir=${out_dir%/.}
if [[ $out_dir == *$'\n'* ]]; then
    printf 'newline in output directory is unsupported\n' >&2
    exit 2
fi
output="$out_dir/$(basename -- "$2")"
if [[ -L "$output" ]] || [[ -e "$output" && ! -f "$output" ]]; then
    printf 'output must be a regular file path\n' >&2
    exit 2
fi
if [[ "$input" -ef "$output" ]]; then
    printf 'input and output must differ\n' >&2
    exit 2
fi
if ! work=$(mktemp -d -- "$out_dir/.counts.XXXXXX"); then
    printf 'cannot create temporary directory\n' >&2
    exit 1
fi
cleanup() {
    local status=$?
    trap - EXIT
    rm -f -- "$work/sorted" "$work/counts"
    rmdir -- "$work"
    exit "$status"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

if ! LC_ALL=C sort -- "$input" > "$work/sorted"; then
    printf 'sort failed\n' >&2
    exit 1
fi
if ! uniq -c -- "$work/sorted" > "$work/counts"; then
    printf 'count failed\n' >&2
    exit 1
fi
if ! mv -T -- "$work/counts" "$output"; then
    printf 'install result failed\n' >&2
    exit 1
fi
printf 'written: %s\n' "$output"
