#!/bin/sh
# Push local HEAD to origin/main through the GitHub Git Data API when the git HTTPS
# transport is flaky (CONNECT 502 / SSL EOF).
set -e
REPO=303world/ios27-calculator
cd /var/minis/workspace/ioscalc
FILES=$(git show --name-only --format= HEAD)
MSGV=$(git log -1 --format=%B HEAD)
# Build the tree payload from the changed files only, on top of the remote main tree.
TREE_JSON='{"base_tree":"'"$(gh api repos/$REPO/commits/main --jq '.commit.tree.sha')"'","tree":['
FIRST=1
for f in $FILES; do
  BLOB=$(gh api repos/$REPO/git/blobs -X POST -f content="$(base64 -w0 "$f" | tr -d '\n')" -f encoding=base64 --jq '.sha')
  if [ $FIRST -eq 0 ]; then TREE_JSON="$TREE_JSON,"; fi
  FIRST=0
  TREE_JSON="$TREE_JSON{\"path\":\"$f\",\"mode\":\"100644\",\"type\":\"blob\",\"sha\":\"$BLOB\"}"
done
TREE_JSON="$TREE_JSON]}"
printf '%s' "$TREE_JSON" > /tmp/tree.json
TREE=$(gh api repos/$REPO/git/trees -X POST --input /tmp/tree.json --jq '.sha')
PARENT=$(gh api repos/$REPO/commits/main --jq '.sha')
printf '%s' "{\"message\":\"$MSGV\",\"tree\":\"$TREE\",\"parents\":[\"$PARENT\"]}" > /tmp/commit.json
NEW=$(gh api repos/$REPO/git/commits -X POST --input /tmp/commit.json --jq '.sha')
gh api repos/$REPO/git/refs/heads/main -X PATCH -f sha="$NEW" --jq '.object.sha' | head -1
echo "pushed $NEW"
