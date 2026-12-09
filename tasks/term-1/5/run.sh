#!/bin/sh
set -eu

# Пример из каталога лабораторной: ./run.sh "IMDB Dataset.csv" 10
lab=$(cd "$(dirname "$0")" && pwd)
cache="${XDG_CACHE_HOME:-$HOME/Library/Caches}/Java/term-1-5"
mkdir -p "$cache"

download() {
    file="$cache/${1##*/}"
    if [ ! -f "$file" ]; then
        curl -fL --retry 2 "https://repo.maven.apache.org/maven2/$1" -o "$file.part"
        mv "$file.part" "$file"
    fi
}

core=edu/stanford/nlp/stanford-corenlp/4.5.8/stanford-corenlp-4.5.8
download "$core.jar"
download "$core-models.jar"
download org/apache/commons/commons-csv/1.10.0/commons-csv-1.10.0.jar
for module in core ddense simple; do
    download "org/ejml/ejml-$module/0.39/ejml-$module-0.39.jar"
done

classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
javac -cp "$cache/*" -d "$classes" "$lab/app/src/main/java/org/example/SentimentAnalysis.java"
java -Xmx3g -cp "$classes:$cache/*" org.example.SentimentAnalysis "$@"
