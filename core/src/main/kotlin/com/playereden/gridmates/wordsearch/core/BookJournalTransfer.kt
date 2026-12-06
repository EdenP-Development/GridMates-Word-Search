package com.playereden.gridmates.wordsearch.core

data class BookPageAddress(val bookId: String, val pageId: String)

/**
 * Rehearse new edition IDs against known pages without editing the source saves.
 * A board digest covers the puzzle ID, letters and every answer path.
 */
class BookJournalTransfer(
    private val previousCatalog: BookCatalog,
    private val newCatalog: BookCatalog,
    pageIds: Map<BookPageAddress, BookPageAddress>
) {
    private val pageIds = pageIds.toMap()

    init {
        require(this.pageIds.isNotEmpty()) { "Specify the pages to carry forward" }
        require(this.pageIds.values.toSet().size == this.pageIds.size) {
            "Multiple old pages point to the same new page"
        }
        for ((from, to) in this.pageIds) {
            val previous = BookPageSessionRules.puzzle(previousCatalog, from.bookId, from.pageId)
            val next = BookPageSessionRules.puzzle(newCatalog, to.bookId, to.pageId)
            require(BookBoardDigest.sha256(previous) == BookBoardDigest.sha256(next)) {
                "The mapped pages must have the same board and answer paths"
            }
        }
    }

    data class Result(val profile: SoloProfile, val progress: ByteArray, val sessions: ByteArray)

    /** The input save is validated and preserved. The result contains only explicitly mapped pages. */
    fun transfer(profile: SoloProfile, progress: ByteArray, sessions: ByteArray): Result {
        val previousProgress = BookProgressCodec.decode(previousCatalog, progress)
        val previousSessions = BookPageSessionCodec.decode(previousCatalog, sessions)
        val completed = previousProgress.volumes.values.flatMap { volume ->
            volume.completedPageIds.mapNotNull { pageIds[BookPageAddress(volume.bookId, it)] }
        }.groupBy(BookPageAddress::bookId, BookPageAddress::pageId)
        val bookmarks = previousProgress.volumes.values.mapNotNull { volume ->
            volume.bookmarkedPageId?.let { pageIds[BookPageAddress(volume.bookId, it)] }
        }.groupBy(BookPageAddress::bookId, BookPageAddress::pageId)
        require(bookmarks.values.all { it.size == 1 }) {
            "A new book cannot preserve multiple bookmarks"
        }

        val mappedProgress = BookLibraryProgress((completed.keys + bookmarks.keys).associateWith { id ->
            BookVolumeProgress(id, completed[id].orEmpty().toSet(), bookmarks[id]?.single())
        })
        val mappedSessions = BookPageSessionJournal(previousSessions.sessions.mapNotNull { session ->
            pageIds[BookPageAddress(session.bookId, session.pageId)]?.let { page ->
                session.copy(bookId = page.bookId, pageId = page.pageId)
            }
        })
        val awards = linkedMapOf<String, BookPageAward>()
        for (award in BookRewardRules.validate(profile.bookAwards)) {
            val address = pageIds[BookPageAddress(award.bookId, award.pageId)]
            val mapped = if (address == null) award else {
                val page = requireNotNull(newCatalog.page(address.bookId, address.pageId))
                require(award.puzzleId == page.puzzleId && award.boardSha256 == page.boardSha256 &&
                    award.wordCount == page.boardSize.targets) { "Rewarded page identity changed" }
                award.copy(bookId = address.bookId, pageId = address.pageId)
            }
            val prior = awards.putIfAbsent(mapped.key, mapped)
            require(prior == null || prior == mapped) { "Conflicting awards for the same page" }
        }
        return Result(
            profile.copy(bookAwards = BookRewardRules.validate(awards.values.toList())),
            BookProgressCodec.encode(newCatalog, mappedProgress),
            BookPageSessionCodec.encode(newCatalog, mappedSessions)
        )
    }
}
