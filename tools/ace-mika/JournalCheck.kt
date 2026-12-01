package com.wangzan101.mika.backup

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

private class Fixture(base: File) {
    val files = File(base, "files").apply { mkdirs() }
    val prefs = File(base, "prefs").apply { mkdirs() }
    val root = File(base, "no_backup/journal")
    val journal = ImportJournal(root, listOf(files, prefs))
    val a = File(files, "a")
    val b = File(prefs, "b")
    val old = File(files, "old")
    val fresh = File(files, "fresh")
    val staged = listOf(File(files, "stage-a.tmp") to a, File(prefs, "stage-b.tmp") to b, File(files, "stage-new.tmp") to fresh)
    fun prepare() {
        a.writeText("old a"); b.writeText("old b"); old.writeText("old only")
        staged.forEachIndexed { index, pair -> pair.first.writeText("new $index") }
    }
    fun original() { check(a.readText() == "old a" && b.readText() == "old b" && old.readText() == "old only" && !fresh.exists()) }
    fun updated() { check(a.readText() == "new 0" && b.readText() == "new 1" && fresh.readText() == "new 2" && !old.exists()) }
    fun apply(move: (File, File) -> Unit = ::move) = journal.importing { journal.replaceFiles(staged, listOf(old), move) }
}
private fun move(from: File, to: File) { Files.move(from.toPath(), to.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING) }

fun main(args: Array<String>) {
    val base = File(args[1]).apply { mkdirs() }
    val f = Fixture(base)
    when (args[0]) {
        "commit" -> { f.prepare(); f.apply(); f.journal.recover(); f.journal.recover(); f.updated() }
        "io" -> { f.prepare(); var n=0; check(runCatching { f.apply { a,b -> move(a,b); if (++n==2) throw IOException("after move") } }.isFailure); f.original(); f.journal.recover(); f.original() }
        "crash" -> { f.prepare(); var n=0; f.apply { a,b -> move(a,b); if (++n==3) Runtime.getRuntime().halt(77) }; error("not interrupted") }
        "recover" -> { f.journal.recover(); f.original(); f.journal.recover(); f.original(); check(f.staged.none { it.first.exists() }) }
        "corrupt" -> { f.prepare(); val active=File(f.root,"active").apply { mkdirs() }; File(active,"manifest").writeText("invalid"); check(runCatching { f.journal.recover() }.isFailure); f.original(); check(active.exists()); check(runCatching { f.apply() }.isFailure) }
        "outside" -> { f.prepare(); val external=File(base,"outside").apply{writeText("outside")}; check(runCatching { f.journal.importing { f.journal.replaceFiles(listOf(f.staged[0].first to external),emptyList(),::move) } }.isFailure); check(external.readText()=="outside"); f.original() }
        "retry" -> { f.prepare(); var n=0; try { f.apply { a,b -> move(a,b); if (++n==2) throw AssertionError("simulated process death") } } catch(_:AssertionError){}; val blocked=File(f.prefs,"b"); blocked.delete(); blocked.mkdir(); File(blocked,"child").writeText("block"); check(runCatching { f.journal.recover() }.isFailure); check(File(f.root,"active").exists()); blocked.deleteRecursively(); f.journal.recover(); f.original() }
        else -> error("unknown case")
    }
    println("PASS ${args[0]}")
}
