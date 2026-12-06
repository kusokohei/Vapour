package com.vapour.data

import kotlin.random.Random

/**
 * Deterministic demo catalogue, seed 42.
 *
 * The product asks for 205 planned titles and also for populated Watching,
 * Completed and Dropped tabs. Those counts sum to 265, so the catalogue holds
 * 205 PLANNED + 12 WATCHING + 40 COMPLETED + 8 DROPPED. Planned reaches exactly
 * 205 items, which is the library's acceptance criterion.
 */
object DemoData {

    private const val TOTAL = 265

    private val baseTitles = listOf(
        "Frieren: Beyond Journey's End",
        "Attack on Titan",
        "Fullmetal Alchemist: Brotherhood",
        "Steins;Gate",
        "Gintama",
        "Hunter x Hunter",
        "One Piece",
        "Naruto Shippuden",
        "Bleach",
        "Death Note",
        "Code Geass",
        "Cowboy Bebop",
        "Monster",
        "Vinland Saga",
        "Mob Psycho 100",
        "One Punch Man",
        "Demon Slayer",
        "Jujutsu Kaisen",
        "Chainsaw Man",
        "Spy x Family",
        "My Hero Academia",
        "Haikyu!!",
        "Your Lie in April",
        "Clannad: After Story",
        "Anohana",
        "A Silent Voice",
        "Your Name",
        "Weathering with You",
        "Princess Mononoke",
        "Spirited Away",
        "Nausicaa of the Valley of the Wind",
        "Grave of the Fireflies",
        "Akira",
        "Ghost in the Shell",
        "Neon Genesis Evangelion",
        "Serial Experiments Lain",
        "Perfect Blue",
        "Paprika",
        "Millennium Actress",
        "Tokyo Godfathers",
        "Redline",
        "Sword of the Stranger",
        "Samurai Champloo",
        "Rurouni Kenshin",
        "Yu Yu Hakusho",
        "Dragon Ball Z",
        "Dragon Ball Super",
        "JoJo's Bizarre Adventure",
        "Berserk",
        "Claymore",
        "Black Lagoon",
        "Psycho-Pass",
        "Terror in Resonance",
        "Erased",
        "Parasyte: The Maxim",
        "Tokyo Ghoul",
        "Akame ga Kill!",
        "Re:Zero",
        "Konosuba",
        "Overlord",
        "Saga of Tanya the Evil",
        "Mushoku Tensei",
        "That Time I Got Reincarnated as a Slime",
        "No Game No Life",
        "Fate/Zero",
        "Fate/stay night: Unlimited Blade Works",
        "The Garden of Sinners",
        "Violet Evergarden",
        "Sound! Euphonium",
        "K-On!",
        "Toradora!",
        "Horimiya",
        "Fruits Basket",
        "Ouran High School Host Club",
        "Skip and Loafer",
        "Bocchi the Rock!",
        "Kaguya-sama: Love Is War",
        "Oshi no Ko",
        "The Apothecary Diaries",
        "Raven of the Inner Palace",
        "Ranking of Kings",
        "Made in Abyss",
        "Land of the Lustrous",
        "Girls' Last Tour",
        "March Comes in Like a Lion",
        "Ping Pong the Animation",
        "Chihayafuru",
        "Yuri!!! on Ice",
        "Run with the Wind",
        "Blue Lock",
        "Ace of the Diamond",
        "Kuroko's Basketball",
        "Hajime no Ippo",
        "Megalo Box",
        "Carole & Tuesday",
        "Given",
        "Nana",
        "Beck: Mongolian Chop Squad",
        "Kids on the Slope",
        "Space Dandy",
        "Samurai 7",
        "Afro Samurai",
        "Trigun",
        "Outlaw Star",
        "Legend of the Galactic Heroes",
        "Mobile Suit Gundam: Iron-Blooded Orphans",
        "Gurren Lagann",
        "Eureka Seven",
        "FLCL",
        "Dennou Coil",
        "Summer Wars",
        "The Girl Who Leapt Through Time",
        "Wolf Children",
        "The Boy and the Beast",
        "Belle",
        "Suzume",
        "The Tale of the Princess Kaguya",
        "Whisper of the Heart",
        "Only Yesterday",
        "Pom Poko",
    )

    private val genrePool = listOf(
        "Action", "Adventure", "Comedy", "Drama", "Fantasy",
        "Sci-Fi", "Slice of Life", "Mystery", "Romance", "Supernatural",
        "Thriller", "Sports", "Music", "Horror", "Psychological",
        "Historical", "Mecha", "Isekai",
    )

