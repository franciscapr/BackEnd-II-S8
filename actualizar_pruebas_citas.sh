#!/usr/bin/env bash
# Ejecutar desde la raíz de BackEnd-II-S8, después de copiar los archivos Java.
set -euo pipefail
base='src/test/java/com/petsalud/backendpetsalud/controller'
for file in "$base/CitaControllerTest.java" "$base/CitaAutorizacionTest.java"; do
    if [[ ! -f "$file" ]]; then echo "No existe $file"; exit 1; fi
done
for file in "$base/CitaControllerTest.java" "$base/CitaAutorizacionTest.java"; do
    sed -i 's/@Import(SecurityConfig.class)/@Import({SecurityConfig.class, com.petsalud.backendpetsalud.assembler.CitaModelAssembler.class})/g; s/\$\.length()/\$._embedded.citas.length()/g; s/\$\[0\]/\$._embedded.citas[0]/g' "$file"
done
echo 'Pruebas originales de citas adaptadas a HAL; se conservan sus escenarios y permisos.'
