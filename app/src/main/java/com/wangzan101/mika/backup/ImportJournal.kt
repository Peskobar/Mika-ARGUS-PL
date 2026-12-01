package com.wangzan101.mika.backup

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Private, restartable rollback log. The active directory is published before any destination changes. */
internal class ImportJournal(
    private val directory: File,
    private val roots: List<File>,
) {
    private data class Location(val root: Int, val path: String)
    private data class Entry(val target: Location, val staged: Location?, val existed: Boolean)
    private val preparing get() = File(directory, "preparing")
    private val active get() = File(directory, "active")
    private val retired get() = File(directory, "retired")

    /** Serialize imports including validation/staging, across threads and processes. */
    fun <T> importing(block: () -> T): T = locked {
        check(!active.exists()) { "An interrupted backup import needs recovery at restart" }
        clean(preparing)
        clean(retired)
        block()
    }

    /** Run before any app data stores are opened. Recovery is itself safe to interrupt and retry. */
    fun recover() = locked {
        if (active.exists()) {
            rollback(readEntries())
            retire()
        }
        clean(preparing)
        clean(retired)
    }

    /** Caller holds the importing lock. Files in staged are already encrypted as required. */
    fun replaceFiles(staged: List<Pair<File, File>>, obsolete: List<File>, moveReplacing: (File, File) -> Unit) {
        check(!active.exists() && !preparing.exists())
        val entries = (staged.map { (tmp, target) -> entry(target, tmp) } + obsolete.map { entry(it, null) })
        if (entries.isEmpty()) return
        val targetLocations = entries.map { it.target }.toSet()
        check(entries.size <= MAX_ENTRIES && targetLocations.size == entries.size)
        val stagedLocations = entries.mapNotNull { it.staged }
        check(stagedLocations.toSet().size == stagedLocations.size && stagedLocations.none { it in targetLocations })
        check(preparing.mkdirs()) { "Cannot create import journal" }
        try {
            entries.forEachIndexed { index, e ->
                if (e.existed) copySynced(resolve(e.target), File(preparing, "$index.old"))
                e.staged?.let { sync(resolve(it)) }
            }
            FileOutputStream(File(preparing, "manifest")).use { stream ->
                val out = DataOutputStream(stream)
                out.writeInt(FORMAT)
                out.writeInt(entries.size)
                entries.forEach { e ->
                    out.writeLocation(e.target)
                    out.writeBoolean(e.staged != null)
                    e.staged?.let { out.writeLocation(it) }
                    out.writeBoolean(e.existed)
                }
                out.flush()
                stream.fd.sync()
            }
            atomicMove(preparing, active)
        } catch (e: Exception) {
            if (!active.exists()) preparing.deleteRecursively()
            throw e
        }
        try {
            for (e in entries) {
                val target = resolve(e.target)
                if (e.staged != null) moveReplacing(resolve(e.staged), target)
                else Files.deleteIfExists(target.toPath())
            }
            // Atomic directory rename is the commit point. Never delete originals while active exists.
            retire()
        } catch (failure: Exception) {
            if (!active.exists()) throw failure
            try {
                rollback(entries)
                retire()
            } catch (recovery: Exception) {
                failure.addSuppressed(recovery)
                throw IllegalStateException("Import recovery pending; restart before using data", failure)
            }
            throw failure
        }
    }

    private fun entry(target: File, staged: File?): Entry {
        check(!target.exists() || target.isFile) { "Expected import destination file" }
        return Entry(location(target), staged?.let(::location), target.exists())
    }

    private fun location(file: File): Location {
        val canonical = file.canonicalFile
        roots.forEachIndexed { i, root ->
            val base = root.canonicalFile
            if (canonical.toPath().startsWith(base.toPath()) && canonical != base) {
                val result = Location(i, canonical.relativeTo(base).invariantSeparatorsPath)
                check(resolve(result) == canonical)
                return result
            }
        }
        error("Import path outside data roots")
    }

    private fun resolve(location: Location): File {
        val base = roots.getOrNull(location.root)?.canonicalFile ?: error("Invalid journal root")
        val relative = location.path
        check(relative.isNotBlank() && relative.split('/').none { it.isEmpty() || it == "." || it == ".." })
        check(!relative.contains('\\') && !File(relative).isAbsolute)
        val file = File(base, relative)
        val canonical = file.canonicalFile
        check(canonical == file.absoluteFile && canonical.toPath().startsWith(base.toPath()) && canonical != base)
        check(!canonical.toPath().startsWith(directory.canonicalFile.toPath()))
        return canonical
    }

    private fun DataOutputStream.writeLocation(value: Location) {
        writeInt(value.root)
        writeUTF(value.path)
    }

    private fun DataInputStream.readLocation(): Location = Location(readInt(), readUTF())

    private fun readEntries(): List<Entry> = DataInputStream(File(active, "manifest").inputStream().buffered()).use { input ->
        check(input.readInt() == FORMAT) { "Invalid import journal format" }
        val count = input.readInt()
        check(count in 1..MAX_ENTRIES)
        val entries = List(count) {
            val target = input.readLocation()
            val staged = if (input.readBoolean()) input.readLocation() else null
            Entry(target, staged, input.readBoolean())
        }
        check(input.read() == -1)
        val targets = entries.map { resolve(it.target) }.toSet()
        val staged = entries.mapNotNull { it.staged?.let(::resolve) }
        check(targets.size == count && staged.toSet().size == staged.size && staged.none { it in targets })
        entries
    }

    private fun rollback(entries: List<Entry>) {
        // Validate every referenced snapshot before changing anything.
        entries.forEachIndexed { index, e ->
            resolve(e.target)
            e.staged?.let(::resolve)
            if (e.existed) check(File(active, "$index.old").isFile) { "Missing import snapshot" }
        }
        entries.forEachIndexed { index, e ->
            val target = resolve(e.target)
            if (!e.existed) {
                check(!target.exists() || target.isFile)
                Files.deleteIfExists(target.toPath())
            } else {
                target.parentFile?.mkdirs()
                val temp = File(active, "$index.restore")
                copySynced(File(active, "$index.old"), temp)
                atomicMove(temp, target)
            }
        }
        entries.forEach { e -> e.staged?.let { Files.deleteIfExists(resolve(it).toPath()) } }
    }

    private fun retire() {
        atomicMove(active, retired)
        // Already committed/rolled back; an interrupted cleanup is harmless.
        runCatching { retired.deleteRecursively() }
    }

    private fun clean(dir: File) {
        if (dir.exists()) check(dir.deleteRecursively()) { "Cannot clean import journal" }
    }

    private fun <T> locked(block: () -> T): T = synchronized(processLock) {
        check(directory.isDirectory || directory.mkdirs()) { "Cannot open import journal" }
        RandomAccessFile(File(directory, "lock"), "rw").use { file ->
            file.channel.lock().use { block() }
        }
    }

    private fun copySynced(source: File, destination: File) {
        FileOutputStream(destination).use { output ->
            source.inputStream().use { it.copyTo(output) }
            output.fd.sync()
        }
    }

    private fun sync(file: File) {
        RandomAccessFile(file, "rw").use { it.fd.sync() }
    }

    private fun atomicMove(from: File, to: File) {
        Files.move(from.toPath(), to.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }

    private companion object {
        val processLock = Any()
        const val FORMAT = 1
        const val MAX_ENTRIES = 100_000
    }
}
