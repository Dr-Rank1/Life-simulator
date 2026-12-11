package com.maisha.game.domain

import com.maisha.game.data.model.Character
import kotlin.random.Random

/**
 * Pure-Kotlin deterministic random source seeded per life.
 *
 * All stochastic domain decisions route through [GameRandom] so a saved
 * `(rngSeed, rngDrawCount)` pair resumes the exact same sequence across app restarts,
 * and identical seeds with identical player choices replay identically.
 */
interface GameRandom {
    val seed: Long
    val drawCount: Long

    fun nextLong(): Long
    fun nextInt(): Int
    fun nextInt(until: Int): Int
    fun nextInt(from: Int, until: Int): Int
    fun nextFloat(): Float
    fun nextDouble(): Double
    fun nextDouble(from: Double, until: Double): Double
    fun nextBoolean(): Boolean

    /** Deterministic RFC-4122 v4 UUID string advancing this stream cleanly. */
    fun nextUuid(): String {
        val msb = (nextLong() and -0xF001L) or 0x4000L
        val lsb = (nextLong() and 0x3FFFFFFFFFFFFFFFL) or Long.MIN_VALUE
        return buildString(36) {
            appendHex(this, (msb ushr 32) and 0xFFFFFFFFL, 8)
            append('-')
            appendHex(this, (msb ushr 16) and 0xFFFFL, 4)
            append('-')
            appendHex(this, msb and 0xFFFFL, 4)
            append('-')
            appendHex(this, (lsb ushr 48) and 0xFFFFL, 4)
            append('-')
            appendHex(this, lsb and 0xFFFFFFFFFFFFL, 12)
        }
    }

    /**
     * Bridges into [kotlin.random.Random] for data-layer pools (`NamePool`, `AvatarConfig`, etc.)
     * while advancing this [GameRandom]'s [drawCount] deterministically.
     */
    fun asKotlinRandom(): Random = GameRandomAdapter(this)

    companion object {
        fun seeded(seed: Long, initialDrawCount: Long = 0L): GameRandom =
            SeededGameRandom(seed = seed, initialDrawCount = initialDrawCount.coerceAtLeast(0L))

        fun forCharacter(character: Character): GameRandom =
            SeededGameRandom(
                seed = resolvedSeedFor(character),
                initialDrawCount = character.rngDrawCount.coerceAtLeast(0L)
            )

        fun resolvedSeedFor(character: Character): Long =
            if (character.rngSeed != 0L) character.rngSeed else fallbackSeed(character)

        fun fallbackSeed(character: Character): Long {
            var h = 0x517cc1b727220a95L
            for (ch in character.name) {
                h = (h * 31L) xor ch.code.toLong()
            }
            h = (h * 31L) xor character.birthYear.toLong()
            for (ch in character.birthCountryCode) {
                h = (h * 31L) xor ch.code.toLong()
            }
            h = (h * 31L) xor character.gender.ordinal.toLong()
            val mixed = mix64(h)
            return if (mixed != 0L) mixed else 0x6A09E667F3BCC909L
        }

        fun randomNonZeroSeed(): Long {
            var s: Long
            do {
                s = Random.Default.nextLong()
            } while (s == 0L)
            return s
        }

        fun unseeded(): GameRandom = UnseededGameRandom

        /** Stamps updated [drawCount] and resolved [seed] onto [character] if standalone. */
        fun stamp(character: Character, rng: GameRandom): Character =
            if (rng is SeededGameRandom) {
                character.copy(rngSeed = rng.seed, rngDrawCount = rng.drawCount)
            } else {
                character
            }

        private const val GOLDEN_GAMMA: Long = -7046029254386353131L // 0x9E3779B97F4A7C15L

        internal fun mix64(input: Long): Long {
            var z = input
            z = (z xor (z ushr 30)) * -4658895280553007687L
            z = (z xor (z ushr 27)) * -7723592293110705685L
            return z xor (z ushr 31)
        }

        private fun appendHex(sb: StringBuilder, value: Long, digits: Int) {
            for (shift in (digits - 1) * 4 downTo 0 step 4) {
                val nibble = ((value ushr shift) and 0xFL).toInt()
                sb.append(HEX_CHARS[nibble])
            }
        }

        private val HEX_CHARS = charArrayOf(
            '0', '1', '2', '3', '4', '5', '6', '7',
            '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'
        )
    }
}

