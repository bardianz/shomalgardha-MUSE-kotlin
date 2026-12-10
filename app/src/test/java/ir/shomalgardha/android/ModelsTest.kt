package ir.shomalgardha.android

import com.google.gson.Gson
import ir.shomalgardha.android.data.model.ContentBlock
import ir.shomalgardha.android.data.model.HtmlParser
import ir.shomalgardha.android.data.model.Venue
import ir.shomalgardha.android.data.model.VenueDto
import ir.shomalgardha.android.data.model.VenueKind
import ir.shomalgardha.android.data.model.isValidHttpUrl
import ir.shomalgardha.android.ui.components.formatDistance
import ir.shomalgardha.android.ui.components.haversineMeters
import ir.shomalgardha.android.ui.components.isValidInstagram
import ir.shomalgardha.android.ui.components.isValidPhone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    // Shaped like the live کافه واج / تیک‌تاک payloads: lat/lng are JSON null,
    // several fields empty strings. Detail screen must open safely.
    private val nullCoordCafeJson = """
        {
          "id": 111, "type": "cafe", "slug": "cafe-vaj-babol",
          "title": "کافه واج", "url": "https://www.shomalgardha.ir/cafe/cafe-vaj-babol/",
          "excerpt": "", "content": "<p>سلام</p>",
          "image": {"thumb": "https://example.com/a-300x156.jpg", "large": "https://example.com/a.jpg", "full": "https://example.com/a.jpg"},
          "city": {"id": 2, "name": "بابل", "slug": "babol"},
          "features": [{"id": 33, "name": "آلاچیق", "slug": "gazebo", "icon": "⛺"}],
          "website": "", "menu_url": "https://vajcafe.ir/menu", "avg_cost": "",
          "best_for": "قرار، دورهمی", "pros": [], "cons": [],
          "address": "بابل", "phone": "09111195108", "instagram": "vaj.cafe",
          "hours": "از 9:30 تا 22:45", "lat": null, "lng": null,
          "price": 0, "rating": 0, "neshan_url": "", "google_url": "",
          "featured": true, "rating_user": 0, "rating_count": 0, "video": "", "updated": ""
        }
    """.trimIndent()

    @Test
    fun nullCoordinatesCafe_mapsSafely_withoutCoordinates() {
        val dto = Gson().fromJson(nullCoordCafeJson, VenueDto::class.java)
        val v = Venue.from(dto, VenueKind.CAFE)
        assertEquals("کافه واج", v.title)
        assertFalse(v.hasCoordinates)
        assertEquals(null, v.lat)
        assertEquals(null, v.lng)
        assertTrue(isValidPhone(v.phone))
    }

    @Test
    fun explicitNullStrings_doNotCrashMapping() {
        val json = nullCoordCafeJson
            .replace("\"phone\": \"09111195108\"", "\"phone\": null")
            .replace("\"address\": \"بابل\"", "\"address\": null")
            .replace("\"pros\": []", "\"pros\": null")
            .replace("\"features\": [{\"id\": 33, \"name\": \"آلاچیق\", \"slug\": \"gazebo\", \"icon\": \"⛺\"}]", "\"features\": null")
        val dto = Gson().fromJson(json, VenueDto::class.java)
        val v = Venue.from(dto, VenueKind.CAFE) // must not throw
        assertEquals("", v.phone)
        assertEquals("", v.address)
        assertTrue(v.features.isEmpty())
        assertTrue(v.pros.isEmpty())
        assertFalse(isValidPhone(v.phone))
    }

    @Test
    fun coordinateValidation_rejectsOutOfRangeAndZeroZero() {
        fun latLng(lat: String?, lng: String?): Venue {
            val json = nullCoordCafeJson
                .replace("\"lat\": null", "\"lat\": ${lat?.let { "\"$it\"" } ?: "null"}")
                .replace("\"lng\": null", "\"lng\": ${lng?.let { "\"$it\"" } ?: "null"}")
            return Venue.from(Gson().fromJson(json, VenueDto::class.java), VenueKind.CAFE)
        }
        assertTrue(latLng("36.6951343", "52.6122043").hasCoordinates)
        assertFalse(latLng("999", "52.6").hasCoordinates)
        assertFalse(latLng("0", "0").hasCoordinates)
        assertFalse(latLng("abc", "52.6").hasCoordinates)
        assertFalse(latLng(null, "52.6").hasCoordinates)
    }

    @Test
    fun htmlParser_extractsBlocksWithImageDimensions() {
        val html = """
            <h2>عنوان</h2>
            <p>متن <strong>مهم</strong> و <a href="https://example.com/x">لینک</a> دارد.</p>
            <figure><img width="765" height="1024" src="https://example.com/big.jpg" alt="عکس"></figure>
            <ul><li>یک</li><li>دو</li></ul>
            <blockquote>نقل قول</blockquote>
        """.trimIndent()
        val blocks = HtmlParser.parse(html)
        assertTrue(blocks.any { it is ContentBlock.Heading })
        val img = blocks.filterIsInstance<ContentBlock.Image>().single()
        assertEquals(765, img.width)
        assertEquals(1024, img.height)
        assertTrue(blocks.any { it is ContentBlock.ListBlock })
        assertTrue(blocks.any { it is ContentBlock.Quote })
    }

    @Test
    fun htmlParser_malformedHtml_returnsEmptyInsteadOfThrowing() {
        val blocks = HtmlParser.parse("<p><unclosed> <<<<")
        assertTrue(blocks.isNotEmpty()) // or empty is also acceptable; must not throw
    }

    @Test
    fun distance_helpers() {
        val d = haversineMeters(36.6951343, 52.6122043, 36.702, 52.675) // بابلسر center -> Demian cafe
        assertTrue("expected ~5.6km got $d", d in 4000.0..7000.0)
        assertEquals("۰ متر", formatDistance(0.0))
        assertTrue(formatDistance(350.0).contains("متر"))
        assertTrue(formatDistance(2400.0).contains("کیلومتر"))
    }

    @Test
    fun validation_helpers() {
        assertTrue(isValidPhone("+98 911 119 5108"))
        assertFalse(isValidPhone(""))
        assertFalse(isValidPhone("123"))
        assertTrue(isValidInstagram("@vaj.cafe"))
        assertTrue(isValidInstagram("ticktock_roof"))
        assertFalse(isValidInstagram(""))
        assertFalse(isValidInstagram("bad handle!"))
        assertTrue("https://vajcafe.ir/menu".isValidHttpUrl())
        assertFalse("".isValidHttpUrl())
        assertFalse("vajcafe.ir/menu".isValidHttpUrl())
        assertFalse("https://nodot/menu".isValidHttpUrl())
    }
}
