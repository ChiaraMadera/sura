# Sura

Aplicación web local que genera automáticamente la descripción técnica de parcelas a partir de su plano de AutoCAD (DWG o DXF), lista para copiar o descargar en Word.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen)
![Versión](https://img.shields.io/badge/versión-v1.0.0-brightgreen)
[![Licencia: MIT](https://img.shields.io/badge/licencia-MIT-blue)](LICENSE)

![Interfaz de Sura mostrando una parcela detectada, el cuadro de lados y la descripción generada](docs/imagenes/sura-interfaz.png)

## Qué hace

En agrimensura, cada plano de una parcela se acompaña de una descripción que la recorre vértice por vértice (rumbo, ángulo, medida, lindero y superficie total), redactada normalmente a mano. Sura automatiza ese proceso:

- Lee planos de AutoCAD en formato **DWG** o **DXF**.
- Detecta uno o **varios lotes** en el mismo plano, sus vértices y los **linderos compartidos entre lotes vecinos** (`"Lote X del mismo plano"`).
- Calcula medidas, ángulos interiores (en grados, minutos y segundos o redondeados a grados y minutos), rumbos y superficie.
- **Valida automáticamente** el cierre angular, la superficie declarada, posibles auto-intersecciones y las cotas (medidas y ángulos) escritas en el plano.
- Soporta encabezados **rurales y urbanos** (con Municipalidad o Comuna y Manzana Oficial opcionales) y permite ajustar la **plantilla de redacción** vía `application.properties` sin tocar código.
- Exporta uno o varios lotes en un mismo **Word (`.docx`)** con el formato de la oficina.
- Funciona **sin conexión a internet**; los planos no se almacenan.

## Uso en la oficina (Windows)

Se instala sin permisos de administrador y sin instalar Java aparte ([ADR-0009](docs/adr/0009-paquete-zip-con-java-firmado.md)).

1. Descargar `SURA-<versión>.zip` desde [Releases](https://github.com/ChiaraMadera/sura/releases).
2. Clic derecho en el `.zip` → *Extraer todo*.
3. Ejecutar **`Instalar SURA.cmd`** (instala en `%LOCALAPPDATA%\SURA` y crea los accesos directos en el escritorio y el menú Inicio).
4. *(Opcional, solo para DWG)* Instalar [ODA File Converter](https://www.opendesign.com/guestfiles/oda_file_converter) (gratuito). Sin él, Sura lee planos DXF.
5. Abrir **SURA** desde el acceso directo: se inicia en segundo plano y abre la aplicación en el navegador.

- **Actualizar:** repetir la instalación con el `.zip` de la nueva versión.
- **Desinstalar:** ejecutar `Desinstalar SURA.cmd`.
- **Logs:** `C:\Users\<usuario>\.descriptor-parcelas\sura.log`.

## Desarrollo local

### Requisitos previos

- Java 21 o superior y Git.
- *(Opcional, para DWG)* [ODA File Converter](https://www.opendesign.com/guestfiles/oda_file_converter).

### Arranque rápido

```bash
git clone https://github.com/ChiaraMadera/sura.git
cd sura
./mvnw spring-boot:run
```

Abrir [http://localhost:8080](http://localhost:8080), subir un plano DWG o DXF, revisar los datos detectados y exportar la descripción.

### Planos DWG

La conversión DWG → DXF usa ODA File Converter ([ADR-0007](docs/adr/0007-dwg-con-oda-file-converter.md)). El sistema lo detecta automáticamente en `C:\Program Files\ODA\ODAFileConverter <versión>\` (Windows) o `/usr/bin/ODAFileConverter` (Linux).

Si está en otra ruta o en Linux sin entorno gráfico (también configurable vía `descriptor.oda.ejecutable` y `descriptor.oda.prefijo` en `application.properties`):

```bash
DESCRIPTOR_ODA_EJECUTABLE=/ruta/al/ODAFileConverter DESCRIPTOR_ODA_PREFIJO="xvfb-run -a" ./mvnw spring-boot:run
```

### Tests y calidad

```bash
./mvnw test            # Tests unitarios e integración (ODA real solo si está instalado)
./mvnw verify          # Tests + ArchUnit + cobertura JaCoCo (mín. 80%) + chequeo de formato
./mvnw spotless:apply  # Formatea el código con palantir-java-format
```

En Linux sin pantalla, para correr el test con ODA real: `ODA_PREFIJO="xvfb-run -a" ./mvnw test`.

## Arquitectura y documentación

- **Stack:** Java 21, Spring Boot 4.2, Apache POI, HTML/CSS/JS, JUnit 5, AssertJ, MockMvc, ArchUnit y Maven ([justificación](docs/05-stack-tecnologico.md)).
- **Documentación completa:** [`docs/`](docs/README.md) (visión, requerimientos, historias de usuario, arquitectura, reglas de negocio, ADRs, convenciones y plan de pruebas).

```text
sura/
├── docs/                   Documentación y ADRs
├── instalador/             Scripts y recursos del paquete para Windows
├── src/
│   ├── main/
│   │   ├── java/           Arquitectura hexagonal (dominio, aplicacion, infraestructura)
│   │   └── resources/      Configuración y frontend
│   └── test/               Tests y planos de ejemplo
├── pom.xml
├── LICENSE
└── README.md
```

## Roadmap

- [x] **Demo:** lectura de DXF, generación de la descripción y exportación a Word
- [x] **Planos DWG:** conversión automática vía ODA File Converter
- [x] **v1:** validaciones automáticas, planos con varios lotes, plantilla configurable e instalador para Windows
- [ ] **v2:** verificación de descripciones existentes

Detalle completo en [docs/09-roadmap.md](docs/09-roadmap.md).

## Licencia

Distribuido bajo licencia [MIT](LICENSE).

## Autora

**Chiara Madera**
