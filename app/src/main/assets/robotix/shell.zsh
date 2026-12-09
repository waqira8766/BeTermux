[[ -o interactive ]] || return 0
autoload -Uz add-zsh-hook compinit
zmodload zsh/complist
HISTFILE=${HISTFILE:-$HOME/.zsh_history}
HISTSIZE=$(( HISTSIZE > 10000 ? HISTSIZE : 10000 ))
SAVEHIST=$(( SAVEHIST > 5000 ? SAVEHIST : 5000 ))
setopt inc_append_history hist_ignore_dups prompt_subst
# Skip insecure completion directories rather than disabling the security check.
(( $+functions[compdef] )) || compinit -i -D
zstyle ':completion:*' menu select
zstyle ':completion:*' matcher-list '' 'm:{a-z}={A-Z}'
zstyle ':completion:*:corrections' format 'correction: %d'
zstyle ':completion:*' completer _complete _correct
zstyle ':completion:*:correct:*' max-errors 1 not-numeric
bindkey '^R' history-incremental-search-backward
bindkey '^S' history-incremental-search-forward
bindkey '^[[C' forward-char
bindkey '^[OC' forward-char

robotix_prompt() {
    local result=$? line ref= dirty= active= exit_status=
    if (( result != 0 )); then exit_status=" %F{red}[$result]%f"; fi
    if [[ -n ${VIRTUAL_ENV:-} ]]; then
        active=" ${VIRTUAL_ENV:t}"
    fi
    if (( $+commands[git] )); then
        local details
        details=$(GIT_OPTIONAL_LOCKS=0 git status --porcelain=v1 --branch --untracked-files=normal 2>/dev/null)
        if [[ $details == '## '* ]]; then
            line=${details%%$'\n'*}
            ref=${line#'## '}
            ref=${ref%%...*}
            [[ $details == *$'\n'* ]] && dirty='*'
            ref=" %F{cyan}${ref//\%/%%}$dirty%f"
        fi
    fi
    PROMPT="%2~$ref${active//\%/%%}$exit_status %# "
}
add-zsh-hook precmd robotix_prompt
source "$ROBOTIX_DIR/common.sh"
source "$ROBOTIX_DIR/image.sh"
if [[ ${ROBOTIX_SUGGESTIONS:-1} == 1 ]]; then
    typeset -g ZSH_AUTOSUGGEST_HIGHLIGHT_STYLE='fg=8'
    typeset -g ZSH_AUTOSUGGEST_BUFFER_MAX_SIZE=160
    if [[ -r $ROBOTIX_PLUGINS/zsh-autosuggestions/zsh-autosuggestions.zsh ]] &&
       (( ! $+functions[_zsh_autosuggest_start] )); then
        source "$ROBOTIX_PLUGINS/zsh-autosuggestions/zsh-autosuggestions.zsh"
    fi
    if [[ -r $ROBOTIX_PLUGINS/zsh-syntax-highlighting/zsh-syntax-highlighting.zsh ]] &&
       (( ! $+functions[_zsh_highlight] )); then
        source "$ROBOTIX_PLUGINS/zsh-syntax-highlighting/zsh-syntax-highlighting.zsh"
    fi
fi
# Two short frames use Zsh's own timer. No fork or timer survives the prompt.
if (( COLUMNS >= 34 )) && [[ -t 1 && ${ROBOTIX_MOTION:-1} == 1 ]] &&
   zmodload zsh/zselect 2>/dev/null; then
    printf '\033[36m%s\033[0m\n%s\n%s\n' '   +-----+    R O B O T I X' '  /  R  /|' '  +-----+/'
    zselect -t 3
    printf '\033[3A\r\033[2K\033[36m%s\033[0m\n\033[2K%s\n\033[2K%s\n' \
        '   +----+     R O B O T I X' '   | R  |\' '   +----+/'
    zselect -t 3
    printf '\033[3A\r\033[0J'
fi
robotix_status