    private val tagPool = listOf(
        "Coming of Age", "Ensemble Cast", "Found Family", "Time Skip",
        "Tournament Arc", "Unreliable Narrator", "Slow Burn", "World Building",
        "Anti-Hero", "Chosen One", "Training Arc", "Court Intrigue",
        "Cyberpunk", "Time Loop", "Grief", "Redemption", "Rivalry",
        "Political Drama", "Road Trip", "Cooking", "Idol Culture",
        "Military", "Mythology", "Post-Apocalypse", "School Life",
        "Workplace", "Superpowers", "Detective", "Magic System",
    )

    private val studioPool = listOf(
        "MAPPA", "ufotable", "Wit Studio", "Kyoto Animation", "Bones",
        "Madhouse", "Production I.G", "CloverWorks", "A-1 Pictures",
        "Trigger", "Science SARU", "Shaft", "David Production",
        "Studio Ghibli", "J.C.Staff", "Sunrise", "Pierrot",
        "Toei Animation", "Doga Kobo", "P.A. Works", "Studio Bind",
        "Liden Films", "Troyca", "White Fox",
    )

    private val sourcePool = listOf(
        "Manga", "Light novel", "Original", "Visual novel", "Web manga", "Game",
    )

    private val seasonNames = listOf("Winter", "Spring", "Summer", "Fall")

    private val formats = listOf(
        "TV", "TV", "TV", "TV", "TV", "TV", "TV", "TV",
        "Movie", "ONA", "OVA", "Special",
    )

    private val openings = listOf(
        "{title} opens on a fragile peace that nobody on screen is ready to defend.",
        "When a routine job goes wrong, the cast of {title} is forced into a conflict they spent years avoiding.",
        "{title} follows a stubborn newcomer who discovers that the city's oldest stories are still being written.",
        "In a world shaped by {genre}, {title} turns a small betrayal into a city-wide reckoning.",
        "{title} begins with a reunion, a missing record and a promise that should have stayed buried.",
        "After a quiet season, the people of {title} are pulled into a mystery that reaches back three generations.",
        "{title} is a patient study of ambition, told through the people who mistake patience for weakness.",
        "An ordinary week in {title} becomes the hinge for everything that follows.",
        "{title} sets its first act in a rain-soaked district where every favor has a price.",
        "A single overheard conversation sets {title} in motion, and nobody involved can undo it.",
    )

    private val middles = listOf(
        "As alliances shift, the smallest choices carry the heaviest consequences.",
        "The story keeps its focus on the people left behind by grand decisions.",
        "Old loyalties fracture while a new generation tries to build something that lasts.",
        "Every episode tightens the pressure without losing sight of the humor that keeps the cast human.",
        "Quiet character work gives way to set pieces that feel earned rather than staged.",
        "The world expands through detail: food, weather, work and the rituals people use to survive.",
        "Rivalries sharpen, but the writing refuses easy villains.",
        "A mystery at the center of the season refuses to resolve on anyone's schedule.",
    )

    private val closings = listOf(
        "By the final act, the question is no longer who wins, but what is worth keeping.",
        "The result is a confident, patient story that rewards attention.",
        "It ends on a note of hard-won calm, with the door left slightly open.",
        "Nothing is reset, and that is the point.",
        "The final image lingers longer than the plot needs it to, and the story is better for it.",
    )

    val animes: List<Anime> = build()

