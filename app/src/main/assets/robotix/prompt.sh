# Shared between interactive Bash and Zsh. Only fixed shell expressions are used in PS1.
robotix_prompt_context() {
    local result=$1 elapsed=$2 details entry prefix ref=
    local staged= changed= untracked= conflict= ahead= behind=
    robotix_prompt_git= robotix_prompt_env= robotix_prompt_time=
    robotix_prompt_result=''
    [ "$result" -eq 0 ] || robotix_prompt_result=" $result"
    if [ "$elapsed" -ge 1 ]; then robotix_prompt_time="   ${elapsed}s"; fi
    if [ -n "${VIRTUAL_ENV:-}" ]; then
        robotix_prompt_env="   ${VIRTUAL_ENV##*/}"
    fi
    if [ -z "$robotix_prompt_env" ]; then
        if [ -f Cargo.toml ]; then robotix_prompt_env="  Rust"
        elif [ -f package.json ]; then robotix_prompt_env="  Node"
        fi
    fi
    if command -v git >/dev/null 2>&1; then
        details=$(LC_ALL=C GIT_OPTIONAL_LOCKS=0 git -c core.quotePath=true status \
            --porcelain=v1 --branch --untracked-files=normal 2>/dev/null) || return 0
        while IFS= read -r entry; do
            case $entry in
                '## '*)
                    ref=${entry#'## '}
                    case $ref in *'ahead '*) ahead='↑';; esac
                    case $ref in *'behind '*) behind='↓';; esac
                    ref=${ref%%...*}
                    ref=${ref#No commits yet on }
                    ref=${ref#Initial commit on }
                    [ "$ref" != 'HEAD (no branch)' ] || ref=detached
                    ;;
                '?? '*) untracked='?';;
                '!! '*) ;;
                'AA '*|'DD '*|U?\ *|?U\ *) conflict='!';;
                ??\ *)
                    prefix=${entry%" ${entry#?? }"}
                    case $prefix in [^\ ]?) staged='+';; esac
                    case $prefix in ?[^\ ]) changed='~';; esac
                    ;;
            esac
        done <<GIT_STATUS
$details
GIT_STATUS
        if [ -n "$ref" ]; then
            robotix_prompt_git="   $ref"
            prefix=$conflict$staged$changed$untracked$ahead$behind
            [ -z "$prefix" ] || robotix_prompt_git="$robotix_prompt_git $prefix"
        fi
    fi
}
