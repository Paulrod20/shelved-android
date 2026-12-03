package com.paulrod.shelved.data.model

private const val StandardCoverSize = "/t_cover_big/"
private const val RetinaCoverSize = "/t_cover_big_2x/"

/**
 * IGDB's `t_cover_big` is only 264x374, which looks soft on large cards on high-density screens.
 * Games saved before the Worker switched sizes still store the small URL, so upgrade at display time.
 */
fun sharpIgdbCoverUrl(url: String): String = url.replace(StandardCoverSize, RetinaCoverSize)
