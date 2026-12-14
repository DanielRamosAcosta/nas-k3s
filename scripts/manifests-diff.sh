#!/usr/bin/env bash
# Writes, as Markdown, what a change does to the cluster: the diff, app by app, between the
# deployed manifests and the synthesized ones. CI posts it on every pull request.
#
#   scripts/manifests-diff.sh <deployed-dir> <synthesized-dir>
#
# Needs dyff, which compares the YAML documents field by field instead of line by line.
set -euo pipefail

deployed="$1"
synthesized="$2"

apps() { find "$1" -mindepth 1 -maxdepth 1 -type d -not -name '.*' -exec basename {} \; ; }
files() { [[ -d "$1" ]] && find "$1" -type f -name '*.yaml' -exec basename {} \; | sort; }

changed_apps=()
details=""

for app in $(sort -u <(apps "$deployed") <(apps "$synthesized")); do
  body=""
  while read -r file; do
    before="$deployed/$app/$file"
    after="$synthesized/$app/$file"
    resource="${file%.yaml}"
    if [[ ! -f "$before" ]]; then
      body+="- ➕ \`$resource\`"$'\n'
    elif [[ ! -f "$after" ]]; then
      body+="- ➖ \`$resource\`"$'\n'
    elif ! cmp -s "$before" "$after"; then
      body+=$'\n'"- ✏️ \`$resource\`"$'\n\n```\n'
      body+="$(dyff between --omit-header --color off "$before" "$after" | sed '/./,$!d')"
      body+=$'\n```\n'
    fi
  done < <(sort -u <(files "$deployed/$app") <(files "$synthesized/$app"))

  if [[ -n "$body" ]]; then
    changed_apps+=("$app")
    details+="<details><summary><b>$app</b></summary>"$'\n\n'"$body"$'\n</details>\n'
  fi
done

echo "## Cambios en los manifiestos"
echo
if [[ ${#changed_apps[@]} -eq 0 ]]; then
  echo "Ninguno: los manifiestos generados son idénticos a los desplegados."
else
  echo "**${#changed_apps[@]} apps cambian:** $(printf '`%s` ' "${changed_apps[@]}")"
  echo
  echo "$details"
fi
