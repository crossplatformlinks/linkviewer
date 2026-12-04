package com.linkecosystem.linkviewer.utils

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.InputStream
import java.io.StringReader
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/**
 * Fast, pure-Java/XML parser for PPTX files to extract:
 * 1. Slide count
 * 2. Slide titles (from title placeholders or first text shape)
 * 3. Slide body text (for search indexing)
 * 4. Speaker notes (from ppt/notesSlides/notesSlideN.xml)
 */
object PptxMetadataExtractor {

    data class SlideInfo(
        val slideIndex: Int, // 0-based
        val title: String,
        val bodyText: String,
        val speakerNotes: String
    )

    fun extract(file: File): List<SlideInfo> {
        val result = mutableListOf<SlideInfo>()
        if (!file.exists() || file.length() == 0L) return result

        try {
            ZipFile(file).use { zip ->
                // 1. Locate all slides in ppt/slides/slideN.xml
                val slideEntries = mutableListOf<ZipEntry>()
                val notesMap = mutableMapOf<Int, String>() // slideIndex -> notes text

                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val name = entry.name
                    if (name.startsWith("ppt/slides/slide") && name.endsWith(".xml")) {
                        slideEntries.add(entry)
                    }
                }

                // Sort slide entries numerically (e.g. slide1.xml, slide2.xml, slide10.xml)
                slideEntries.sortBy { entry ->
                    val num = entry.name.removePrefix("ppt/slides/slide").removeSuffix(".xml").toIntOrNull() ?: 0
                    num
                }

                // 2. Extract notes slides if present: ppt/notesSlides/notesSlideN.xml
                // In OpenXML ppt/notesSlides/notesSlideN.xml often corresponds to slide,
                // or we can inspect ppt/notesSlides/_rels/notesSlideN.xml.rels to map to slide,
                // or sequentially map. Let's map notesSlide rels to slide!
                val notesSlideEntries = mutableListOf<ZipEntry>()
                val entries2 = zip.entries()
                while (entries2.hasMoreElements()) {
                    val entry = entries2.nextElement()
                    if (entry.name.startsWith("ppt/notesSlides/notesSlide") && entry.name.endsWith(".xml")) {
                        notesSlideEntries.add(entry)
                    }
                }

                for (notesEntry in notesSlideEntries) {
                    val notesNumber = notesEntry.name.removePrefix("ppt/notesSlides/notesSlide").removeSuffix(".xml")
                    val relsEntryName = "ppt/notesSlides/_rels/notesSlide$notesNumber.xml.rels"
                    val relsEntry = zip.getEntry(relsEntryName)
                    
                    var targetSlideIndex: Int? = null
                    if (relsEntry != null) {
                        zip.getInputStream(relsEntry).use { input ->
                            targetSlideIndex = parseTargetSlideIndexFromRels(input)
                        }
                    }
                    if (targetSlideIndex == null) {
                        targetSlideIndex = (notesNumber.toIntOrNull() ?: 1) - 1
                    }

                    zip.getInputStream(notesEntry).use { input ->
                        val notesText = parseNotesSlideText(input)
                        if (targetSlideIndex != null && notesText.isNotBlank()) {
                            notesMap[targetSlideIndex!!] = notesText.trim()
                        }
                    }
                }

                // 3. Parse each slide for Title and Body text
                for ((index, slideEntry) in slideEntries.withIndex()) {
                    var title = ""
                    val bodyBuilder = StringBuilder()

                    zip.getInputStream(slideEntry).use { input ->
                        val (extractedTitle, body) = parseSlideXml(input, index)
                        title = extractedTitle
                        bodyBuilder.append(body)
                    }

                    val notes = notesMap[index] ?: ""
                    result.add(
                        SlideInfo(
                            slideIndex = index,
                            title = if (title.isNotBlank()) title else "Slide ${index + 1}",
                            bodyText = bodyBuilder.toString().trim(),
                            speakerNotes = notes
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return result
    }

    private fun parseTargetSlideIndexFromRels(input: InputStream): Int? {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(input, "UTF-8")
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name == "Relationship") {
                val type = parser.getAttributeValue(null, "Type") ?: ""
                val target = parser.getAttributeValue(null, "Target") ?: ""
                if (type.endsWith("/slide") || target.contains("slides/slide")) {
                    val slideNum = target.substringAfterLast("slide").substringBefore(".xml").toIntOrNull()
                    if (slideNum != null) {
                        return slideNum - 1
                    }
                }
            }
            eventType = parser.next()
        }
        return null
    }

    private fun parseNotesSlideText(input: InputStream): String {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(input, "UTF-8")
        var eventType = parser.eventType
        val textBuilder = StringBuilder()

        var inBodyShape = false
        var currentShapePlaceholderType = ""

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name
                    if (name == "ph") {
                        currentShapePlaceholderType = parser.getAttributeValue(null, "type") ?: ""
                    }
                    if (name == "t") {
                        val text = parser.nextText()
                        // Filter out slide numbers or header placeholders
                        if (currentShapePlaceholderType != "sldNum" && currentShapePlaceholderType != "dt") {
                            if (text.isNotBlank()) {
                                textBuilder.append(text).append(" ")
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "sp") {
                        currentShapePlaceholderType = ""
                    }
                }
            }
            eventType = parser.next()
        }
        return textBuilder.toString().trim()
    }

    private fun parseSlideXml(input: InputStream, slideIndex: Int): Pair<String, String> {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(input, "UTF-8")
        var eventType = parser.eventType

        var title = ""
        val bodyBuilder = StringBuilder()
        var isTitleShape = false
        var currentShapeText = StringBuilder()

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name
                    if (name == "sp") {
                        isTitleShape = false
                        currentShapeText.clear()
                    } else if (name == "ph") {
                        val type = parser.getAttributeValue(null, "type")
                        if (type == "title" || type == "ctrTitle") {
                            isTitleShape = true
                        }
                    } else if (name == "t") {
                        val text = parser.nextText()
                        if (text.isNotBlank()) {
                            currentShapeText.append(text).append(" ")
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "sp") {
                        val shapeText = currentShapeText.toString().trim()
                        if (isTitleShape && title.isEmpty() && shapeText.isNotEmpty()) {
                            title = shapeText
                        } else if (shapeText.isNotEmpty()) {
                            if (title.isEmpty()) {
                                // If no explicit title placeholder was found yet, use first text as title candidate
                                title = shapeText
                            } else {
                                bodyBuilder.append(shapeText).append("\n")
                            }
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        return Pair(title, bodyBuilder.toString().trim())
    }
}
