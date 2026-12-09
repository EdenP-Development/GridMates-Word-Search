package com.playereden.gridmates.wordsearch.core

/** Reviewed Beta 1 edition. QA IDs are retained only as migration addresses. */
object WoodlandBetaCatalog {
    const val BOOK_ID = "woodland-volume-one"
    const val LEGACY_BOOK_ID = "woodland-qa-volume-one"

    private data class Pin(val legacyId: String, val chapter: String, val id: String,
        val cells: Int, val challenge: PuzzleChallenge, val seed: Long,
        val generator: Int, val digest: String)

    private val pins = listOf(
        Pin("woodland-qa-page-one", "Getting Started", "woodland-getting-started-1", 12, PuzzleChallenge.RELAXED, 171L, 2, "c69379c39ac14728774daf13d24d59448f096a86ad7a32b9d8695348bdb416e7"),
        Pin("woodland-qa-page-two", "Getting Started", "woodland-getting-started-2", 15, PuzzleChallenge.CLASSIC, 172L, 2, "3b466946f356cd54384b1b4b61799fac2a130f6f95cb87812d14f10cb5096117"),
        Pin("woodland-qa-page-three", "A Bigger Challenge", "woodland-a-bigger-challenge-1", 20, PuzzleChallenge.CLASSIC, 173L, 2, "641f4433689b38d556e85c2fcab0229d3d2c0e3741b98595d86158a0d5f313a2"),
        Pin("woodland-qa-v5-ch3-page1", "Along the Trail", "woodland-along-the-trail-1", 12, PuzzleChallenge.RELAXED, 3171L, 5, "d9112e0072e7a72144059e1150113a0c405d16cff47ac7c47413e7491a06f49f"),
        Pin("woodland-qa-v5-ch3-page2", "Along the Trail", "woodland-along-the-trail-2", 15, PuzzleChallenge.CLASSIC, 3208L, 5, "3680b1a904ae8077cbeb619908d00213ef5fc0aad815031f157ea76abe1447b5"),
        Pin("woodland-qa-v5-ch3-page3", "Along the Trail", "woodland-along-the-trail-3", 20, PuzzleChallenge.CLASSIC, 3245L, 5, "4bdd4390ef58a824d3cc8f65ad97d4e97faae6f6c5f7aa4dab42fe2286b6c656"),
        Pin("woodland-qa-v5-ch4-page1", "Under the Canopy", "woodland-under-the-canopy-1", 12, PuzzleChallenge.RELAXED, 4171L, 5, "1fdc6cf505e394553bfdaba32fd1e95af9f96d1d5aef4f6555ea077d3b45b196"),
        Pin("woodland-qa-v5-ch4-page2", "Under the Canopy", "woodland-under-the-canopy-2", 15, PuzzleChallenge.CLASSIC, 4208L, 5, "e4838432c43a068d4917e25151d8e5a1dcd4e21061271bf1b1ca4d3bc6a56025"),
        Pin("woodland-qa-v5-ch4-page3", "Under the Canopy", "woodland-under-the-canopy-3", 20, PuzzleChallenge.EXPERT, 4245L, 5, "3564e22380b44ae63b6d85b6f2a588af914ad997826ff1d3c9d31953fc35b8dc"),
        Pin("woodland-qa-v5-ch5-page1", "Woodland Neighbors", "woodland-neighbors-1", 12, PuzzleChallenge.RELAXED, 5171L, 5, "da650b9f04a628024596584077fda13153bd5275a3d14ed456aa36717777dff7"),
        Pin("woodland-qa-v5-ch5-page2", "Woodland Neighbors", "woodland-neighbors-2", 15, PuzzleChallenge.CLASSIC, 5208L, 5, "3d3d2360ce0398fe12dc8e8658319775b18fc4442891c33e266708d1dff5fa74"),
        Pin("woodland-qa-v5-ch5-page3", "Woodland Neighbors", "woodland-neighbors-3", 20, PuzzleChallenge.CLASSIC, 5245L, 5, "431db77dd2eb94a04a1d48884ecbde65ae48fecc17df257b426383d98fb7a9cc"),
        Pin("woodland-qa-v5-ch6-page1", "Woods and Water", "woodland-woods-and-water-1", 12, PuzzleChallenge.RELAXED, 6171L, 5, "4b56cbd39e32d95c2151a5f23156805aea5a6e52b82ba681336f49b2e376aaf0"),
        Pin("woodland-qa-v5-ch6-page2", "Woods and Water", "woodland-woods-and-water-2", 15, PuzzleChallenge.CLASSIC, 6208L, 5, "ba7e23c951969ab94175bddf58d088cab22246d6e01d8de6ccde9f4a2df417ea"),
        Pin("woodland-qa-v5-ch6-page3", "Woods and Water", "woodland-woods-and-water-3", 20, PuzzleChallenge.EXPERT, 6245L, 5, "13f1dad4895ef384f4e8ba7c562b7b5968189b9047eea7dbd291dcdd4e422ba3"),
        Pin("woodland-qa-v5-ch7-page1", "Quiet Clearings", "woodland-quiet-clearings-1", 12, PuzzleChallenge.RELAXED, 7171L, 5, "2a9815a87807204d73f2dbc1140dbded1a0c82a2b280badc3924f7b885b7b4de"),
        Pin("woodland-qa-v5-ch7-page2", "Quiet Clearings", "woodland-quiet-clearings-2", 15, PuzzleChallenge.CLASSIC, 7208L, 5, "101b7293da9d18b590c039a19425efdfd3c52502516123edbf0e4bf39a50ff91"),
        Pin("woodland-qa-v5-ch7-page3", "Quiet Clearings", "woodland-quiet-clearings-3", 20, PuzzleChallenge.CLASSIC, 7245L, 5, "dddd8f8d2fa3f02d377414c70c95354fa3ede9a3e6b23d5317eafa13110b6ba1"),
        Pin("woodland-qa-v5-ch8-page1", "Forest Discoveries", "woodland-forest-discoveries-1", 12, PuzzleChallenge.RELAXED, 8171L, 5, "15985d5c9e57ff96ed9768148ce28db696949331be0c8e29b138e8af82e02e16"),
        Pin("woodland-qa-v5-ch8-page2", "Forest Discoveries", "woodland-forest-discoveries-2", 15, PuzzleChallenge.CLASSIC, 8208L, 5, "71cad88057710f43040fde4c947d697d96d20d0f544434920088360b5a07ca8b"),
        Pin("woodland-qa-v5-ch8-page3", "Forest Discoveries", "woodland-forest-discoveries-3", 20, PuzzleChallenge.EXPERT, 8245L, 5, "4cf08d7a83144fcd99e1780055011e621cebff437f0e47154dfa24d4288a25d9")
    )

