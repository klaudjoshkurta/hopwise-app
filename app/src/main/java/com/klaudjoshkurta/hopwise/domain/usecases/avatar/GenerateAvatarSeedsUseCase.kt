package com.klaudjoshkurta.hopwise.domain.usecases.avatar

import javax.inject.Inject
import kotlin.random.Random

/** Random DiceBear seeds for the avatar picker, same alphabet and length as Hopwise. */
class GenerateAvatarSeedsUseCase @Inject constructor() {

    operator fun invoke(count: Int = 1): List<String> = List(count) {
        buildString(SEED_LENGTH) {
            repeat(SEED_LENGTH) { append(SEED_ALPHABET[Random.nextInt(SEED_ALPHABET.length)]) }
        }
    }

    companion object {
        const val DEFAULT_STYLE = "lorelei"
        private const val SEED_LENGTH = 10
        private const val SEED_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"
    }
}