/**
 * Counter-mode SplitMix64 PRNG: restoring `(seed, initialDrawCount)` is O(1) with
 * zero warmup iterations and produces bit-identical output across all JVM/Android versions.
 */
class SeededGameRandom(
    override val seed: Long,
    initialDrawCount: Long = 0L
) : GameRandom {

    override var drawCount: Long = initialDrawCount.coerceAtLeast(0L)
        private set

    override fun nextLong(): Long {
        drawCount += 1L
        return GameRandom.mix64(seed + drawCount * -7046029254386353131L)
    }

    override fun nextInt(): Int = (nextLong() ushr 32).toInt()

    override fun nextInt(until: Int): Int {
        require(until > 0) { "until must be positive: $until" }
        val raw = ((nextLong() ushr 1) and 0x7FFFFFFFL).toInt()
        return raw % until
    }

    override fun nextInt(from: Int, until: Int): Int {
        require(until > from) { "Invalid int range [$from, $until)" }
        val span = until.toLong() - from.toLong()
        if (span <= Int.MAX_VALUE) {
            return from + nextInt(span.toInt())
        }
        val bits = nextLong() ushr 1
        return (from.toLong() + (bits % span)).toInt()
    }

    override fun nextFloat(): Float = ((nextLong() ushr 40).toInt()) * FLOAT_UNIT

    override fun nextDouble(): Double = ((nextLong() ushr 11).toDouble()) * DOUBLE_UNIT

    override fun nextDouble(from: Double, until: Double): Double {
        require(until > from) { "Invalid double range [$from, $until)" }
        return from + nextDouble() * (until - from)
    }

    override fun nextBoolean(): Boolean = (nextLong() and 1L) != 0L

    private companion object {
        private const val FLOAT_UNIT = 1.0f / (1 shl 24)
        private const val DOUBLE_UNIT = 1.0 / (1L shl 53)
    }
}

private object UnseededGameRandom : GameRandom {
    override val seed: Long = 0L
    override val drawCount: Long = 0L

    override fun nextLong(): Long = Random.Default.nextLong()
    override fun nextInt(): Int = Random.Default.nextInt()
    override fun nextInt(until: Int): Int = Random.Default.nextInt(until)
    override fun nextInt(from: Int, until: Int): Int = Random.Default.nextInt(from, until)
    override fun nextFloat(): Float = Random.Default.nextFloat()
    override fun nextDouble(): Double = Random.Default.nextDouble()
    override fun nextDouble(from: Double, until: Double): Double = Random.Default.nextDouble(from, until)
    override fun nextBoolean(): Boolean = Random.Default.nextBoolean()
}

private class GameRandomAdapter(private val source: GameRandom) : Random() {
    override fun nextBits(bitCount: Int): Int =
        if (bitCount == 0) 0 else (source.nextLong() ushr (64 - bitCount)).toInt()

    override fun nextInt(): Int = source.nextInt()
    override fun nextInt(until: Int): Int = source.nextInt(until)
    override fun nextInt(from: Int, until: Int): Int = source.nextInt(from, until)
    override fun nextBoolean(): Boolean = source.nextBoolean()
    override fun nextFloat(): Float = source.nextFloat()
    override fun nextDouble(): Double = source.nextDouble()
    override fun nextDouble(from: Double, until: Double): Double = source.nextDouble(from, until)
    override fun nextLong(): Long = source.nextLong()
}

fun <T> List<T>.pickRandom(rng: GameRandom): T {
    if (isEmpty()) throw NoSuchElementException("Collection is empty.")
    return this[rng.nextInt(size)]
}

fun <T> List<T>.pickRandomOrNull(rng: GameRandom): T? =
    if (isEmpty()) null else this[rng.nextInt(size)]

fun <T> Collection<T>.pickRandomOrNull(rng: GameRandom): T? {
    if (isEmpty()) return null
    val list = if (this is List<T>) this else toList()
    return list[rng.nextInt(list.size)]
}

fun <T> Iterable<T>.shuffledWith(rng: GameRandom): List<T> {
    val result = toMutableList()
    for (i in result.lastIndex downTo 1) {
        val j = rng.nextInt(i + 1)
        val tmp = result[i]
        result[i] = result[j]
        result[j] = tmp
    }
    return result
}
