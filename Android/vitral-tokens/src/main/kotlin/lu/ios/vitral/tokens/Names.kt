package lu.ios.vitral.tokens

import androidx.compose.ui.graphics.Color

/**
 * A name's two letters: the first of each of its first two words, upper case. What tells
 * "Highway to Hell" (HT) from "Hells Bells" (HB) on a small disc.
 */
public fun initialsOf(name: String): String = name.split(' ')
    .filter { it.isNotEmpty() }
    .take(2)
    .joinToString("") { String(Character.toChars(it.codePointAt(0))) }
    .uppercase(java.util.Locale.ROOT)

/** The colours [stableColorFor] picks from: nothing grey, which would read as "no colour". */
public val VitralColors.stablePalette: List<Color>
    get() = listOf(washTeal, washViolet, washPink, washAmber, washGreen, accent, counterAccent)

/**
 * A colour for [name], the same one every time, on every device, on Android and iOS, so a thing
 * with no picture (a band, a person, a project) is still known by its colour at a glance.
 */
public fun VitralColors.stableColorFor(name: String, palette: List<Color> = stablePalette): Color =
    if (palette.isEmpty()) inkMuted else palette[stableIndex(name, palette.size)]

/** FNV-1a over the name's UTF-8 bytes, as the Swift library hashes it. */
internal fun stableIndex(name: String, count: Int): Int =
    (name.encodeToByteArray().fold(0xCBF29CE484222325UL) { hash, byte -> (hash xor byte.toUByte().toULong()) * 0x100000001B3UL } % count.toULong()).toInt()
