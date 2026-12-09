img() {
    if [ "$#" -ne 1 ] || [ ! -f "$1" ] || [ ! -r "$1" ]; then
        printf 'Usage: img <readable image file>\n' >&2
        return 2
    fi
    local image_file size payload
    image_file=$1
    case $image_file in /*) ;; *) image_file=./$image_file ;; esac
    if [ "${ROBOTIX_IMAGE_MODE:-kitty}" != kitty ] || [ ! -t 1 ]; then
        if command -v chafa >/dev/null 2>&1; then
            chafa --format=symbols -- "$image_file"
        else
            printf 'Install chafa to use symbol previews.\n' >&2
            return 1
        fi
        return
    fi
    size=$(wc -c < "$image_file") || return
    if [ "$size" -le 700000 ] && [ "$size" -gt 0 ] &&
        { case "$image_file" in *.[pP][nN][gG]|*.[jJ][pP][gG]|*.[jJ][pP][eE][gG]|*.[wW][eE][bB][pP]) true ;; *) false ;; esac; }; then
        payload=$(base64 < "$image_file") || return
    else
        if ! command -v convert >/dev/null 2>&1; then
            if command -v chafa >/dev/null 2>&1; then
                chafa --format=symbols -- "$image_file"
            else
                printf 'Install ImageMagick or chafa to preview this file.\n' >&2
                return 1
            fi
            return
        fi
        payload=$( (set -o pipefail; convert -limit memory 64MiB -limit map 128MiB \
            "${image_file}[0]" -auto-orient -thumbnail '640x640>' -strip png:- | base64)) || return
    fi
    # Kitty direct-data chunks. Format 100 is PNG per Kitty; Robotix also
    # accepts JPEG and WebP in this field through Android's image decoder.
    printf '%s\n' "$payload" | tr -d '\n' | awk '
        {
            if (length($0) > 950000 || length($0) == 0) exit 1
            n=length($0)
            for(i=1;i<=n;i+=4096) {
                more=(i+4096<=n)
                printf "\033_G%sq=2,m=%d;%s\033\\", (i==1 ? "a=T,f=100,r=12," : ""),more,substr($0,i,4096)
            }
            printf "\r\n"
        }'
}
