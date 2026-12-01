package de.umstieg.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherJsonTest {
    private fun app(n: String, user: Long = 0) = AppKey("pkg.$n", "pkg.$n.Main", user)

    @Test
    fun roundTrip_keepsEverything() {
        val data = LauncherData(
            settings = LauncherSettings(columns = 5, rows = 7, iconRounding = 30, theme = ThemeMode.DARK, legacyBackground = LegacyBackground.DOMINANT),
            layout = HomeLayout(
                pages = listOf(
                    listOf(
                        Placed(0, 0, AppItem(app("a"))),
                        Placed(2, 1, FolderItem("f1", "Werkzeuge", listOf(app("b"), app("c", user = 10)))),
                    ),
                    listOf(Placed(4, 6, AppItem(app("d")))),
                ),
                dock = listOf(AppItem(app("e")), FolderItem("f2", "Ordner", listOf(app("f"), app("g")))),
            ),
            knownApps = setOf(app("a"), app("b"), app("c", 10), app("d"), app("e"), app("f"), app("g"), app("h")),
            initialized = true,
            defaultHintDismissed = true,
        )
        val text = LauncherJson.encode(data)
        assertTrue(text.contains("\"type\": \"folder\""))
        assertEquals(data, LauncherJson.decode(text))
    }

    @Test
    fun decodesExisting122LayoutWithoutResettingPreferences() {
        // Statische Testdaten im Format des Tags v1.2.2, nicht vom Kandidaten erzeugt.
        val old = """
            {
              "version": 1,
              "settings": {
                "columns": 5, "rows": 6, "dockCount": 4,
                "drawerView": "AZ", "drawerSide": "LEFT", "widgetSide": "RIGHT",
                "indicator": "NONE", "labelsDock": true, "autoUpdateCheck": false,
                "folderColumns": 4, "glassTint": 61
              },
              "layout": {
                "pages": [
                  [
                    {"x":0,"y":0,"item":{"type":"folder","folderId":"work","name":"Werkzeuge","apps":[
                      {"packageName":"pkg.clock","activityName":"pkg.clock.Main","userSerial":0},
                      {"packageName":"pkg.mail","activityName":"pkg.mail.Main","userSerial":10}
                    ]}},
                    {"x":2,"y":1,"item":{"type":"widget","widgetId":17,"provider":"pkg.clock/.Widget","spanX":2,"spanY":2}}
                  ],
                  [
                    {"x":4,"y":5,"item":{"type":"app","app":{"packageName":"pkg.camera","activityName":"pkg.camera.Main","userSerial":0}}}
                  ]
                ],
                "dock": [
                  {"type":"app","app":{"packageName":"pkg.phone","activityName":"pkg.phone.Main","userSerial":0}},
                  {"type":"app","app":{"packageName":"pkg.browser","activityName":"pkg.browser.Main","userSerial":0}}
                ]
              },
              "widgetPage": [{"widgetId":19,"provider":"pkg.weather/.Widget","rows":3}],
              "initialized": true,
              "onboardingDone": true,
              "updateChoiceMade": true
            }
        """.trimIndent()
        val data = LauncherJson.decode(old)
        val home = data.layout
        assertEquals(2, home.pages.size)
        assertEquals(Placed(0, 0, FolderItem("work", "Werkzeuge", listOf(app("clock"), app("mail", 10)))), home.pages[0][0])
        assertEquals(Placed(2, 1, WidgetItem(17, "pkg.clock/.Widget")), home.pages[0][1])
        assertEquals(listOf(Placed(4, 5, AppItem(app("camera")))), home.pages[1])
        assertEquals(listOf(AppItem(app("phone")), AppItem(app("browser"))), home.dock)
        assertEquals(listOf(WidgetEntry(19, "pkg.weather/.Widget", 3)), data.widgetPage)
        assertEquals(DrawerView.AZ, data.settings.drawerView)
        assertEquals(PageSide.LEFT, data.settings.drawerSide)
        assertEquals(PageSide.RIGHT, data.settings.widgetSide)
        assertEquals(IndicatorStyle.NONE, data.settings.indicator)
        assertEquals(61, data.settings.glassTint)
        assertTrue(data.settings.labelsDock)
        assertTrue(!data.settings.autoUpdateCheck)
        assertTrue(data.initialized && data.onboardingDone && data.updateChoiceMade)
        assertEquals(data, LauncherJson.decode(LauncherJson.encode(data)))
    }

    @Test
    fun decode_toleratesUnknownKeysAndClampsValues() {
        val text = """{"version":1,"zukunft":true,"settings":{"columns":12,"rows":1,"iconSize":500}}"""
        val data = LauncherJson.decode(text)
        assertEquals(7, data.settings.columns)
        assertEquals(4, data.settings.rows)
        assertEquals(130, data.settings.iconSize)
        assertEquals(1, data.layout.pages.size)
    }

    @Test(expected = Exception::class)
    fun decode_rejectsGarbage() {
        LauncherJson.decode("kein json")
    }

    @Test
    fun decode_migratesData100() {
        val old = """{"settings":{"drawerEnabled":true,"widgetPageEnabled":false,"drawerView":"CATEGORIES","glassTint":30}}"""
        val s = LauncherJson.decode(old).settings
        assertEquals(50, s.glassTint)
        assertEquals(PageSide.RIGHT, s.drawerSide)
        assertEquals(PageSide.OFF, s.widgetSide)
        assertEquals(DrawerView.TILES, s.drawerView)
        // Neuere Daten mit bewusst gewählter Ansicht bleiben unverändert.
        val newer = """{"settings":{"drawerSide":"LEFT","drawerView":"CATEGORIES","glassTint":30}}"""
        assertEquals(DrawerView.CATEGORIES, LauncherJson.decode(newer).settings.drawerView)
        assertEquals(30, LauncherJson.decode(newer).settings.glassTint)
    }
}
