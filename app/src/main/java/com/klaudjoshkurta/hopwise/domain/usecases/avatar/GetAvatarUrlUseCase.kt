package com.klaudjoshkurta.hopwise.domain.usecases.avatar

import java.net.URLEncoder
import javax.inject.Inject

/** The one place that knows how a DiceBear URL is built. */
class GetAvatarUrlUseCase @Inject constructor() {

    operator fun invoke(seed: String, style: String = GenerateAvatarSeedsUseCase.DEFAULT_STYLE, sizePx: Int = 256): String {
        val encodedSeed = URLEncoder.encode(seed, "UTF-8") // java.net is plain Java, fine in the domain
        return "https://api.dicebear.com/$DICEBEAR_VERSION/$style/png?seed=$encodedSeed&size=$sizePx"
    }

    private companion object {
        const val DICEBEAR_VERSION = "11.x"
    }
}