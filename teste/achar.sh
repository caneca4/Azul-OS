#!/bin/bash
apt-get update -qq; DEBIAN_FRONTEND=noninteractive apt-get install -y -qq unzip >/dev/null
apt-get download firefox-esr firefox-esr-l10n-pt-br >/dev/null 2>&1
for f in *.deb; do dpkg -x $f x; done
mkdir o; cd o; unzip -q ../x/usr/lib/firefox-esr/browser/omni.ja 2>/dev/null; cd ..
mkdir l; cd l; unzip -q ../x/usr/lib/firefox-esr/browser/extensions/langpack-pt-BR*.xpi 2>/dev/null; cd ..
mkdir t; cd t; unzip -q ../x/usr/lib/firefox-esr/omni.ja 2>/dev/null; cd ..
echo "== content-title (ftl)"; grep -rn "content-title" o l t --include=*.ftl | head -20
echo "== title-default"; grep -rln "title-default\|data-title" o l t | head -20
echo "== js titulo"; grep -rn "contenttitlesetting\|data-content-title\|titlemodifier\|_getTitleForWindow\|title-separator" o --include=*.js --include=*.mjs --include=*.xhtml | head -20
