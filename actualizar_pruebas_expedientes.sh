#!/usr/bin/env bash
# Ejecutar desde la raíz del proyecto, luego de incorporar los archivos Java.
set -euo pipefail
base='src/test/java/com/petsalud/backendpetsalud'
files=("$base/controller/ExpedienteMedicoControllerTest.java" "$base/security/SecurityConfigTest.java")
for file in "${files[@]}"; do
    if [[ ! -f "$file" ]]; then echo "No existe $file"; exit 1; fi
done
for file in "${files[@]}"; do
    sed -i 's/@Import(SecurityConfig.class)/@Import({SecurityConfig.class, com.petsalud.backendpetsalud.assembler.ExpedienteMedicoModelAssembler.class})/g' "$file"
done
sed -i 's/\$\.length()/\$._embedded.expedientes.length()/g; s/\$\[0\]/\$._embedded.expedientes[0]/g' "${files[0]}"
echo 'Pruebas de expedientes y seguridad adaptadas a HAL.'
