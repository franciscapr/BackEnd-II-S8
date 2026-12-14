#!/usr/bin/env bash
# Ejecutar desde la raíz de BackEnd-II-S8 después de copiar los archivos Java.
set -euo pipefail
file='src/test/java/com/petsalud/backendpetsalud/controller/MascotaControllerTest.java'
if [[ ! -f "$file" ]]; then echo "No existe $file"; exit 1; fi
sed -i 's/@Import(SecurityConfig.class)/@Import({SecurityConfig.class, com.petsalud.backendpetsalud.assembler.MascotaModelAssembler.class})/g; s/\$\.length()/\$._embedded.mascotas.length()/g; s/\$\[0\]/\$._embedded.mascotas[0]/g' "$file"
echo 'Pruebas originales de mascotas adaptadas a HAL.'
