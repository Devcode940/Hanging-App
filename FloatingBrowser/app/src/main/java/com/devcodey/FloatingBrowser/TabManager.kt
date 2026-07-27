package com.floatingbrowser

import com.floatingbrowser.model.Tab
import java.util.concurrent.CopyOnWriteArrayList

class TabManager {
    private val tabs = CopyOnWriteArrayList<Tab>()
    private var activeTabId: String? = null
    private var onTabChanged: ((List<Tab>, String?) -> Unit)? = null
    
    fun setOnTabChangedListener(listener: (List<Tab>, String?) -> Unit) {
        onTabChanged = listener
    }
    
    fun createTab(url: String = "https://www.google.com"): Tab {
        val tab = Tab(url = url)
        tabs.add(tab)
        activeTabId = tab.id
        notifyChanged()
        return tab
    }
    
    fun closeTab(tabId: String) {
        val tab = tabs.find { it.id == tabId }
        tab?.webView?.destroy()
        tabs.removeAll { it.id == tabId }
        
        if (activeTabId == tabId) {
            activeTabId = tabs.lastOrNull()?.id
        }
        notifyChanged()
    }
    
    fun switchToTab(tabId: String) {
        if (tabs.any { it.id == tabId }) {
            activeTabId = tabId
            notifyChanged()
        }
    }
    
    fun updateTab(tabId: String, update: Tab.() -> Unit) {
        tabs.find { it.id == tabId }?.apply(update)
        notifyChanged()
    }
    
    fun getActiveTab(): Tab? = tabs.find { it.id == activeTabId }
    fun getTab(tabId: String): Tab? = tabs.find { it.id == tabId }
    fun getAllTabs(): List<Tab> = tabs.toList()
    fun getTabCount(): Int = tabs.size
    
    private fun notifyChanged() {
        onTabChanged?.invoke(tabs.toList(), activeTabId)
    }
}
