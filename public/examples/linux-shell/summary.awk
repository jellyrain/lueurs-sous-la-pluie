function mean(total, count) {
    return count ? total / count : 0
}
BEGIN {
    FS = "\t"
}
NF != 3 || $1 == "" || ($2 != "ok" && $2 != "fail") || $3 !~ /^[0-9]+$/ {
    printf "invalid record at %s:%d\n", FILENAME, FNR > "/dev/stderr"
    bad = 1
    next
}
{
    requests[$1]++
    bytes[$1] += $3
}
END {
    if (bad)
        exit 2
    for (user in requests) {
        printf "%s\t%d\t%d\t%.2f\n", user, requests[user], \
            bytes[user], mean(bytes[user], requests[user])
    }
}
