package com.ezeyway.shared

import com.ezeyway.shared.platform.parseUploadResponseUrl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UploadResponseParserTest {
    @Test
    fun http201CreatedWithUrlSucceeds() {
        val result = parseUploadResponseUrl(
            statusCode = 201,
            body = """{"url":"http://127.0.0.1:8000/media/offers/test.jpg","image_url":"http://127.0.0.1:8000/media/offers/test.jpg"}"""
        )
        assertTrue(result.isSuccess)
        assertEquals("http://127.0.0.1:8000/media/offers/test.jpg", result.getOrNull())
    }

    @Test
    fun http200And201WithAlternateKeysSucceed() {
        val r1 = parseUploadResponseUrl(201, """{"data":{"image_url":"https://ezeyway.com/media/offers/a.png"}}""")
        assertTrue(r1.isSuccess)
        assertEquals("https://ezeyway.com/media/offers/a.png", r1.getOrNull())

        val r2 = parseUploadResponseUrl(200, """{"file_url":"https://ezeyway.com/media/offers/b.webp"}""")
        assertTrue(r2.isSuccess)
        assertEquals("https://ezeyway.com/media/offers/b.webp", r2.getOrNull())
    }

    @Test
    fun relativePathPrependsLocalBaseOrigin() {
        val r = parseUploadResponseUrl(
            statusCode = 201,
            body = """{"path":"/media/test.jpg"}""",
            baseOrigin = "http://127.0.0.1:8000"
        )
        assertTrue(r.isSuccess)
        assertEquals("http://127.0.0.1:8000/media/test.jpg", r.getOrNull())

        val arr = parseUploadResponseUrl(
            statusCode = 201,
            body = """{"images":["/media/offers/photo.jpg"]}""",
            baseOrigin = "http://localhost:8000"
        )
        assertTrue(arr.isSuccess)
        assertEquals("http://localhost:8000/media/offers/photo.jpg", arr.getOrNull())
    }

    @Test
    fun http400And500ReturnFailureWithDetail() {
        val r = parseUploadResponseUrl(400, """{"detail":"Unsupported image format."}""")
        assertTrue(r.isFailure)
        assertEquals("Unsupported image format.", r.exceptionOrNull()?.message)

        val missing = parseUploadResponseUrl(201, """{"status":"ok"}""")
        assertTrue(missing.isFailure)
        assertTrue(missing.exceptionOrNull()?.message?.contains("Body:") == true)
    }
}
