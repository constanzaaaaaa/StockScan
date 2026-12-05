#!/usr/bin/env python3
"""Lee JaCoCo XML y exige 80% de líneas de las capas lógicas de StockScan."""
import argparse
import pathlib
import sys
import xml.etree.ElementTree as ET

PAQUETES = ("model", "viewmodel", "repository", "remote")
PREFIJO = "com/example/stockscan/"

def leer(ruta):
    raiz = ET.parse(ruta).getroot()
    if raiz.tag != "report":
        return None
    por_capa = {}
    for paquete in raiz.findall("package"):
        nombre = paquete.get("name", "")
        for capa in PAQUETES:
            prefijo = PREFIJO + capa
            if nombre != prefijo and not nombre.startswith(prefijo + "/"):
                continue
            lineas = paquete.find("counter[@type='LINE']")
            if lineas is None:
                continue
            cubiertas, total = por_capa.get(capa, (0, 0))
            cub = int(lineas.get("covered", "0"))
            faltan = int(lineas.get("missed", "0"))
            por_capa[capa] = (cubiertas + cub, total + cub + faltan)
    return por_capa if all(capa in por_capa and por_capa[capa][1] > 0 for capa in PAQUETES) else None

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("ruta", type=pathlib.Path, help="XML JaCoCo o carpeta que contiene el informe")
    args = parser.parse_args()
    archivos = [args.ruta] if args.ruta.is_file() else sorted(args.ruta.rglob("*.xml"))
    candidatos = []
    for ruta in archivos:
        try:
            datos = leer(ruta)
        except (ET.ParseError, OSError, ValueError):
            continue
        if datos:
            candidatos.append((ruta, datos))
    if len(candidatos) != 1:
        print("Se requiere exactamente un XML JaCoCo con las cuatro capas; indique el archivo explícito.", file=sys.stderr)
        for ruta, _ in candidatos:
            print(ruta, file=sys.stderr)
        return 2
    ruta, datos = candidatos[0]
    print(f"Informe: {ruta}")
    for capa in PAQUETES:
        cub, total = datos[capa]
        print(f"{capa}: {cub}/{total} ({100*cub/total:.2f}%)")
    cub = sum(v[0] for v in datos.values())
    total = sum(v[1] for v in datos.values())
    print(f"Lógica total: {cub}/{total} ({100*cub/total:.2f}%)")
    if cub * 100 < total * 80:
        print("No cumple el mínimo de 80%.", file=sys.stderr)
        return 1
    print("Cumple el mínimo de 80% en las cuatro capas declaradas.")
    return 0

if __name__ == "__main__":
    sys.exit(main())
