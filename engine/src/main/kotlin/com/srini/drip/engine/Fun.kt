package com.srini.drip.engine

import kotlin.math.atan2
import kotlin.math.roundToInt

/** Playful, stable names for colors: "Juicy Mango", "Sleepy Lagoon", "Velvet Plum". */
object ColorNames {

    private val families: List<Pair<String, List<String>>> = listOf(
        "red" to listOf("Cherry", "Ruby", "Tomato", "Poppy", "Ladybug", "Strawberry"),
        "orange" to listOf("Mango", "Tangerine", "Apricot", "Pumpkin", "Marigold", "Papaya"),
        "yellow" to listOf("Lemon", "Sunflower", "Banana", "Honey", "Buttercup", "Custard"),
        "lime" to listOf("Lime", "Kiwi", "Pistachio", "Matcha", "Sprout", "Pear"),
        "green" to listOf("Fern", "Jade", "Clover", "Basil", "Mint", "Moss"),
        "teal" to listOf("Lagoon", "Peacock", "Reef", "Seafoam", "Mermaid", "Spruce"),
        "blue" to listOf("Ocean", "Denim", "Bluebird", "Cornflower", "Puddle", "Sapphire"),
        "indigo" to listOf("Twilight", "Galaxy", "Blueberry", "Ink", "Nightfall"),
        "purple" to listOf("Plum", "Grape", "Violet", "Lilac", "Orchid", "Lavender"),
        "pink" to listOf("Bubblegum", "Rose", "Flamingo", "Peony", "Candyfloss", "Blossom"),
        "brown" to listOf("Cocoa", "Toffee", "Caramel", "Hazelnut", "Mocha", "Gingerbread"),
        "grey" to listOf("Pebble", "Fog", "Storm", "Slate", "Cloud"),
    )
    private val light = listOf("Soft", "Dreamy", "Whipped", "Misty", "Sleepy", "Pastel", "Fluffy")
    private val dark = listOf("Deep", "Midnight", "Velvet", "Moody", "Smoky", "Secret")
    private val vivid = listOf("Zesty", "Electric", "Juicy", "Bold", "Popping", "Wild", "Sparkly")
    private val calm = listOf("Cozy", "Happy", "Calm", "Sunny", "Lazy", "Breezy", "Humble", "Jolly")

    /** Color family: red, orange, yellow, lime, green, teal, blue, indigo, purple, pink, brown or grey. */
    fun family(lab: Lab): String {
        val hue = (Math.toDegrees(atan2(lab.b, lab.a)) + 360.0) % 360.0
        // Boundaries measured on reference colors in CIELAB (e.g. sRGB red ≈ 40°, yellow ≈ 103°, blue ≈ 306°).
        return when {
            lab.chroma < 12 -> "grey"
            hue in 40.0..95.0 && lab.l < 55 && lab.chroma < 70 -> "brown"
            hue < 20 || hue >= 345 -> if (lab.l > 55) "pink" else "red"
            hue < 50 -> if (lab.l > 62 && lab.chroma < 70) "pink" else "red"
            hue < 80 -> "orange"
            hue < 112 -> "yellow"
            hue < 130 -> "lime"
            hue < 170 -> "green"
            hue < 235 -> "teal"
            hue < 312 -> if (lab.l < 25) "indigo" else "blue"
            else -> "purple"
        }
    }

    /** A colored circle emoji for a color (used in the share text instead of grading squares). */
    fun emoji(lab: Lab): String = when (family(lab)) {
        "red" -> "🔴" // red circle
        "orange" -> "🟠" // orange circle
        "yellow" -> "🟡" // yellow circle
        "lime", "green" -> "🟢" // green circle
        "teal" -> "🩵" // light blue heart
        "blue", "indigo" -> "🔵" // blue circle
        "purple" -> "🟣" // purple circle
        "pink" -> "🩷" // pink heart
        "brown" -> "🟤" // brown circle
        else -> if (lab.l > 60) "⚪" else "⚫" // white / black circle
    }

    fun nameFor(lab: Lab): String {
        val family = family(lab)
        val nouns = families.first { it.first == family }.second
        val adjectives = when {
            lab.l > 78 -> light
            lab.l < 40 -> dark
            lab.chroma > 60 -> vivid
            else -> calm
        }
        // Stable per color: the same mix always gets the same name.
        val h = (lab.l.roundToInt() * 31 + lab.a.roundToInt() * 17 + lab.b.roundToInt() * 7)
        val i = Math.floorMod(h, nouns.size)
        val j = Math.floorMod(h / 3, adjectives.size)
        return "${adjectives[j]} ${nouns[i]}"
    }
}

/** Little paint tidbits shown by the mascot and on the end-of-game cards. */
object PaintFacts {
    val all: List<String> = listOf(
        "Blue and yellow make green because each paint soaks up the light the other one reflects.",
        "Mixing all three primary paints makes a muddy brown, not black.",
        "A drop of white makes a \"tint\". A drop of black makes a \"shade\".",
        "Pink is really just red with lots of white!",
        "Opposite colors, like orange and blue, calm each other down toward brown.",
        "Brown isn't in the rainbow. It's a dark orange in disguise.",
        "Screens mix light: red + green = yellow. Paint mixes pigment: blue + yellow = green.",
        "Painters call how colorful a color is its \"chroma\".",
        "Your eyes have three kinds of color sensors, and your brain mixes the rest.",
        "Ultramarine blue was once worth more than gold. It was ground from a gemstone.",
        "The first synthetic dye, mauve, was discovered by accident in 1856.",
        "Black paint is strong: one drop can darken a whole glass.",
        "Fewer drops for the same color earns the thrifty bonus in the Daily.",
        "A color that matches perfectly makes the glass vanish. Look closely!",
        "Teal sits halfway between blue and green on the color wheel.",
        "Many painters mix greys from colors instead of black, for richer shadows.",
    )

    fun pick(seed: Long): String = all[Math.floorMod(seed, all.size.toLong()).toInt()]
}

/** Fun names and celebrations for daily streaks. */
object StreakTitles {
    fun title(days: Int): String = when {
        days <= 0 -> "Start a streak today"
        days < 3 -> "Warming up"
        days < 7 -> "On a roll"
        days < 14 -> "Hot streak"
        days < 30 -> "Paint machine"
        days < 100 -> "Color legend"
        else -> "Living rainbow"
    }

    /** Non-null on days worth a big celebration. */
    fun milestone(days: Int): String? = when (days) {
        3 -> "3 days in a row! You're on a roll."
        5 -> "5-day streak! High five."
        7 -> "A whole week of color!"
        10 -> "10 days! Double digits."
        14 -> "Two weeks strong!"
        21 -> "21 days: it's a habit now."
        30 -> "30 days! Color legend."
        50 -> "50 days! Unstoppable."
        100 -> "100 days! Living rainbow."
        else -> if (days > 100 && days % 50 == 0) "$days days! Incredible." else null
    }
}
