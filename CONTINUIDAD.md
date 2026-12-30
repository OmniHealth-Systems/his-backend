# Continuidad · HIS UPeU · backend

**Corte documental:** 28 de diciembre de 2026. **Estado general:** Desarrollo avanzado.

Microservicios Spring Boot, Maven, MySQL y Kafka para flujos hospitalarios.

## Punto de partida

- **Carpeta principal.** `main` en `8f80b50`. Workflow `.github/workflows/docker-build.yml` preparado en el índice. El informe de Fase V registra el stash histórico `71082d3`.
- **Base con el avance citado.** `codex-worktrees/his-backend` → `codex/his-backend-28d` en `cfbc77a`.
- Las referencias Git son las observadas localmente al preparar esta entrega. Las pruebas corresponden al commit y al ambiente indicados en los informes.

## Estado por frente

| Estado | Frente | Trabajo realizado y evidencia |
| --- | --- | --- |
| Completado en QA | Citas y Laboratorio | `af9d38d` prepara migraciones optativas, `85015ed` verifica dependencias para reservar y `ba0cde7` serializa cambios por orden. Laboratorio registró 6/6 con MySQL, incluidos estados terminales. |
| Completado en QA | Farmacia y Logística | `d012eac` valida medicamento activo y stock suficiente (9 pruebas). `621d5ab` y `cfbc77a` serializan movimientos y respetan umbral y reposición (11/11, 3 con MySQL). |
| En validación | Eventos post-commit y errores Kafka | `3442c62` emite después de confirmar. `3cc9ae7` registra fallos del broker sin contenido clínico (2 pruebas). El outbox tiene prototipo, aún pendiente de integración. |
| Bloqueado | SOL-01 y SOL-03 | Hace falta aprobar identidad y ámbito asistencial, el puente UUID/Long, edición/baja/reactivación de médicos y manejo de citas futuras. El prototipo de agenda está fuera del candidato. |

## Roadmap para retomar

1. **P0.** Cerrar decisión clínica con la matriz SOL-01 y el diseño SOL-03. Revisar institución, sede, relación asistencial, permisos, citas futuras, trazabilidad e identidad clínica.
2. **P0.** Ensayar migraciones optativas y referencias históricas de Pacientes en una base desechable. Llevar agenda y outbox a ramas de prueba y verificar idempotencia, reintento y recuperación.
3. **P0.** Probar el contrato Farmacia→Logística con sedes, disponibilidad insuficiente, concurrencia y rollback; repetir Laboratorio y Consultas.
4. **P1.** Ampliar Facturación, Documentos, gateway y dependencias (HIS-B08 a HIS-B14). Coordinar el contrato con frontend antes de activar flujos clínicos.

## Verificación y referencias

Consultar `codex-worktrees/evidence/his/fase-iv/CONTRATOS_Y_DECISIONES.md`, `evidence/his/fase-v/` y `mysql-validation/run-his-fase-v-stock.ps1` dentro de `codex-worktrees/`. Ejecutar Maven por microservicio. Ver el [frontend](../FRONTEND-Software-de-Gesti-n-Hospitalaria-HIS/CONTINUIDAD.md).

- [Dossier de entrega del 27 de diciembre](../../../AcostaDev-Auditoria/2026-12-23/ACOSTADEV_HANDOVER_2026-12-27/01_HIS_UPEU.md)
- [Fase V de Codex](../../codex-worktrees/RESULTADO_CODEX_FASE_V_DESARROLLO_FUNCIONAL_28D.md) · [Backlog con criterios de aceptación](../../codex-worktrees/CODEX_BACKLOG_VIVO.md) · [Índice de continuidad](../../CONTINUIDAD_PROYECTOS.md)

**Escala.** No iniciado = trabajo pendiente sin implementación registrada. En inicio = análisis, diseño o prototipo. En desarrollo = implementación parcial. Desarrollo avanzado = funciones principales implementadas con pruebas focalizadas. En validación / candidato de entrega = revisión identificada con evidencia y aceptación pendiente. Completado = alcance descrito con criterio de cierre aprobado. Bloqueado señala una dependencia concreta.