    val catalog: BookCatalog by lazy {
        val pack = ReviewedWordPackCodec.decode(
            requireNotNull(javaClass.getResource("/reviewed-packs/en-woodland-v1.tsv")).readText()
        )
        val theme = WordTheme.WOODLAND
        val chapters = pins.groupBy { it.chapter }.entries.mapIndexed { index, (title, pages) ->
            BookChapter("woodland-edition-chapter-${index + 1}", title, pages.map { pin ->
                val size = PuzzleBoardSize.bookPresets.single { it.cells == pin.cells }
                val frozen = when (pin.generator) {
                    WordSearchGeneratorV2.CONTENT_VERSION -> null
                    WordSearchGeneratorV5.CONTENT_VERSION -> FrozenWordSearchCodec.decode(
                        FrozenWordSearchCodec.encode(WordSearchGeneratorV5.generate(pack, size, pin.challenge, pin.seed, theme))
                    )
                    else -> error("Unsupported Woodland generator")
                }
                val puzzle = frozen?.puzzle ?: WordSearchGeneratorV2.generate(theme, size, pin.challenge, pin.seed)
                check(BookBoardDigest.sha256(puzzle) == pin.digest) { "Reviewed Woodland board changed: ${pin.id}" }
                BookPage(pin.id, puzzle.id, pin.generator, frozen?.packId ?: "qa-fixture-v2",
                    size, pin.challenge, pin.seed, pin.digest, frozen)
            })
        }
        BookCatalog(listOf(PuzzleBook(BOOK_ID, "Woodland", 1, theme, chapters)))
    }

    val pageMapping: Map<BookPageAddress, BookPageAddress> = pins.associate {
        BookPageAddress(LEGACY_BOOK_ID, it.legacyId) to BookPageAddress(BOOK_ID, it.id)
    }
}
