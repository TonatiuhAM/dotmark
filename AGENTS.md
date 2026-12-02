# AGENTS.md

Las reglas para agentes de este repositorio (incluido OpenCode) están en [`CLAUDE.md`](CLAUDE.md). Léelo completo y síguelo antes de hacer cualquier cambio.

Resumen mínimo (en caso de duda, manda `CLAUDE.md`):
- La fuente de verdad son los specs en [`.spec/`](.spec/README.md); `dotmark-idea-spec.md` es solo referencia histórica.
- Leer `.spec/README.md`, `00-overview.md`, `01-design.md` y el spec de la sección antes de tocarla.
- Sin spec no hay código: crear el spec desde `.spec/_template.md` y pedir aprobación.
- Si algo contradice un spec, detenerse y preguntar.
- Al terminar, actualizar el estado del spec, los criterios cumplidos y `decisions.md`.
- Nunca inventar requisitos.
