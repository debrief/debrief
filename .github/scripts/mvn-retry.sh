#!/usr/bin/env bash
# Run a Maven command, and run it again (up to 3 attempts in all) only when it
# failed to download something: Maven Central rate-limits CI runners (HTTP 429)
# and Maven then reports an artifact that exists as missing. A failure with no
# download error, such as a test failure, is not retried.
#
# Usage: .github/scripts/mvn-retry.sh ./mvnw -B verify ...
set -uo pipefail

# 'Could not mirror artifact' is Tycho's, for a bundle from an Eclipse p2 site
PATTERN='Could not transfer artifact|Could not mirror artifact|Failed to read artifact descriptor|Could not find artifact|Unresolveable build extension|Could not resolve dependencies|status code: (429|5[0-9][0-9])|Connection reset|Connect timed out|Read timed out|Remote host terminated the handshake'
log=$(mktemp)
for n in 1 2 3; do
  "$@" 2>&1 | tee "$log"
  status=${PIPESTATUS[0]}
  [ "$status" = 0 ] && exit 0
  if ! grep -Eq "$PATTERN" "$log"; then
    exit "$status"
  fi
  if [ "$n" = 3 ]; then
    echo "::error::Maven failed to download artifacts after 3 attempts"
    exit "$status"
  fi
  echo "::warning::[attempt ${n}/3] Maven failed to download artifacts; retrying in $((${MVN_RETRY_SLEEP:-60} * n)) s"
  # Maven records a failed download in a *.lastUpdated file and won't try it
  # again for a day, so remove those before retrying
  find ~/.m2/repository -name '*.lastUpdated' -delete 2>/dev/null
  sleep $((${MVN_RETRY_SLEEP:-60} * n))
done
