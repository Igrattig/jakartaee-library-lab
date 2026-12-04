#!/usr/bin/env bash
# Собирает публичный вариант WAR из исходников ../lab в build/library.war:
#   - Jakarta Faces в режиме Production (посетители не видят отладочных страниц со стектрейсами);
#   - свои страницы ошибок: 404, «страница устарела», прочие ошибки.
# Сам проект лабораторной (с режимом Development для локальной работы) не меняется.
set -euo pipefail
cd "$(dirname "$0")"

LAB=../lab
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

cp -r "$LAB/pom.xml" "$LAB/mvnw" "$LAB/.mvn" "$LAB/src" "$TMP/"
cp public-overlay/*.html "$TMP/src/main/webapp/"

python3 - "$TMP/src/main/webapp/WEB-INF/web.xml" public-overlay/error-pages.xml <<'PY'
import sys
web_xml, fragment = sys.argv[1], open(sys.argv[2], encoding="utf-8").read()
s = open(web_xml, encoding="utf-8").read()
dev = "<param-value>Development</param-value>"
assert s.count(dev) == 1 and s.count("</web-app>") == 1, "web.xml изменился — проверьте build-war.sh"
s = s.replace(dev, "<param-value>Production</param-value>").replace("</web-app>", fragment + "</web-app>")
open(web_xml, "w", encoding="utf-8").write(s)
PY

(cd "$TMP" && ./mvnw -q -B clean package)
mkdir -p build
cp "$TMP/target/library.war" build/library.war
echo "build/library.war готов"
