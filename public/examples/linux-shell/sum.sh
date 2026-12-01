#!/usr/bin/env bash
sum_nonnegative() {
    if (( $# != 2 )) || [[ ! $1 =~ ^[0-9]+$ || ! $2 =~ ^[0-9]+$ ]]; then
        printf 'expected two nonnegative decimal integers\n' >&2
        return 2
    fi
    local left=$1 right=$2
    printf '%d\n' "$((10#$left + 10#$right))"
}

if total=$(sum_nonnegative "$@"); then
    printf 'total=%s\n' "$total"
else
    status=$?
    printf 'calculation failed: %d\n' "$status" >&2
    exit "$status"
fi
