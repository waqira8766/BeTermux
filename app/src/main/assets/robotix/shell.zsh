[[ -o interactive ]] || return 0
[[ ${_raquaza_zsh_loaded:-0} == 0 ]] || return 0
typeset -g _raquaza_zsh_loaded=1
# The startup dashboard and command output already use explicit line endings.
unsetopt prompt_sp
RPROMPT= RPS2=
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
bindkey '^[[Z' reverse-menu-complete
# Offer an explicit correction widget as well as the Tab completion candidates.
autoload -Uz _correct_word
zle -C robotix-correct-word complete-word _correct_word
bindkey '^Xc' robotix-correct-word

source "$ROBOTIX_DIR/prompt.sh"
robotix_started=-1
robotix_preexec() {
    robotix_started=$SECONDS
}
robotix_precmd() {
    local result=$? elapsed=0
    if (( robotix_started >= 0 )); then elapsed=$(( SECONDS - robotix_started )); fi
    robotix_started=-1
    robotix_prompt_context "$result" "$elapsed"
    # Protect percent escapes in Git and venv names from zsh's prompt expansion.
    robotix_prompt_git=${robotix_prompt_git//\%/%%}
    robotix_prompt_env=${robotix_prompt_env//\%/%%}
    local status_color=green
    (( result == 0 )) || status_color=red
    RPROMPT=
    PROMPT='%F{cyan} %2~%f%F{blue}${robotix_prompt_git}%f%F{yellow}${robotix_prompt_env}%f  %F{'${status_color}'}${robotix_prompt_result}%f%F{yellow}${robotix_prompt_time}%f  ❯ '
}
add-zsh-hook preexec robotix_preexec
add-zsh-hook precmd robotix_precmd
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
if (( $+widgets[autosuggest-accept] )); then
    bindkey '^F' autosuggest-accept
fi
raquaza
# Fuzzy history only changes the editable buffer. Enter remains a separate action.
if (( $+commands[fzf] )); then
    robotix_fuzzy_history() {
        local selected
        selected=$(fc -lnr 1 | fzf --height=45% --reverse --query="$LBUFFER") || { zle reset-prompt; return; }
        BUFFER=$selected
        CURSOR=${#BUFFER}
        zle reset-prompt
    }
    zle -N robotix_fuzzy_history
    bindkey '^R' robotix_fuzzy_history
fi
