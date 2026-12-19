package com.playereden.gridmates.wordsearch.core

/** The qualifying page IDs are fixed for this edition's reward. */
data class BookAlbumGoal(
    val id: String,
    val title: String,
    val requirement: String,
    val qualifyingPages: Set<String>,
    val target: Int = qualifyingPages.size
) {
    init { require(target in 1..qualifyingPages.size) }
}

data class BookAlbumStamp(val goal: BookAlbumGoal, val completed: Int) {
    val earned: Boolean get() = completed >= goal.target
}

data class BookAlbumProgress(
    val bookId: String,
    val title: String,
    val theme: WordTheme,
    val stamps: List<BookAlbumStamp>
) {
    val earnedCount: Int get() = stamps.count { it.earned }
    val next: BookAlbumStamp? get() = stamps.firstOrNull { !it.earned }
}

object BookAlbumRules {
    /** The original 21-page edition has different milestones from the
     * extended Woodland preview. Never grant the old 30/45-page awards here. */
    fun originalEdition(catalog: BookCatalog, bookId: String,
                        journal: BookLibraryProgress?, awards: List<BookPageAward>): BookAlbumProgress? {
        val book = catalog.book(bookId) ?: return null
        val pages = catalog.pages(bookId).map { it.id }
        if (book.volume != 1 || pages.size != 21 ||
            book.chapters.map { it.pages.size } != listOf(2, 1, 3, 3, 3, 3, 3, 3)) return null
        val all = pages.toSet()
        val start = pages.take(2).toSet()
        val fifth = book.chapters[4].pages.map { it.id }.toSet()
        val goals = when (book.theme) {
            WordTheme.WOODLAND -> listOf(
                BookAlbumGoal("woodland-first-footsteps", "First Footsteps", "Finish any Woodland page", all, 1),
                BookAlbumGoal("woodland-trailhead", "Trailhead", "Finish the Getting Started chapter", start),
                BookAlbumGoal("woodland-neighbors", "Forest Friends", "Finish the ${book.chapters[4].title} chapter", fifth),
                BookAlbumGoal("woodland-first-volume", "End of the Trail", "Finish all 21 Woodland pages", all)
            )
            WordTheme.SPACE -> listOf(
                BookAlbumGoal("space-first-light", "First Light", "Finish any Space page", all, 1),
                BookAlbumGoal("space-countdown", "Countdown", "Finish the Getting Started chapter", start),
                BookAlbumGoal("space-liftoff", "Liftoff", "Finish the Ready for Launch chapter", fifth),
                BookAlbumGoal("space-orbit", "Full Orbit", "Finish all 21 Space pages", all)
            )
            WordTheme.GARDEN -> listOf(
                BookAlbumGoal("garden-first-bloom", "First Bloom", "Finish any Garden page", all, 1),
                BookAlbumGoal("garden-new-shoots", "New Shoots", "Finish the Getting Started chapter", start),
                BookAlbumGoal("garden-visitors", "Garden Visitors", "Finish the Garden Visitors chapter", fifth),
                BookAlbumGoal("garden-full-bloom", "In Full Bloom", "Finish all 21 Garden pages", all)
            )
        }
        return progress(catalog, bookId, goals, awards, journal)
    }

    /** A displayed book can combine pages that retain different owners in the journal. */
    fun progress(
        catalog: BookCatalog,
        bookId: String,
        goals: List<BookAlbumGoal>,
        awards: List<BookPageAward>,
        journal: BookLibraryProgress? = null,
        editionIds: Set<String> = setOf(bookId)
    ): BookAlbumProgress? {
        val book = catalog.book(bookId) ?: return null
        val ownedPages = buildMap {
            for (owner in editionIds + bookId) {
                for (page in catalog.pages(owner)) put(page.id, owner to page)
            }
        }
        if (goals.isEmpty() || goals.any { goal -> !ownedPages.keys.containsAll(goal.qualifyingPages) })
            return null

        val completed = buildSet {
            for ((owner, saved) in journal?.volumes.orEmpty()) {
                if (saved.bookId == owner) {
                    saved.completedPageIds.filterTo(this) { ownedPages[it]?.first == owner }
                }
            }
            for (award in awards) {
                val (owner, page) = ownedPages[award.pageId] ?: continue
                if (award.bookId == owner && award.puzzleId == page.puzzleId &&
                    award.boardSha256 == page.boardSha256) {
                    add(page.id)
                }
            }
        }

        val stamps = goals.map { goal ->
            val count = goal.qualifyingPages.count { it in completed }.coerceAtMost(goal.target)
            BookAlbumStamp(goal, count)
        }
        return BookAlbumProgress(bookId, book.title.removeSuffix(" · TEST BOOK"), book.theme, stamps)
    }
}
