package com.training.trackplanner.data

internal enum class AiPlanCalendarKind { Existing, Added, Removed, Changed, MovedOut, MovedIn }

internal data class AiPlanCalendarItem(
    val row: AiPlanRow,
    val kind: AiPlanCalendarKind,
    val change: AiPlanChange? = null
)

internal fun AiPlanPreview.calendarComparison(): Map<String, List<AiPlanCalendarItem>> {
    val changesByResultId = changes.mapNotNull { change ->
        change.after?.let { it.entry.id to change }
    }.toMap()
    val visible = rows.filter { data.window.allows(it.entry.date) }.map { row ->
        val change = changesByResultId[row.entry.id]
        val before = change?.before
        val kind = when {
            change == null -> AiPlanCalendarKind.Existing
            before == null -> AiPlanCalendarKind.Added
            before.entry.date != row.entry.date -> AiPlanCalendarKind.MovedIn
            else -> AiPlanCalendarKind.Changed
        }
        AiPlanCalendarItem(row, kind, change)
    }
    val fromEarlierPlan = changes.mapNotNull { change ->
        val before = change.before ?: return@mapNotNull null
        if (!data.window.allows(before.entry.date)) return@mapNotNull null
        val kind = when {
            change.after == null -> AiPlanCalendarKind.Removed
            change.after.entry.date != before.entry.date -> AiPlanCalendarKind.MovedOut
            else -> return@mapNotNull null
        }
        AiPlanCalendarItem(before, kind, change)
    }
    return (visible + fromEarlierPlan).groupBy { it.row.entry.date }.toSortedMap().mapValues { (_, items) ->
        val byId = items.associateBy { it.row.entry.id }
        val entries = items.map { WorkoutEntryWithSets(it.row.entry, it.row.sets) }
        RecordEntryOrdering.ordered(entries).map { byId.getValue(it.entry.id) }
    }
}
