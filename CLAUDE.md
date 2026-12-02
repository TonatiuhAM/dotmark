# CLAUDE.md — Reglas permanentes para agentes en dotmark

Estas reglas aplican a cualquier agente (Claude Code, OpenCode u otro) que trabaje en este repositorio. `AGENTS.md` remite a este archivo.

## Fuente de verdad
- Los specs en [`.spec/`](.spec/README.md) son la **única fuente de verdad** del proyecto.

## Reglas
1. **Leer antes de tocar.** Antes de implementar o modificar cualquier sección, leer en este orden:
   1. `.spec/README.md`
   2. `.spec/00-overview.md`
   3. `.spec/01-design.md`
   4. El spec de la sección que se va a tocar (y los specs que enlaza en "Datos y dependencias").
2. **Sin spec no hay código.** Si la sección no tiene spec, crearlo primero a partir de `.spec/_template.md`, dejarlo en estado **Borrador** y **pedir aprobación al usuario** antes de escribir código.
3. **Contradicciones: detenerse y preguntar.** Si un cambio pedido contradice un spec, o el spec es ambiguo para lo que hay que implementar, detenerse y preguntar al usuario. No improvisar ni elegir "lo más razonable" por cuenta propia.
4. **Preguntas abiertas bloquean.** Si lo que se va a implementar depende de un punto listado en "Preguntas abiertas" de un spec, preguntar antes de implementarlo.
5. **Actualizar el spec al terminar.** Al terminar una implementación:
   - Cambiar el **Estado** del spec (Borrador → Aprobado → Implementado) y la fecha de última actualización.
   - Marcar los criterios de aceptación cumplidos (`- [x]`).
   - Registrar cualquier decisión nueva en `.spec/decisions.md`.
   - Mover las preguntas abiertas resueltas a su sección correspondiente del spec.
6. **Nunca inventar requisitos.** Nada de funciones, pantallas, opciones o comportamientos que no estén en los specs. Si algo parece necesario y no está, proponerlo como pregunta abierta.

## Recordatorios específicos del proyecto
- La integridad del archivo markdown del usuario es crítica: ver [`.spec/03-markdown-format.md`](.spec/03-markdown-format.md) y [`.spec/04-file-sync.md`](.spec/04-file-sync.md). Ningún cambio puede alterar líneas que no sean las de la acción.
- El orden de desarrollo está en [`.spec/roadmap.md`](.spec/roadmap.md).
