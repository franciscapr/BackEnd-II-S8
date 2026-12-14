#!/usr/bin/env bash
# Ejecutar desde la raíz de BackEnd-II-S8 después de copiar los archivos Java.
set -euo pipefail
file='src/test/java/com/petsalud/backendpetsalud/controller/VentaControllerTest.java'
if [[ ! -f "$file" ]]; then echo "No existe $file"; exit 1; fi
sed -i 's/@Import(SecurityConfig.class)/@Import({SecurityConfig.class, com.petsalud.backendpetsalud.assembler.VentaModelAssembler.class})/g; s/\$\.length()/\$._embedded.ventas.length()/g; s/\$\[\([0-9][0-9]*\)\]/\$._embedded.ventas[\1]/g' "$file"
echo 'Pruebas originales de ventas adaptadas a HAL.'
