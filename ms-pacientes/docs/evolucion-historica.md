# Evolución del esquema histórico de Pacientes

Ejecuta el diagnóstico en una copia MySQL 8 con la estructura histórica del servicio y aislamiento REPEATABLE READ. Solo devuelve conteos y valores del catálogo de estado civil. Las referencias incompletas y los nombres duplicados de seguros requieren inspección en la copia autorizada.

El catálogo histórico guarda tipo, descripción y cobertura. La entidad actual de aseguradora guarda teléfono y correo. Para migrar, conservar el catálogo histórico y aprobar primero el mapa de identificadores y el tratamiento de cada relación. Validar el destino con totales y referencias antes de decidir el cambio de base. Resolver explícitamente `CONCUBINATO` y el valor de viudez que la versión actual enumera como `VIUDo`.

La reversión de una futura migración consiste en conservar la copia anterior y volver a la conexión y versión previas antes de admitir escrituras en el nuevo destino. El diagnóstico se ejecuta sin cambios de datos y no requiere reversión.
