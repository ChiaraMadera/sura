# 09 — Roadmap

Forma de trabajo acordada con la oficina: entregar una demo básica, que la revisen, y sumar funcionalidades según lo que pidan.

| Fase | Objetivo | Historias | Diseño | Entregable | Estado |
|------|----------|-----------|--------|-----------|--------|
| 0 | Relevamiento y documentación | — | — | Esta carpeta `docs/` | En curso |
| 1 | Modelo y cálculos | HU-04 (parcial) | [01](diseno/01-modelo-dominio.md), [02](diseno/02-calculos-geometricos.md) | Tests unitarios en verde | Hecho |
| 2 | Lectura de DXF | HU-01, HU-02, HU-03 | [03](diseno/03-lectura-dxf.md) | Parcela detectada desde los fixtures | Hecho |
| 3 | Generación y Word | HU-07, HU-08 | [04](diseno/04-generador-descripcion.md), [05](diseno/05-exportacion-docx.md) | Texto y .docx | Hecho |
| 4 | API y pantalla | HU-04, HU-05, HU-06 | [06](diseno/06-api.md), [07](diseno/07-interfaz.md) | **Demo** para la oficina | Hecho |
| 5 | Ajustes por devolución de la oficina | según revisión | — | Demo revisada | En curso |
| 5a | Planos DWG | HU-01 | [03](diseno/03-lectura-dxf.md#planos-dwg), [ADR-0007](adr/0007-dwg-con-oda-file-converter.md) | Subir el DWG sin exportar a DXF | Hecho |
| 6 | Validaciones | HU-09 | [08](diseno/08-validaciones.md) | v1 | Hecho |
| 7 | Varios lotes | HU-10 | [09](diseno/09-varios-lotes.md) | v1 | Hecho |
| 8 | Instalador | HU-14 | [ADR-0008](adr/0008-instalador-con-jpackage.md), [ADR-0009](adr/0009-paquete-zip-con-java-firmado.md) | v1 instalada en la oficina | En curso |
| 9 | Verificación | HU-12 | por escribir | v2 | — |

## Preguntas abiertas para la oficina

- [ ] ¿El perímetro de la parcela va siempre en una capa de AutoCAD fija? (en los ejemplos varía)
- [ ] ¿Qué tolerancias aceptan para el cierre angular y la superficie?
- [ ] ¿Hay tipos de plano con otra redacción además de VEP, mensura y subdivisión?
- [ ] ¿Qué formato tiene el Word en el que entregan la descripción (fuente, márgenes, título)?
- [ ] En un ejemplo, un lado a 70° de azimut figura como "noroeste" (por la geometría sería noreste): ¿error de tipeo o hay otro criterio?

## Respondidas

- AutoCAD como programa de dibujo; pueden exportar a PDF y DXF.
- La PC de la oficina usa Windows y AutoCAD 2022 (guarda DWG en formato 2013).
- El PDF que genera la oficina no sirve para la descripción: no tiene texto y pierde precisión (ADR-0007).
- Usan rumbos combinados (noreste, noroeste, etc.).
- Vértices con letras si son pocos, con números si son muchos.
- No siempre empiezan por el mismo vértice.
- Les da igual si es web o instalado; no necesitan historial.
- Puede haber 2 o más lotes por plano (rara vez más de 3).
- En planos grandes, las medidas pueden estar en un detalle ampliado aparte.
