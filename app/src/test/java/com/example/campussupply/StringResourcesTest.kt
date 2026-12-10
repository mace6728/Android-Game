package com.example.campussupply

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 中文(values/)與英文(values-en/)的字串必須一一對應,
 * 而且同一個字串的格式參數(%1$d、%2$s…)要一樣,否則換語言時會顯示錯誤或崩潰。
 * 直接解析 XML,不需要 Android 環境。
 */
class StringResourcesTest {

    private fun load(path: String): Map<String, String> {
        val file = File(path)
        assertTrue("找不到 $path(單元測試的工作目錄應該是 app/)", file.exists())
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        return (0 until nodes.length).associate { i ->
            val node = nodes.item(i)
            node.attributes.getNamedItem("name").nodeValue to node.textContent
        }
    }

    private val zh by lazy { load("src/main/res/values/strings.xml") }
    private val en by lazy { load("src/main/res/values-en/strings.xml") }

    private val placeholder = Regex("%\\d+\\$[a-z]|%\\.\\d[a-z]|%\\d+\\$\\.\\d[a-z]")

    private fun placeholders(text: String) = placeholder.findAll(text).map { it.value }.sorted().toList()

    @Test
    fun `both languages define exactly the same strings`() {
        assertEquals("只在中文有的字串", emptySet<String>(), zh.keys - en.keys)
        assertEquals("只在英文有的字串", emptySet<String>(), en.keys - zh.keys)
    }

    @Test
    fun `a string uses the same format arguments in both languages`() {
        val mismatched = zh.keys.intersect(en.keys).filter { placeholders(zh.getValue(it)) != placeholders(en.getValue(it)) }
        assertEquals("格式參數不一致的字串", emptyList<String>(), mismatched)
    }

    @Test
    fun `no string is left empty`() {
        val empty = (zh + en.mapKeys { "en:" + it.key }).filterValues { it.isBlank() }.keys
        assertEquals(emptySet<String>(), empty)
    }
}
