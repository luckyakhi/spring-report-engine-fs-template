# Spring Report Engine (Filesystem Template)

This reference project renders Excel reports using **JXLS + Apache POI**.
- YAML report configs are stored in **H2** (via JPA).
- **XLSX templates** are loaded from the filesystem using `template.path`.
- The test creates a real XLSX template file with JXLS directives and runs an end-to-end render.
