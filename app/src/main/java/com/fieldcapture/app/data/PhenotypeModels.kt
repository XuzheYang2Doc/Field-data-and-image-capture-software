package com.fieldcapture.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class PhenotypeSpec(
    val id: String = UUID.randomUUID().toString(),
    val category: String = "",
    val name: String = "",
    val unit: String = "",
    val quickEntry: Boolean = true,
    val captureImage: Boolean = true,
    val options: String = ""
) {
    val isBlank: Boolean
        get() = category.isBlank() && name.isBlank() && unit.isBlank() && options.isBlank()

    fun displayLabel(): String {
        val parts = mutableListOf<String>()
        if (category.isNotBlank()) parts += category.trim()
        if (name.isNotBlank()) parts += name.trim()
        if (unit.isNotBlank()) parts += unit.trim()
        return if (parts.isEmpty()) "未命名表型" else parts.joinToString(" · ")
    }

    fun detailLabel(): String {
        val quick = if (quickEntry) "快评" else "普通"
        val photo = if (captureImage) "拍照" else "不拍照"
        return "$quick · $photo"
    }
}

fun normalizePhenotypeSpecs(specs: List<PhenotypeSpec>): List<PhenotypeSpec> {
    val cleaned = specs.mapNotNull { raw ->
        val category = raw.category.trim()
        val name = raw.name.trim()
        val unit = raw.unit.trim()
        val options = raw.options.trim().replace('，', ',').replace('；', ',')
        if (category.isBlank() && name.isBlank() && unit.isBlank() && options.isBlank()) {
            null
        } else {
            raw.copy(
                id = raw.id.ifBlank { UUID.randomUUID().toString() },
                category = category,
                name = name,
                unit = unit,
                options = options
            )
        }
    }
    return if (cleaned.isEmpty()) defaultPhenotypeSpecs() else cleaned
}

fun defaultPhenotypeSpecs(ratingFieldName: String = "病害等级", ratingOptions: String = "0,1,2,3,4,5"): List<PhenotypeSpec> {
    return listOf(
        PhenotypeSpec(
            category = "病害",
            name = ratingFieldName.ifBlank { "病害等级" },
            unit = "",
            quickEntry = true,
            captureImage = true,
            options = ratingOptions.ifBlank { "0,1,2,3,4,5" }
        )
    )
}

fun parsePhenotypeSpecs(raw: String): List<PhenotypeSpec> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                add(
                    PhenotypeSpec(
                        id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                        category = item.optString("category"),
                        name = item.optString("name"),
                        unit = item.optString("unit"),
                        quickEntry = item.optBoolean("quickEntry", true),
                        captureImage = item.optBoolean("captureImage", true),
                        options = item.optString("options")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

fun List<PhenotypeSpec>.toPhenotypeJson(): String {
    val array = JSONArray()
    forEach { spec ->
        array.put(
            JSONObject().apply {
                put("id", spec.id)
                put("category", spec.category)
                put("name", spec.name)
                put("unit", spec.unit)
                put("quickEntry", spec.quickEntry)
                put("captureImage", spec.captureImage)
                put("options", spec.options)
            }
        )
    }
    return array.toString()
}

fun parsePhenotypeValues(raw: String): Map<String, String> {
    if (raw.isBlank()) return emptyMap()
    return runCatching {
        val json = JSONObject(raw)
        buildMap {
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, json.optString(key))
            }
        }
    }.getOrDefault(emptyMap())
}

fun Map<String, String>.toPhenotypeJson(): String {
    val json = JSONObject()
    forEach { (key, value) -> json.put(key, value) }
    return json.toString()
}

fun TaskEntity.phenotypeSpecs(): List<PhenotypeSpec> {
    val parsed = normalizePhenotypeSpecs(parsePhenotypeSpecs(phenotypeConfig))
    return if (parsed.isNotEmpty()) parsed else defaultPhenotypeSpecs(ratingFieldName, ratingOptions)
}

fun TaskEntity.quickPhenotypeSpecs(): List<PhenotypeSpec> = phenotypeSpecs().filter { it.quickEntry }

fun TaskEntity.capturePhenotypeSpecs(): List<PhenotypeSpec> = phenotypeSpecs().filter { it.captureImage }

fun TaskEntity.hasImageCapture(): Boolean = capturePhenotypeSpecs().isNotEmpty()

fun TaskEntity.phenotypeSummary(): String {
    val specs = phenotypeSpecs()
    val quickCount = specs.count { it.quickEntry }
    val captureCount = specs.count { it.captureImage }
    return "${specs.size}项 · 快评 $quickCount · 拍照 $captureCount"
}

fun TaskEntity.primaryPhenotypeSpec(): PhenotypeSpec? = quickPhenotypeSpecs().firstOrNull() ?: phenotypeSpecs().firstOrNull()

fun TaskEntity.withPhenotypeSpecs(specs: List<PhenotypeSpec>): TaskEntity {
    val normalized = normalizePhenotypeSpecs(specs)
    val primary = normalized.firstOrNull { it.quickEntry } ?: normalized.firstOrNull()
    return copy(
        phenotypeConfig = normalized.toPhenotypeJson(),
        quickRatingEnabled = normalized.any { it.quickEntry },
        ratingFieldName = primary?.name?.ifBlank { ratingFieldName } ?: ratingFieldName,
        ratingOptions = primary?.options?.ifBlank { ratingOptions } ?: ratingOptions
    )
}

fun PlotEntity.phenotypeValues(): Map<String, String> = parsePhenotypeValues(phenotypeData)

fun PlotEntity.withPhenotypeValues(values: Map<String, String>, primaryValue: String?): PlotEntity {
    return copy(
        phenotypeData = values.toPhenotypeJson(),
        rating = primaryValue
    )
}

fun PlotEntity.phenotypeSummary(specs: List<PhenotypeSpec>): String {
    val values = phenotypeValues()
    val parts = specs.mapNotNull { spec ->
        val value = values[spec.id]?.trim().orEmpty()
        if (value.isBlank()) return@mapNotNull null
        val unit = spec.unit.trim()
        val label = spec.name.ifBlank { spec.category.ifBlank { "表型" } }
        if (unit.isBlank()) "$label=$value" else "$label=$value$unit"
    }
    return parts.take(3).joinToString(" · ")
}
