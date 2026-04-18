#!/bin/bash
# APK 解剖脚本：输出包信息、资源表摘要、大于 1MB 的文件、Dex 方法数
# 用法: ./apk_audit.sh path/to/app-release.apk

APK="$1"
if [ -z "$APK" ]; then
    echo "Usage: $0 <apk>"
    exit 1
fi

if ! command -v aapt2 &> /dev/null; then
    echo "错误：未找到 aapt2，请确保 Android SDK build-tools 已安装并加入 PATH。"
    exit 1
fi

if ! command -v apkanalyzer &> /dev/null; then
    echo "错误：未找到 apkanalyzer，请确保 Android SDK command-line tools 已安装并加入 PATH。"
    exit 1
fi

echo "=== APK 包信息 ==="
aapt2 dump badging "$APK" | head -n 5

echo ""
echo "=== 资源表摘要 ==="
aapt2 dump resources "$APK" | head -n 20

echo ""
echo "=== 大于 1MB 的文件 ==="
unzip -l "$APK" | awk 'NR>3 {print $1, $4}' | awk '$1 > 1048576 {printf "WARNING: %s 占用 %.2f MB\n", $2, $1/1024/1024}'

echo ""
echo "=== Dex 方法引用总数 ==="
apkanalyzer dex references "$APK" | tail -n 1
