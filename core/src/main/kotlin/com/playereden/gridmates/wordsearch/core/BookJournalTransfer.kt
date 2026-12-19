package com.playereden.gridmates.wordsearch.core

data class BookPageAddress(val bookId: String, val pageId: String)

/**
 * Rehearse new edition IDs against known pages without editing the source saves.
 * A board digest covers the puzzle ID, letters and every answer path.
 */
class BookJournalTransfer private constructor(
    private val previousCatalog: BookCatalog?,
    private val newCatalog: BookCatalog,
    pageIds: Map<BookPageAddress, BookPageAddress>,
    @Suppress("UNUSED_PARAMETER") pinnedLegacy: Boolean
) {
    constructor(previousCatalog: BookCatalog, newCatalog: BookCatalog,
        pageIds: Map<BookPageAddress, BookPageAddress>) : this(previousCatalog, newCatalog, pageIds, false)

    companion object {
        /** Only the reviewed legacy Woodland address table may bypass the full QA catalog.
         * Unmapped records stay in the original journals; mapped sessions and awards
         * must still match the destination board identity and strict codecs. */
        fun reviewedWoodland(): BookJournalTransfer = BookJournalTransfer(null,
            WoodlandBetaCatalog.catalog, WoodlandBetaCatalog.pageMapping, true)
    }
    private val pageIds = pageIds.toMap()

    init {
        require(this.pageIds.isNotEmpty()) { "Specify the pages to carry forward" }
        require(this.pageIds.values.toSet().size == this.pageIds.size) {
            "Multiple old pages point to the same new page"
        }
        for ((from, to) in this.pageIds) {
            val next = BookPageSessionRules.puzzle(newCatalog, to.bookId, to.pageId)
            val previous = previousCatalog?.let { BookPageSessionRules.puzzle(it, from.bookId, from.pageId) }
            require(previous == null || BookBoardDigest.sha256(previous) == BookBoardDigest.sha256(next)) {
                "The mapped pages must have the same board and answer paths"
            }
        }
    }

    data class Result(val profile: SoloProfile, val progress: ByteArray, val sessions: ByteArray)

    /**
     * Prepare an additive edition restore in memory. The caller supplies a
     * mapping for dormant volumes ONLY and the current profile, never the
     * profile from the stale backup. Do not resolve conflicts by recency:
     * a newer bookmark can point to an earlier page. No storage is written.
     */
    fun addDormantVolumes(
        current: Result, legacyProgress: ByteArray, legacySessions: ByteArray
    ): Result {
        val active = BookProgressCodec.decode(newCatalog, current.progress)
        val open = BookPageSessionCodec.decode(newCatalog, current.sessions)
        val destinations = pageIds.values.map { it.bookId }.toSet()
        require(active.volumes.keys.none { it in destinations } &&
            open.sessions.none { it.bookId in destinations } &&
            current.profile.bookAwards.none { it.bookId in destinations }) {
            "A destination volume already has current progress, sessions or awards"
        }
        val restored = transfer(current.profile, legacyProgress, legacySessions)
        val extra = BookProgressCodec.decode(newCatalog, restored.progress)
        val sessions = BookPageSessionCodec.decode(newCatalog, restored.sessions)
        val combined = BookLibraryProgress(active.volumes + extra.volumes)
        val combinedSessions = BookPageSessionJournal(open.sessions + sessions.sessions)
        return Result(restored.profile, BookProgressCodec.encode(newCatalog, combined),
            BookPageSessionCodec.encode(newCatalog, combinedSessions))
    }

    /** The input save is validated and preserved. The result contains only explicitly mapped pages. */
    fun transfer(profile: SoloProfile, progress: ByteArray, sessions: ByteArray): Result {
        val previousProgress = previousCatalog?.let { BookProgressCodec.decode(it, progress) }
            ?: BookProgressCodec.decodeRecords(progress)
        val previousSessions = previousCatalog?.let { BookPageSessionCodec.decode(it, sessions) }
            ?: BookPageSessionCodec.decodeRecords(sessions)
        require(previousSessions.sessions.map { BookPageAddress(it.bookId, it.pageId) }.distinct().size ==
            previousSessions.sessions.size) { "Duplicate legacy sessions" }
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
