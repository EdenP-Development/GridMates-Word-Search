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
            WOODLAND_PACK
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

    // Exact reviewed test fixture, embedded so Android never depends on JVM test resources.
    private const val WOODLAND_PACK = """GRIDMATES_WORD_PACK_V1
en-woodland-v1
de16808a2876edaf4866bbfb35a9b9d85a21c163fa31894007c7a3c05149f36b
Woodland
woodland
gm000001	FOREST	Forest	woodland:habitats:familiar
gm000002	RABBIT	Rabbit	woodland:forest-animals:familiar
gm000003	BLUEBIRD	Bluebird	woodland:birds:familiar
gm000004	PINECONE	Pinecone	woodland:trees:familiar
gm000005	MUSHROOM	Mushroom	woodland:habitats:familiar
gm000006	RIVERBANK	Riverbank	woodland:habitats:familiar
gm000007	WILDFLOWER	Wildflower	woodland:habitats:familiar
gm000008	BEAVER	Beaver	woodland:forest-animals:familiar
gm000009	SQUIRREL	Squirrel	woodland:forest-animals:familiar
gm000010	WOODPECKER	Woodpecker	woodland:birds:familiar
gm000037	COMPASS	Compass	woodland:trails:familiar
gm000039	WATERFALL	Waterfall	woodland:habitats:familiar
gm000041	FOX	Fox	woodland:forest-animals:familiar
gm000042	OWL	Owl	woodland:forest-animals:familiar
gm000043	BEAR	Bear	woodland:forest-animals:familiar
gm000044	DEER	Deer	woodland:forest-animals:familiar
gm000045	HARE	Hare	woodland:forest-animals:familiar
gm000046	WOLF	Wolf	woodland:forest-animals:familiar
gm000047	MOUSE	Mouse	woodland:forest-animals:familiar
gm000048	BADGER	Badger	woodland:forest-animals:familiar
gm000049	OTTER	Otter	woodland:forest-animals:familiar
gm000050	RACCOON	Raccoon	woodland:forest-animals:familiar
gm000051	HEDGEHOG	Hedgehog	woodland:forest-animals:familiar
gm000052	CHIPMUNK	Chipmunk	woodland:forest-animals:familiar
gm000053	PORCUPINE	Porcupine	woodland:forest-animals:familiar
gm000054	BOBCAT	Bobcat	woodland:forest-animals:familiar
gm000055	MOOSE	Moose	woodland:forest-animals:familiar
gm000056	ELK	Elk	woodland:forest-animals:familiar
gm000057	WEASEL	Weasel	woodland:forest-animals:familiar
gm000058	MOLE	Mole	woodland:forest-animals:familiar
gm000059	VOLE	Vole	woodland:forest-animals:familiar
gm000060	SHREW	Shrew	woodland:forest-animals:familiar
gm000061	SKUNK	Skunk	woodland:forest-animals:familiar
gm000062	BAT	Bat	woodland:forest-animals:familiar
gm000063	LIZARD	Lizard	woodland:forest-animals:familiar
gm000064	FROG	Frog	woodland:forest-animals:familiar
gm000065	TOAD	Toad	woodland:forest-animals:familiar
gm000066	TURTLE	Turtle	woodland:forest-animals:familiar
gm000067	SALAMANDER	Salamander	woodland:forest-animals:familiar
gm000068	ROBIN	Robin	woodland:birds:familiar
gm000069	SPARROW	Sparrow	woodland:birds:familiar
gm000070	BLACKBIRD	Blackbird	woodland:birds:familiar
gm000071	HAWK	Hawk	woodland:birds:familiar
gm000072	EAGLE	Eagle	woodland:birds:familiar
gm000073	FALCON	Falcon	woodland:birds:familiar
gm000074	RAVEN	Raven	woodland:birds:familiar
gm000075	CROW	Crow	woodland:birds:familiar
gm000076	WREN	Wren	woodland:birds:familiar
gm000077	FINCH	Finch	woodland:birds:familiar
gm000078	CARDINAL	Cardinal	woodland:birds:familiar
gm000079	ORIOLE	Oriole	woodland:birds:familiar
gm000080	WARBLER	Warbler	woodland:birds:familiar
gm000081	SWALLOW	Swallow	woodland:birds:familiar
gm000082	KINGFISHER	Kingfisher	woodland:birds:familiar
gm000083	HUMMINGBIRD	Hummingbird	woodland:birds:familiar
gm000084	PHEASANT	Pheasant	woodland:birds:familiar
gm000085	QUAIL	Quail	woodland:birds:familiar
gm000086	GROUSE	Grouse	woodland:birds:familiar
gm000087	CHICKADEE	Chickadee	woodland:birds:familiar
gm000088	NUTHATCH	Nuthatch	woodland:birds:familiar
gm000089	OAK	Oak	woodland:trees:familiar
gm000090	PINE	Pine	woodland:trees:familiar
gm000091	BIRCH	Birch	woodland:trees:familiar
gm000092	MAPLE	Maple	woodland:trees:familiar
gm000093	CEDAR	Cedar	woodland:trees:familiar
gm000094	WILLOW	Willow	woodland:trees:familiar
gm000095	ASPEN	Aspen	woodland:trees:familiar
gm000096	BEECH	Beech	woodland:trees:familiar
gm000097	ELM	Elm	woodland:trees:familiar
gm000098	SPRUCE	Spruce	woodland:trees:familiar
gm000099	FIR	Fir	woodland:trees:familiar
gm000100	HICKORY	Hickory	woodland:trees:familiar
gm000101	CHESTNUT	Chestnut	woodland:trees:familiar
gm000102	REDWOOD	Redwood	woodland:trees:familiar
gm000103	POPLAR	Poplar	woodland:trees:familiar
gm000104	ALDER	Alder	woodland:trees:familiar
gm000105	JUNIPER	Juniper	woodland:trees:familiar
gm000106	SYCAMORE	Sycamore	woodland:trees:familiar
gm000107	TREE	Tree	woodland:trees:familiar
gm000108	TRUNK	Trunk	woodland:trees:familiar
gm000109	BRANCH	Branch	woodland:trees:familiar
gm000110	BARK	Bark	woodland:trees:familiar
gm000111	LEAF	Leaf	woodland:trees:familiar
gm000112	ACORN	Acorn	woodland:trees:familiar
gm000113	TWIG	Twig	woodland:trees:familiar
gm000114	STUMP	Stump	woodland:trees:familiar
gm000115	SAPLING	Sapling	woodland:trees:familiar
gm000116	ROOT	Root	woodland:trees:familiar
gm000117	TIMBER	Timber	woodland:trees:familiar
gm000118	WOODLAND	Woodland	woodland:habitats:familiar
gm000119	MEADOW	Meadow	woodland:habitats:familiar
gm000120	RIVER	River	woodland:habitats:familiar
gm000121	STREAM	Stream	woodland:habitats:familiar
gm000122	POND	Pond	woodland:habitats:familiar
gm000123	BROOK	Brook	woodland:habitats:familiar
gm000124	CREEK	Creek	woodland:habitats:familiar
gm000125	LAKE	Lake	woodland:habitats:familiar
gm000126	MARSH	Marsh	woodland:habitats:familiar
gm000127	SWAMP	Swamp	woodland:habitats:familiar
gm000128	VALLEY	Valley	woodland:habitats:familiar
gm000129	HILL	Hill	woodland:habitats:familiar
gm000130	RIDGE	Ridge	woodland:habitats:familiar
gm000131	GROVE	Grove	woodland:habitats:familiar
gm000132	CLEARING	Clearing	woodland:habitats:familiar
gm000133	HOLLOW	Hollow	woodland:habitats:familiar
gm000134	THICKET	Thicket	woodland:habitats:familiar
gm000135	CANOPY	Canopy	woodland:habitats:familiar
gm000136	NEST	Nest	woodland:habitats:familiar
gm000137	BURROW	Burrow	woodland:habitats:familiar
gm000138	DEN	Den	woodland:habitats:familiar
gm000139	MOSS	Moss	woodland:habitats:familiar
gm000140	FERN	Fern	woodland:habitats:familiar
gm000141	LICHEN	Lichen	woodland:habitats:familiar
gm000142	BRAMBLE	Bramble	woodland:habitats:familiar
gm000143	BLACKBERRY	Blackberry	woodland:habitats:familiar
gm000144	BLUEBERRY	Blueberry	woodland:habitats:familiar
gm000145	UNDERGROWTH	Undergrowth	woodland:habitats:familiar
gm000146	GLADE	Glade	woodland:habitats:familiar
gm000147	WETLAND	Wetland	woodland:habitats:familiar
gm000148	TRAIL	Trail	woodland:trails:familiar
gm000149	PATH	Path	woodland:trails:familiar
gm000150	BRIDGE	Bridge	woodland:trails:familiar
gm000151	FOOTPRINT	Footprint	woodland:trails:familiar
gm000152	TRACKS	Tracks	woodland:trails:familiar
gm000153	FEATHER	Feather	woodland:trails:familiar
gm000154	SUNLIGHT	Sunlight	woodland:trails:familiar
gm000155	SHADE	Shade	woodland:trails:familiar
gm000156	SHADOW	Shadow	woodland:trails:familiar
gm000157	DEW	Dew	woodland:trails:familiar
gm000158	RAIN	Rain	woodland:trails:familiar
gm000159	BREEZE	Breeze	woodland:trails:familiar
gm000160	PEBBLE	Pebble	woodland:trails:familiar
gm000161	STONE	Stone	woodland:trails:familiar
gm000162	LOG	Log	woodland:trails:familiar
gm000163	HIKING	Hiking	woodland:trails:familiar
gm000164	BACKPACK	Backpack	woodland:trails:familiar
gm000165	CAMPFIRE	Campfire	woodland:trails:familiar
gm000166	LANTERN	Lantern	woodland:trails:familiar
gm000167	BINOCULARS	Binoculars	woodland:trails:familiar
gm000168	WALKING	Walking	woodland:trails:familiar
gm000169	WILDLIFE	Wildlife	woodland:trails:familiar
gm000170	NATURE	Nature	woodland:trails:familiar
gm000171	OUTDOORS	Outdoors	woodland:trails:familiar
gm000172	EVERGREEN	Evergreen	woodland:trees:intermediate
gm000173	CONIFER	Conifer	woodland:trees:intermediate
gm000174	DECIDUOUS	Deciduous	woodland:trees:intermediate
gm000175	SEQUOIA	Sequoia	woodland:trees:intermediate
gm000176	HEMLOCK	Hemlock	woodland:trees:intermediate
gm000177	DOGWOOD	Dogwood	woodland:trees:intermediate
gm000178	HAWTHORN	Hawthorn	woodland:trees:intermediate
gm000179	BLACKTHORN	Blackthorn	woodland:trees:intermediate
gm000180	COTTONWOOD	Cottonwood	woodland:trees:intermediate
gm000181	BUTTERNUT	Butternut	woodland:trees:intermediate
gm000182	NIGHTINGALE	Nightingale	woodland:birds:intermediate
gm000183	KESTREL	Kestrel	woodland:birds:intermediate
gm000184	WAXWING	Waxwing	woodland:birds:intermediate
gm000185	SAPSUCKER	Sapsucker	woodland:birds:intermediate
gm000186	FLYCATCHER	Flycatcher	woodland:birds:intermediate
gm000187	TREECREEPER	Treecreeper	woodland:birds:intermediate
SHA256	65393cb62e9da1d4a71fcaef72a2d3ff109e4e06ab727530db997f26d002f8a8
"""

    val pageMapping: Map<BookPageAddress, BookPageAddress> = pins.associate {
        BookPageAddress(LEGACY_BOOK_ID, it.legacyId) to BookPageAddress(BOOK_ID, it.id)
    }
}
