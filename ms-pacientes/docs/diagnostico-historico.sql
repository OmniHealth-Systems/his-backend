-- Diagnóstico para la estructura histórica de ms-pacientes. Requiere MySQL 8 y SELECT.
-- Ejecutar en una réplica o copia autorizada sin devolver datos identificativos.
START TRANSACTION WITH CONSISTENT SNAPSHOT, READ ONLY;

SELECT CAST(estado_civil AS CHAR) AS valor_historico, COUNT(*) AS pacientes
FROM paciente
GROUP BY CAST(estado_civil AS CHAR)
ORDER BY valor_historico;

SELECT COUNT(*) AS pacientes_sin_seguro
FROM paciente AS p
LEFT JOIN seguro_medico AS s ON s.id = p.id_seguro_medico
WHERE s.id IS NULL;

SELECT COUNT(*) AS pacientes_sin_direccion
FROM paciente AS p
LEFT JOIN direccion AS d ON d.id = p.id_direccion
WHERE d.id IS NULL;

-- La unicidad del catálogo nuevo impide una copia directa cuando coinciden nombres.
SELECT COUNT(*) AS grupos_con_nombre_repetido
FROM (
    SELECT nombre COLLATE utf8mb4_0900_ai_ci
    FROM (
        SELECT CONVERT(nombre USING utf8mb4) AS nombre
        FROM seguro_medico
    ) AS nombres
    GROUP BY nombre COLLATE utf8mb4_0900_ai_ci
    HAVING COUNT(*) > 1
) AS repetidos;

SELECT COUNT(*) AS seguros,
       COUNT(NULLIF(TRIM(descripcion), '')) AS con_descripcion,
       COUNT(NULLIF(TRIM(cobertura), '')) AS con_cobertura
FROM seguro_medico;

COMMIT;
