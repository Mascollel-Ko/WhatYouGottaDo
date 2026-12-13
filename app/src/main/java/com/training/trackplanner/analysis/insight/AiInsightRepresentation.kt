package com.training.trackplanner.analysis.insight

import com.google.gson.JsonObject

private val groupColumns = listOf("unit", "interpretation", "aggregationMethod", "dataSource",
    "limitations", "protocolVersion", "evidenceType", "definition")

internal fun insightMetricDictionary(metrics: List<Pair<String, InsightMetric>>): JsonObject {
    val groups = metrics.groupBy { (_, metric) -> metric.sharedDefinition() }
    val definitions = JsonObject()
    val shared = groups.entries.mapIndexed { index, (descriptor, members) ->
        val commonDefinition = members.map { it.second.definition }.distinct().singleOrNull()
        for ((id, metric) in members) {
            definitions.add(id, insightObject(
                "name" to metric.name,
                "definition" to metric.definition.takeUnless { it == commonDefinition },
                "uses" to index
            ))
        }
        groupColumns.map { column -> if (column == "definition") commonDefinition else descriptor.get(column)?.asString }
    }
    return insightObject("groupColumns" to groupColumns, "groups" to shared, "metrics" to definitions)
}
