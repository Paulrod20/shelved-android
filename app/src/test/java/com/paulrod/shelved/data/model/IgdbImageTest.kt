package com.paulrod.shelved.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class IgdbImageTest {
    @Test
    fun upgradesStandardCoverToRetinaSize() {
        assertEquals(
            "https://images.igdb.com/igdb/image/upload/t_cover_big_2x/co1wyy.jpg",
            sharpIgdbCoverUrl("https://images.igdb.com/igdb/image/upload/t_cover_big/co1wyy.jpg"),
        )
    }

    @Test
    fun leavesRetinaAndOtherUrlsUnchanged() {
        val retina = "https://images.igdb.com/igdb/image/upload/t_cover_big_2x/co1wyy.jpg"
        val other = "https://example.com/cover.jpg"

        assertEquals(retina, sharpIgdbCoverUrl(retina))
        assertEquals(other, sharpIgdbCoverUrl(other))
    }
}