    private fun build(): List<Anime> {
        val rng = Random(42)
        val statusPlan = buildList {
            repeat(205) { add(WatchStatus.PLANNED) }
            repeat(12) { add(WatchStatus.WATCHING) }
            repeat(40) { add(WatchStatus.COMPLETED) }
            repeat(8) { add(WatchStatus.DROPPED) }
        }.shuffled(rng)

        val items = ArrayList<Anime>(TOTAL)
        for (i in 0 until TOTAL) {
            val base = baseTitles[i % baseTitles.size]
            val run = i / baseTitles.size
            val format = when {
                run == 0 -> formats[rng.nextInt(formats.size)]
                rng.nextInt(7) == 0 -> "ONA"
                else -> "TV"
            }
            val title = titleFor(base, run, format)
            val year = when (run) {
                0 -> 2016 + rng.nextInt(7)
                1 -> 2021 + rng.nextInt(4)
                else -> 2024 + rng.nextInt(3)
            }
            val season = seasonNames[rng.nextInt(seasonNames.size)] + " " + year
            val status = statusPlan[i]

            val genreCount = 2 + rng.nextInt(4)
            val genres = genrePool.shuffled(rng).take(genreCount)

            val tagCount = 6 + rng.nextInt(5)
            val pickedTags = tagPool.shuffled(rng).take(tagCount)
            var percent = 92 - rng.nextInt(8)
            val tags = pickedTags.map { name ->
                val tag = Tag(name = name, percent = percent)
                percent = (percent - (3 + rng.nextInt(5))).coerceAtLeast(3)
                tag
            }

            val studioCount = 2 + rng.nextInt(4)
            val studios = studioPool.shuffled(rng).take(studioCount)

            val episodes = when (format) {
                "Movie" -> 1
                "OVA" -> 1 + rng.nextInt(4)
                "ONA" -> 5 + rng.nextInt(20)
                "Special" -> 1 + rng.nextInt(3)
                else -> 10 + rng.nextInt(15)
            }

            val progress = when (status) {
                WatchStatus.PLANNED -> 0
                WatchStatus.WATCHING -> if (episodes > 1) 1 + rng.nextInt(episodes - 1) else 1
                WatchStatus.COMPLETED -> episodes
                WatchStatus.DROPPED -> 1 + rng.nextInt((episodes / 2).coerceAtLeast(1))
            }

            val episodeLength = if (format == "Movie") {
                "1 hr " + (48 + rng.nextInt(28)) + " min"
            } else {
                "" + (22 + rng.nextInt(4)) + " min"
            }

            val score = (61 + rng.nextInt(33)) / 10.0
            val members = 12_000 + rng.nextInt(1_888_000)

            val rankCount = rng.nextInt(5)
            val rankSlots = listOf(
                Triple(true, false, "All time"),
                Triple(true, false, "2026"),
                Triple(false, true, "All time"),
                Triple(false, true, "2026"),
            )
            val ranks = rankSlots.shuffled(rng).take(rankCount).map { slot ->
                Rank(
                    place = "#" + (1 + rng.nextInt(1800)),
                    rated = slot.first,
                    popular = slot.second,
                    scope = slot.third,
                )
            }

            val opening = openings[rng.nextInt(openings.size)]
                .replace("{title}", title)
                .replace("{genre}", genres.first().lowercase())
            val sentenceCount = 2 + rng.nextInt(2)
            val synopsis = listOf(
                opening,
                middles[rng.nextInt(middles.size)],
                closings[rng.nextInt(closings.size)],
            ).take(sentenceCount).joinToString(" ")

            val id = "vap-" + (i + 1).toString().padStart(3, '0')
            items += Anime(
                id = id,
                title = title,
                imageUrl = "https://picsum.photos/seed/$id/400/600",
                heroUrl = "https://picsum.photos/seed/$id-hero/1200/675",
                format = format,
                year = year,
                episodes = episodes,
                episodeLength = episodeLength,
                season = season,
                source = sourcePool[rng.nextInt(sourcePool.size)],
                country = if (rng.nextInt(20) == 0) "China" else "Japan",
                score = score,
                scoreLabel = scoreLabel(score),
                popularity = "#" + (1 + rng.nextInt(9500)),
                members = members,
                ranks = ranks,
                synopsis = synopsis,
                genres = genres,
                tags = tags,
                studios = studios,
                status = status,
                progress = progress,
                addedAt = 1_780_000_000_000L - i * 7_200_000L - rng.nextInt(3_600_000),
            )
        }
        normalizeWatching(items, rng)
        return items
    }

    /** A movie cannot be "3 of 1 episodes"; keep Watching on multi-episode titles. */
    private fun normalizeWatching(items: MutableList<Anime>, rng: Random) {
        val invalid = items.indices.filter {
            items[it].status == WatchStatus.WATCHING && items[it].episodes < 2
        }
        if (invalid.isEmpty()) return

        val replacements = items.indices.filter {
            items[it].status == WatchStatus.PLANNED && items[it].episodes >= 2
        }.toMutableList()

        for (index in invalid) {
            if (replacements.isEmpty()) break
            val replacementIndex = replacements.removeAt(0)
            val planned = items[index]
            val watching = items[replacementIndex]
            items[index] = planned.copy(status = WatchStatus.PLANNED, progress = 0)
            items[replacementIndex] = watching.copy(
                status = WatchStatus.WATCHING,
                progress = 1 + rng.nextInt(watching.episodes - 1),
            )
        }
    }

    private fun titleFor(base: String, run: Int, format: String): String = when {
        run == 0 -> base
        format == "TV" || format == "ONA" -> base + if (run == 1) " - Season 2" else " - Final Season"
        else -> base + if (run == 1) " - The Movie" else " - Special Edition"
    }

    private fun scoreLabel(score: Double): String = when {
        score >= 8.5 -> "Excellent"
        score >= 8.0 -> "Great"
        score >= 7.5 -> "Very good"
        score >= 7.0 -> "Good"
        score >= 6.5 -> "Fine"
        else -> "Mixed"
    }
}