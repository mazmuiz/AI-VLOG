package com.example.aizipagent

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

object ZipTools {

    fun extractZip(zipPath: String, outDir: String): String {
        return try {
            val zipFile = ZipFile(File(zipPath))
            val out = File(outDir).apply { mkdirs() }
            zipFile.use { zf ->
                val entries = zf.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val target = File(out, entry.name)
                    if (!target.canonicalPath.startsWith(out.canonicalPath + File.separator)) {
                        return "Error: path traversal terdeteksi"
                    }
                    if (entry.isDirectory) target.mkdirs()
                    else {
                        target.parentFile?.mkdirs()
                        zf.getInputStream(entry).use { input ->
                            target.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                }
            }
            "Berhasil ekstrak ke $outDir"
        } catch (e: Exception) {
            "Gagal ekstrak: ${e.message}"
        }
    }

    fun createZip(folderPath: String, zipPath: String): String {
        return try {
            val folder = File(folderPath)
            if (!folder.exists()) return "Folder tidak ditemukan: $folderPath"
            val outFile = File(zipPath)
            outFile.parentFile?.mkdirs()
            ZipOutputStream(outFile.outputStream()).use { zos ->
                folder.walkTopDown().forEach { file ->
                    if (file.isFile) {
                        val rel = file.relativeTo(folder).path
                        zos.putNextEntry(ZipEntry(rel))
                        file.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            "Berhasil buat ZIP di $zipPath"
        } catch (e: Exception) {
            "Gagal buat ZIP: ${e.message}"
        }
    }

    fun listZip(zipPath: String): String {
        return try {
            val zipFile = ZipFile(File(zipPath))
            val names = mutableListOf<String>()
            zipFile.use { zf ->
                val entries = zf.entries()
                while (entries.hasMoreElements()) {
                    names.add(entries.nextElement().name)
                }
            }
            names.joinToString("\n")
        } catch (e: Exception) {
            "Gagal baca ZIP: ${e.message}"
        }
    }

    // Fungsi khusus: simpan file yang diupload user ke folder kerja
    fun saveUploadedFile(sourcePath: String, fileName: String): String {
        val dest = File("/storage/emulated/0/AiZipAgentUploads/$fileName")
        dest.parentFile?.mkdirs()
        File(sourcePath).copyTo(dest, overwrite = true)
        return dest.absolutePath
    }
}
