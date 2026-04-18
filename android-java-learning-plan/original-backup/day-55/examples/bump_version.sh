#!/bin/bash
# Day 55 示例 2：版本管理脚本
# 自动更新 versionCode、versionName，生成 Git tag 和 release notes

set -e

VERSION_NAME=$1
if [ -z "$VERSION_NAME" ]; then
    echo "Usage: ./bump_version.sh <VERSION_NAME>"
    exit 1
fi

VERSION_CODE=$(date +%s)

# macOS 与 Linux 兼容的 sed 处理
sed -i.bak "s/versionCode .*/versionCode $VERSION_CODE/g" app/build.gradle
sed -i.bak "s/versionName .*/versionName \"$VERSION_NAME\"/g" app/build.gradle
rm -f app/build.gradle.bak

git add app/build.gradle
git commit -m "Release $VERSION_NAME (versionCode $VERSION_CODE)"
git tag "v$VERSION_NAME"

cat > release_notes.md <<EOF
## Release $VERSION_NAME
- versionCode: $VERSION_CODE
- Date: $(date +%Y-%m-%d)
- Changes:
  -
EOF

echo "Release $VERSION_NAME created with versionCode $VERSION_CODE"
