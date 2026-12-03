package com.prism.companion.prismos

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipFile

/** Imports only the WA37V1/CA3 resources identified in the supplied boAt Crest APK. */
object BoatCrestResourcePack {
    data class Result(val installedTemplates: Int, val sportBackgrounds: Int)
    private data class Resource(val apkPath: String, val fileName: String, val maxBytes: Int)
    private val resources = listOf(
        Resource("res/raw/ca3_diy_01.bin", "ca3_diy_01.bin", 2 * 1024 * 1024),
        Resource("res/raw/ca3_diy_02.bin", "ca3_diy_02.bin", 2 * 1024 * 1024),
        Resource("assets/cricket_bg_ca3.bmp", "cricket_bg_ca3.bmp", 2 * 1024 * 1024),
        Resource("assets/football_ca3.bmp", "football_ca3.bmp", 2 * 1024 * 1024)
    )

    fun extract(context: Context, destination: File): Result {
        val appInfo = context.packageManager.getApplicationInfo("com.coveiot.android.boat", 0)
        val apk = File(appInfo.sourceDir)
        require(apk.isFile) { "Installed boAt Crest APK is not accessible" }
        require(destination.isDirectory || destination.mkdirs()) { "Cannot create PRISM resource directory" }
        var templates = 0
        var sports = 0
        ZipFile(apk).use { archive ->
            resources.forEach { resource ->
                val entry = archive.getEntry(resource.apkPath) ?: return@forEach
                require(entry.size in 1..resource.maxBytes.toLong()) { "Unexpected size for " + resource.fileName }
                val bytes = archive.getInputStream(entry).use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= resource.maxBytes) { resource.fileName + " exceeds the safe import limit" }
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                }
                if (resource.fileName.endsWith(".bin")) {
                    Ca3FaceBuilder.validateTemplate(bytes)
                    templates++
                } else {
                    require(bytes.size >= 54 && bytes[0] == 0x42.toByte() && bytes[1] == 0x4D.toByte()) {
                        resource.fileName + " is not a valid BMP image"
                    }
                    sports++
                }
                val target = File(destination, resource.fileName)
                val temporary = File(destination, resource.fileName + ".tmp")
                temporary.writeBytes(bytes)
                if (target.exists()) target.delete()
                check(temporary.renameTo(target)) { "Could not save " + resource.fileName }
            }
        }
        require(templates >= 1) { "boAt Crest does not contain a compatible CA3 template" }
        return Result(templates, sports)
    }
}
