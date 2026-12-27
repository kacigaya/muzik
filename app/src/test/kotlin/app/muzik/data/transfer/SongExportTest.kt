package app.muzik.data.transfer

import app.muzik.data.model.Track
import org.jaudiotagger.audio.mp4.Mp4FileReader
import org.jaudiotagger.tag.FieldKey
import org.jaudiotagger.tag.mp4.field.Mp4TagCoverField
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SongExportTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun writesM4aTagsAndCoverArt() {
        val file = temp.newFile("song.m4a")
        resource("silence.m4a").use { input -> file.outputStream().use { input.copyTo(it) } }
        val track = Track("aaaaaaaaaa1", "Test title", "Test artist", "Test album", null, 1)
        val cover = resource("cover.jpg").use { it.readBytes() }
        writeM4aTags(file, track, cover)
        val tag = Mp4FileReader().read(file).tag
        assertEquals(track.title, tag.getFirst(FieldKey.TITLE))
        assertEquals(track.artist, tag.getFirst(FieldKey.ARTIST))
        assertEquals(track.album, tag.getFirst(FieldKey.ALBUM))
        val image = tag.getFields(FieldKey.COVER_ART).single() as Mp4TagCoverField
        assertArrayEquals(cover, image.data)
    }

    @Test
    fun makesTheSuggestedNameSafeForASharedFile() {
        val track = Track("aaaaaaaaaa1", "Disc/One: Song", "Name\\Alias", null, null, 1)
        assertEquals("Disc_One_ Song - Name_Alias.m4a", exportFilename(track))
    }

    private fun resource(name: String) = checkNotNull(javaClass.getResourceAsStream("/export/$name"))
}
