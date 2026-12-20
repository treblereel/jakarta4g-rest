#!/bin/sh
# Opens the GWT test page in a headless Chrome. GWT's ExternalBrowser run style starts this
# script with the URL of the page, and stops it when the tests are done.
# Set CHROME to the browser to use, if it is not found here.
if [ -z "$CHROME" ]; then
  for candidate in \
      "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" \
      google-chrome google-chrome-stable chromium chromium-browser; do
    if command -v "$candidate" >/dev/null 2>&1 || [ -x "$candidate" ]; then
      CHROME="$candidate"
      break
    fi
  done
fi
if [ -z "$CHROME" ]; then
  echo "chrome-headless.sh: no Chrome found; set CHROME" >&2
  exit 1
fi
PROFILE=$(mktemp -d "${TMPDIR:-/tmp}/gwt-chrome.XXXXXX")
exec "$CHROME" --headless=new --disable-gpu --no-first-run --no-default-browser-check \
    --user-data-dir="$PROFILE" "$@"
