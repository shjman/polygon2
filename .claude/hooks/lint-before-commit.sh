#!/bin/sh
# PreToolUse-хук Claude Code: не даёт сделать git commit, пока не пройдут ktlint и Android Lint.
command=$(jq -r '.tool_input.command // empty')
printf '%s' "$command" | grep -Eq '(^|[^[:alnum:]_-])git([[:space:]]+-[cC][[:space:]]+[^[:space:]]+)*[[:space:]]+commit([^[:alnum:]_-]|$)' || exit 0

cd "$CLAUDE_PROJECT_DIR" || exit 2
if ! output=$(./gradlew ktlintCheck lintDebug --continue -q 2>&1); then
    printf 'Коммит остановлен: ktlint или Android Lint не прошли.\n%s\n' "$output" | tail -n 60 >&2
    exit 2
fi
