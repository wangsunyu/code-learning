#!/bin/bash
# 使用 Android SDK cmdline-tools 中的 retrace 工具还原混淆堆栈示例。
# 用法：./retrace_example.sh [mapping.txt] [obfuscated_trace.txt]

set -euo pipefail

MAPPING="${1:-app/build/outputs/mapping/release/mapping.txt}"
TRACE="${2:-crash_trace_obfuscated.txt}"
OUT="retraced_trace.txt"

RETRACE_BIN="$ANDROID_HOME/cmdline-tools/latest/bin/retrace"

if [ ! -f "$RETRACE_BIN" ]; then
  echo "错误：未找到 retrace 工具，路径：$RETRACE_BIN"
  echo "请通过 Android Studio 的 SDK Manager 安装 cmdline-tools。"
  exit 1
fi

echo "正在使用 mapping 文件 $MAPPING 还原堆栈 $TRACE -> $OUT"
"$RETRACE_BIN" "$MAPPING" "$TRACE" > "$OUT"
echo "还原完成，请查看 $OUT"
