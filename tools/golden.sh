#!/usr/bin/env bash
# Writes common/src/test/resources/golden.txt.gz from upstream Cubism on Minecraft 26.3.
# Usage: tools/golden.sh <upstream checkout at e76eeb9> <classpath with Minecraft 26.3 and its libraries>
# Needs Java 25 as JAVA25_HOME.
set -euo pipefail
upstream=$1
classpath=$2
here=$(cd "$(dirname "$0")/.." && pwd)
out=$(mktemp -d)
cat > "$out/WriteGolden.java" <<'J'
import java.io.*;
import java.util.zip.GZIPOutputStream;

public class WriteGolden {
	public static void main(String[] args) throws IOException {
		net.minecraft.SharedConstants.tryDetectVersion();
		net.minecraft.server.Bootstrap.bootStrap();
		try (var out = new PrintStream(new GZIPOutputStream(new FileOutputStream(args[0])), false, "UTF-8")) {
			for (String line : dev.cubism.cube.GoldenValues.generate()) {
				out.print(line + "\n");
			}
		}
	}
}
J
"$JAVA25_HOME/bin/javac" -proc:none -nowarn -d "$out/classes" -cp "$classpath" \
	-sourcepath "$upstream/common/src/main/java:$upstream/common/src/client/java" \
	"$here/common/src/test/java/dev/cubism/cube/GoldenValues.java" "$out/WriteGolden.java"
"$JAVA25_HOME/bin/java" -cp "$out/classes:$classpath" WriteGolden "$here/common/src/test/resources/golden.txt.gz"
rm -rf "$out"
