#!/usr/bin/env bash
#
# Pull request checks from .agents/rules/commits.md.
# Reads PR_TITLE, PR_BODY and PR_BRANCH. An empty PR_BRANCH skips the branch check.

set -euo pipefail

types='feat|fix|perf|refactor|chore|docs|style|build|ci'
scopes='app|tv|common|resources|openapi|widget|i18n|ci|deps|gradle|agents'
dashes=$'\xe2\x80\x93|\xe2\x80\x94'

failed=0

fail() {
  echo "::error::$1"
  failed=1
}

title=${PR_TITLE:-}
body=${PR_BODY:-}
branch=${PR_BRANCH:-}

if ! [[ $title =~ ^($types)(\(($scopes)\))?:\ [a-z0-9] ]]; then
  fail "Title must be '<type>(<scope>): <lowercase subject>'. Types: $types. Scopes: $scopes."
fi
if [ "${#title}" -gt 72 ]; then
  fail "Title is ${#title} characters, the limit is 72."
fi
if [[ $title == *. ]]; then
  fail "Title must not end with a period."
fi
if [[ $title =~ $dashes ]] || [[ $body =~ $dashes ]]; then
  fail "Use plain hyphens instead of em or en dashes in the title and body."
fi

if grep -qiE '^## (summary|changes|test plan)' <<<"$body"; then
  fail "Body must not use Summary, Changes or Test plan headings. Write one short paragraph and up to 3 bullets."
fi
if grep -qiE 'generated (with|by) |co-authored-by: claude' <<<"$body"; then
  fail "Body must not carry AI attribution."
fi

if [ -n "$branch" ] && ! [[ $branch =~ ^($types)/([0-9]+-)?[a-z0-9]+(-[a-z0-9]+){1,4}$ ]]; then
  fail "Branch must be '<type>/<issue>-<slug>' or '<type>/<slug>' with a 2-5 word slug."
fi

exit "$failed"
