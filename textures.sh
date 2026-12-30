#!/bin/sh
# Usage: ./textures.sh JDK21_BIN
# Zips resource-pack/ into dist/ and writes its sha1 in resources/config.yml. The same files always give the same sha1.
set -e
cd "$(dirname "$0")"
ZIP=dist/mounts-fenix-textures-1.1.0.zip
rm -f "$ZIP"
"$1/jar" --create --no-manifest --date=2026-01-01T00:00:00Z --file "$ZIP" -C resource-pack pack.mcmeta -C resource-pack assets
SHA1="$(sha1sum "$ZIP" | cut -c1-40)"
sed "s/^  sha1: .*/  sha1: \"$SHA1\"/" resources/config.yml > resources/config.yml.new
mv resources/config.yml.new resources/config.yml
echo "$SHA1"
