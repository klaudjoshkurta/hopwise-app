package com.klaudjoshkurta.hopwise.utils

import android.net.Uri
import kotlin.random.Random

/**
 * Avatars come from DiceBear's "Lorelei" style by Lisa Wischofsky (CC0 1.0). An avatar is just a
 * seed: the profile stores it, and the same seed always draws the same face. Images are fetched
 * from the DiceBear API and kept in the image cache, so a seen avatar also shows offline.
 *
 * Only the seed is sent, never the user's name. Seeds from older versions of the app ("felix",
 * "luna", …) are ordinary seeds and still draw the same faces.
 */
object Avatars {

    /** How many avatars the picker offers at a time. */
    const val CHOICES = 12

    private const val SEED_LENGTH = 10
    private const val SEED_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"

    /** The PNG for [seed], [sizePx] pixels square. */
    fun url(seed: String, sizePx: Int = 256): String =
        "https://api.dicebear.com/9.x/lorelei/png?seed=${Uri.encode(seed)}&size=$sizePx"

    /** A new random seed. */
    fun randomSeed(): String = buildString(SEED_LENGTH) {
        repeat(SEED_LENGTH) { append(SEED_ALPHABET[Random.nextInt(SEED_ALPHABET.length)]) }
    }

    /** [count] new random seeds. */
    fun randomSeeds(count: Int): List<String> = List(count) { randomSeed() }
}
