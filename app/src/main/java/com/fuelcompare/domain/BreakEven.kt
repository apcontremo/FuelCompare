package com.fuelcompare.domain

import kotlin.math.abs

/**
 * Recta de coste total de una opción: `coste = precioPorLitro × litros + costeFijo`.
 * El coste fijo incluye el desplazamiento ida y vuelta hasta la estación.
 */
data class CostLine(
    val id: String,
    val pricePerLiter: Double,
    val fixedCost: Double
)

/** Tramo de litros `[start, end)` en el que una opción es la más barata. */
data class CheapestRange(
    val id: String,
    val start: Double,
    val end: Double?
)

/**
 * Calcula a partir de cuántos litros cambia la opción más barata.
 *
 * Cada opción es una recta de coste total; la más barata para un número de
 * litros es la de menor valor. La frontera entre dos opciones es el punto de
 * equilibrio, y el conjunto de tramos forma la envolvente inferior de las
 * rectas.
 */
object BreakEven {

    private const val EPSILON = 1e-9

    /**
     * Dos opciones con el mismo precio y un coste fijo casi idéntico (por
     * ejemplo, dos surtidores de la misma estación o gasolineras enfrentadas)
     * están empatadas: todas deben mostrar el mismo aviso.
     */
    private const val FIXED_COST_TOLERANCE = 0.05

    /**
     * Devuelve el tramo de litros en el que cada opción es la más barata.
     * Las opciones que nunca ganan no aparecen en el mapa.
     */
    fun cheapestRanges(lines: List<CostLine>): Map<String, CheapestRange> {
        val valid = lines.filter { it.pricePerLiter >= 0.0 && it.fixedCost >= 0.0 }
        if (valid.isEmpty()) return emptyMap()

        // Ordenadas de mayor a menor precio y, a igual precio, de menor a mayor
        // coste fijo: la primera de cada precio es la representativa del grupo.
        val sorted = valid.sortedWith(
            compareByDescending<CostLine> { it.pricePerLiter }.thenBy { it.fixedCost }
        )

        data class PriceGroup(val price: Double, val fixedCost: Double, val ids: List<String>)

        val groups = ArrayList<PriceGroup>(sorted.size)
        for (line in sorted) {
            val last = groups.lastOrNull()
            if (last != null && abs(last.price - line.pricePerLiter) <= EPSILON) {
                // Mismo precio: solo se añade si su coste fijo es prácticamente
                // igual al mejor del grupo (si no, la opción queda dominada).
                if (line.fixedCost - last.fixedCost <= FIXED_COST_TOLERANCE) {
                    groups[groups.lastIndex] = last.copy(ids = last.ids + line.id)
                }
            } else {
                groups += PriceGroup(line.pricePerLiter, line.fixedCost, listOf(line.id))
            }
        }

        data class HullEntry(val group: PriceGroup, val start: Double)

        val hull = ArrayList<HullEntry>(groups.size)
        for (group in groups) {
            var start = 0.0
            while (hull.isNotEmpty()) {
                val previous = hull.last()
                // Ordenadas de mayor a menor precio: la nueva recta (más barata
                // por litro) solo puede ganar a partir del cruce.
                val slopeDelta = previous.group.price - group.price
                if (slopeDelta <= EPSILON) break
                val crossing = (group.fixedCost - previous.group.fixedCost) / slopeDelta
                if (crossing <= previous.start + EPSILON) {
                    hull.removeAt(hull.lastIndex)
                } else {
                    start = crossing
                    break
                }
            }
            if (hull.isEmpty()) start = 0.0
            hull += HullEntry(group, start)
        }

        val result = HashMap<String, CheapestRange>(sorted.size)
        for ((index, entry) in hull.withIndex()) {
            val end = hull.getOrNull(index + 1)?.start
            val start = entry.start.coerceAtLeast(0.0)
            // Todas las opciones empatadas comparten el mismo tramo.
            for (id in entry.group.ids) {
                result[id] = CheapestRange(id = id, start = start, end = end)
            }
        }
        return result
    }
}
