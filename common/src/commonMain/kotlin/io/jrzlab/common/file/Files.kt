package io.jrzlab.common.file

import java.io.BufferedWriter
import java.io.File
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date

/**
 * rootPath: /xx/Records
 * methodName: OCP, CV...
 */
fun exportCSV(
    rootPath: String,
    methodName: String,
    startAt: Long,
    endAt: Long,
    data: String
): String? {
    val name = filename(methodName, startAt, endAt)
    val path = "$rootPath/$name"
    if (writeFileAsString(path, data)) {
        return path
    }
    return null
}

private val dateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.systemDefault())
private val timeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH_mm_ss").withZone(ZoneId.systemDefault())

private fun filename(prefix: String, startAt: Long, endAt: Long): String {
    val start = Date(startAt).toInstant()
    val end = Date(endAt).toInstant()
    val suffix = if (startAt == endAt) "" else "(${(endAt - startAt) / 1000}s)"
    return "ZLab-${prefix}-${dateFormatter.format(start)}[${timeFormatter.format(start)}-${
        timeFormatter.format(
            end
        )
    }]$suffix.csv"
}

fun writeFileAsString(filepath: String, data: String): Boolean {
    try {
        val file = File(filepath)
        if (!file.exists()) {
            if (file.isDirectory) {
                file.mkdirs()
            } else {
                if (file.parentFile != null)
                    file.parentFile.mkdirs()
                file.createNewFile()
            }
        }
        val writer = BufferedWriter(file.bufferedWriter(Charsets.UTF_8))
        writer.write(data)
        writer.close()
        return true
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return false
}