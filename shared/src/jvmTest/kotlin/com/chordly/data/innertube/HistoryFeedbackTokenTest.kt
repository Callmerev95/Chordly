package com.chordly.data.innertube

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Feedback tokens on history rows may live behind nested command executors. */
class HistoryFeedbackTokenTest {

    private fun row(videoId: String, items: String) = """
        { "musicResponsiveListItemRenderer": {
          "playlistItemData": { "videoId": "$videoId" },
          "flexColumns": [
            { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Song $videoId" } ] } } },
            { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Artist" } ] } } }
          ],
          "menu": { "menuRenderer": { "items": [ $items ] } }
        } }"""

    @Test
    fun `nested command executor token is read for remove from history`() {
        val page = Json.parseToJsonElement(
            """{ "contents": [ ${row(
                "vid00000001",
                """
                { "toggleMenuServiceItemRenderer": {
                    "icon": { "iconType": "LIKE" },
                    "defaultServiceEndpoint": { "feedbackEndpoint": { "feedbackToken": "toggle-token" } }
                  } },
                { "menuServiceItemRenderer": {
                    "icon": { "iconType": "REMOVE_FROM_HISTORY" },
                    "serviceEndpoint": { "commandExecutorCommand": { "commands": [
                      { "feedbackEndpoint": { "feedbackToken": "nested-token" } }
                    ] } }
                  } }
                """,
            ) } ] }""",
        )
        val song = InnertubeParser.collectSongsDeep(page).single()
        assertEquals("nested-token", song.feedbackToken)
    }

    @Test
    fun `legacy delete service endpoint token is still read`() {
        val page = Json.parseToJsonElement(
            """{ "contents": [ ${row(
                "vid00000002",
                """
                { "menuServiceItemRenderer": {
                    "icon": { "iconType": "DELETE" },
                    "serviceEndpoint": { "feedbackEndpoint": { "feedbackToken": "legacy-token" } }
                  } }
                """,
            ) } ] }""",
        )
        assertEquals("legacy-token", InnertubeParser.collectSongsDeep(page).single().feedbackToken)
    }

    @Test
    fun `non history actions never supply a token`() {
        val page = Json.parseToJsonElement(
            """{ "contents": [ ${row(
                "vid00000003",
                """
                { "menuServiceItemRenderer": {
                    "defaultIcon": { "iconType": "ADD_TO_PLAYLIST" },
                    "serviceEndpoint": { "feedbackEndpoint": { "feedbackToken": "wrong-token" } }
                  } }
                """,
            ) } ] }""",
        )
        assertNull(InnertubeParser.collectSongsDeep(page).single().feedbackToken)
    }

    @Test
    fun `podcast multi-row item also keeps its feedback token`() {
        val page = Json.parseToJsonElement(
            """
            { "contents": [ { "musicMultiRowListItemRenderer": {
              "onTap": { "watchEndpoint": { "videoId": "ep000000001" } },
              "title": { "runs": [ { "text": "Episode" } ] },
              "secondTitle": { "runs": [ { "text": "Show" } ] },
              "menu": { "menuRenderer": { "items": [
                { "menuServiceItemRenderer": {
                  "defaultIcon": { "iconType": "REMOVE_FROM_HISTORY" },
                  "serviceEndpoint": { "commandExecutorCommand": { "commands": [
                    { "feedbackEndpoint": { "feedbackToken": "episode-token" } }
                  ] } }
                } }
              ] } }
            } } ] }
            """,
        )
        val song = InnertubeParser.collectSongsDeep(page).single()
        assertEquals("episode-token", song.feedbackToken)
    }
}
