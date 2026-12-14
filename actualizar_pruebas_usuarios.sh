#!/usr/bin/env bash
# Ejecutar desde la raíz de BackEnd-II-S8 después de copiar los archivos Java.
set -euo pipefail
file='src/test/java/com/petsalud/backendpetsalud/controller/UsuarioControllerTest.java'
if [[ ! -f "$file" ]]; then echo "No existe $file"; exit 1; fi
sed -i 's/@Import(SecurityConfig.class)/@Import({SecurityConfig.class, com.petsalud.backendpetsalud.assembler.UsuarioModelAssembler.class})/g; s/\$\.length()/\$._embedded.usuarios.length()/g; s/\$\[\([0-9][0-9]*\)\]/\$._embedded.usuarios[\1]/g' "$file"
echo 'Pruebas originales de usuarios adaptadas a HAL.'
