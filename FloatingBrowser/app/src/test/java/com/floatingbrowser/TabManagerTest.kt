package com.floatingbrowser

import org.junit.Assert.*
import org.junit.Test

class TabManagerTest {

    @Test
    fun testCreateTab() {
        val tabManager = TabManager()
        val tab = tabManager.createTab("https://www.example.com")
        
        assertEquals(1, tabManager.getTabCount())
        assertEquals("https://www.example.com", tab.url)
        assertEquals(tab.id, tabManager.getActiveTab()?.id)
    }

    @Test
    fun testCloseTab() {
        val tabManager = TabManager()
        val tab1 = tabManager.createTab("https://www.google.com")
        val tab2 = tabManager.createTab("https://www.github.com")

        assertEquals(2, tabManager.getTabCount())
        tabManager.closeTab(tab2.id)

        assertEquals(1, tabManager.getTabCount())
        assertEquals(tab1.id, tabManager.getActiveTab()?.id)
    }
}
