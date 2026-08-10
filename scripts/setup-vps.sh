#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
server_dir="$project_root/server"
plugins_dir="$server_dir/plugins"
templates_dir="$project_root/config-templates/plugins"

paper_url='https://fill-data.papermc.io/v1/objects/3ec81e3ea50cc6090b94aab024491846a202702e8a874308a5d7510f6b3aa012/paper-26.2-111.jar'
paper_sha='3ec81e3ea50cc6090b94aab024491846a202702e8a874308a5d7510f6b3aa012'
luckperms_url='https://download.luckperms.net/1658/bukkit/loader/LuckPerms-Bukkit-5.5.71.jar'
luckperms_sha='49cecb66fa1fd22a133039a490e9c1e5095a238e7cd66eb9d2a16fe6c897550d'
essentials_url='https://github.com/EssentialsX/Essentials/releases/download/2.22.0/EssentialsX-2.22.0.jar'
essentials_sha='bda4685105977fca2e209820a9f0ad24275bd103390a03236f38e59bfdac58e6'
spawn_url='https://github.com/EssentialsX/Essentials/releases/download/2.22.0/EssentialsXSpawn-2.22.0.jar'
spawn_sha='dd5377c4c921b9b67814209f4f6646ffbb959729003e721ec5e63c47c7c010b8'

for command in curl sha256sum java; do
  command -v "$command" >/dev/null 2>&1 || {
    echo "Falta el comando requerido: $command" >&2
    exit 1
  }
done

java_major="$(java -version 2>&1 | sed -n '1s/.*version "\([0-9]*\).*/\1/p')"
if [[ "$java_major" != '25' ]]; then
  echo "Olympus requiere Java 25; se detectó Java ${java_major:-desconocido}." >&2
  exit 1
fi

mkdir -p "$plugins_dir"

download_verified() {
  local url="$1" target="$2" expected="$3" temporary="${2}.download"
  if [[ -f "$target" ]] && echo "$expected  $target" | sha256sum --check --status; then
    echo "Verificado: ${target#$project_root/}"
    return
  fi
  echo "Descargando: ${target#$project_root/}"
  curl --fail --location --retry 3 --user-agent 'Olympus-Prison/0.1 (https://github.com/zGam3rPros/Olympus)' \
    --output "$temporary" "$url"
  echo "$expected  $temporary" | sha256sum --check --status || {
    rm -f -- "$temporary"
    echo "SHA-256 inválido para $target" >&2
    exit 1
  }
  mv -- "$temporary" "$target"
}

download_verified "$paper_url" "$server_dir/paper.jar" "$paper_sha"
download_verified "$luckperms_url" "$plugins_dir/LuckPerms-Bukkit.jar" "$luckperms_sha"
download_verified "$essentials_url" "$plugins_dir/EssentialsX-2.22.0.jar" "$essentials_sha"
download_verified "$spawn_url" "$plugins_dir/EssentialsXSpawn-2.22.0.jar" "$spawn_sha"

echo 'Compilando PrisonCore...'
"$project_root/gradlew" --project-dir "$project_root" test shadowJar
cp -- "$project_root/prisoncore/build/libs/PrisonCore-0.1.0-SNAPSHOT.jar" \
  "$plugins_dir/PrisonCore.jar"

install -D -m 0644 "$templates_dir/Essentials/config.yml" \
  "$plugins_dir/Essentials/config.yml"
install -D -m 0644 "$templates_dir/Essentials/messages/messages_es.properties" \
  "$plugins_dir/Essentials/messages/messages_es.properties"
install -D -m 0644 "$templates_dir/LuckPerms/config.yml" \
  "$plugins_dir/LuckPerms/config.yml"

echo
echo 'Dependencias y configuraciones Olympus instaladas correctamente.'
echo 'Siguientes pasos:'
echo '  1. Crea .env con OLYMPUS_DB_PASSWORD.'
echo '  2. Ejecuta: docker compose up -d'
echo '  3. Lee la EULA y crea server/eula.txt personalmente con eula=true.'
echo '  4. Inicia Paper desde server/ usando Java 25.'
