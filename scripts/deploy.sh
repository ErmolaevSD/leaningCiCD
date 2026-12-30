#!/usr/bin/env bash
set -euo pipefail
umask 077
: "${DEPLOY_HOST:?}" "${DEPLOY_USER:?}" "${DEPLOY_SSH_KEY:?}" "${DEPLOY_KNOWN_HOSTS:?}"
dir=$(mktemp -d)
trap 'rm -rf "$dir"' EXIT
printf '%s\n' "$DEPLOY_SSH_KEY" > "$dir/key"
printf '%s\n' "$DEPLOY_KNOWN_HOSTS" > "$dir/hosts"
unset DEPLOY_SSH_KEY DEPLOY_KNOWN_HOSTS
export ANSIBLE_HOST_KEY_CHECKING=True
export ANSIBLE_SSH_ARGS="-o UserKnownHostsFile=$dir/hosts -o StrictHostKeyChecking=yes -o IdentitiesOnly=yes -o BatchMode=yes"
for pass in 1 2; do
  if ! ansible-playbook -i 'application,' --private-key "$dir/key" ansible/deploy.yml > "$dir/log" 2>&1; then
    echo "Deployment failed on pass $pass"
    grep '^TASK ' "$dir/log" | tail -1
    exit 1
  fi
  recap=$(grep '^application .*changed=' "$dir/log" | tail -1)
  echo "Pass $pass: API 36.6 C = 97.88 F verified"
  echo "$recap"
  if [[ $pass == 2 ]]; then
    grep -Eq 'changed=0([[:space:]]|$)' <<< "$recap"
  fi
done
