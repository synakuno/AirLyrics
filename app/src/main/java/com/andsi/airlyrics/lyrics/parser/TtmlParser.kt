package com.andsi.airlyrics.lyrics.parser

import com.andsi.airlyrics.lyrics.LyricVoice
import java.io.StringReader
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import javax.xml.XMLConstants
import javax.xml.parsers.SAXParserFactory
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.Locator
import org.xml.sax.SAXException
import org.xml.sax.SAXParseException
import org.xml.sax.helpers.DefaultHandler

internal enum class TtmlParseFailureReason {
    MALFORMED_XML,
    INVALID_STRUCTURE,
    INVALID_TIMING,
    UNSAFE_XML
}

internal sealed interface TtmlParseResult {
    data class Success(val document: ParsedTtmlDocument) : TtmlParseResult

    data class Failure(
        val reason: TtmlParseFailureReason,
        val message: String,
        val lineNumber: Int? = null,
        val columnNumber: Int? = null,
    ) : TtmlParseResult {
        val invalidLineNumbers: List<Int>
            get() = listOfNotNull(lineNumber)
    }
}

internal object TtmlParser {
    /** [lenient] forgives timing slips of a few milliseconds, common in files made by hand. */
    fun parse(ttml: String, lenient: Boolean = false): TtmlParseResult {
        val source = ttml.removePrefix("\uFEFF")
        unsafeXmlDeclarationRegex.find(source)?.let { unsafeDeclaration ->
            val lineNumber = source
                .take(unsafeDeclaration.range.first)
                .count { it == '\n' } + 1
            return TtmlParseResult.Failure(
                reason = TtmlParseFailureReason.UNSAFE_XML,
                message = "DTD and entity declarations are not supported.",
                lineNumber = lineNumber,
            )
        }

        return runCatching {
            val factory = SAXParserFactory.newInstance().apply {
                isNamespaceAware = true
                isValidating = false
                runCatching { isXIncludeAware = false }
                setFeatureIfSupported(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                setFeatureIfSupported(DISALLOW_DOCTYPE_FEATURE, true)
                setFeatureIfSupported(EXTERNAL_GENERAL_ENTITIES_FEATURE, false)
                setFeatureIfSupported(EXTERNAL_PARAMETER_ENTITIES_FEATURE, false)
                setFeatureIfSupported(LOAD_EXTERNAL_DTD_FEATURE, false)
            }
            val handler = TtmlContentHandler(lenient)
            val xmlReader = factory.newSAXParser().xmlReader.apply {
                disableFeatureIfSupported(EXTERNAL_GENERAL_ENTITIES_FEATURE)
                disableFeatureIfSupported(EXTERNAL_PARAMETER_ENTITIES_FEATURE)
                disableFeatureIfSupported(LOAD_EXTERNAL_DTD_FEATURE)
                entityResolver = handler
                contentHandler = handler
                errorHandler = handler
            }
            xmlReader.parse(InputSource(StringReader(source)))
            TtmlParseResult.Success(handler.buildDocument())
        }.getOrElse { error ->
            val abort = error.findTtmlAbort()
            if (abort != null) {
                abort.failure
            } else {
                val parseError = error.findSaxParseException()
                TtmlParseResult.Failure(
                    reason = TtmlParseFailureReason.MALFORMED_XML,
                    message = parseError?.message
                        ?.takeIf { it.isNotBlank() }
                        ?: "Malformed TTML document.",
                    lineNumber = parseError?.lineNumber?.takeIf { it > 0 },
                    columnNumber = parseError?.columnNumber?.takeIf { it > 0 },
                )
            }
        }
    }
}

private class TtmlContentHandler(private val lenient: Boolean) : DefaultHandler() {
    private val frames = ArrayDeque<ElementFrame>()
    private val parsedLines = mutableListOf<ParsedTtmlLine>()
    private val headTranslationsByKey = linkedMapOf<String, MutableList<String>>()
    private val headRomanizationsByKey = linkedMapOf<String, MutableHeadTranslation>()
    private val headBackgroundsByKey = linkedMapOf<String, MutableList<String>>()

    private var locator: Locator? = null
    private var sawRoot = false
    private var sawBody = false
    private var inHead = false
    private var inBody = false
    private var bodyDurationMs: Long? = null
    private var declaredTimingMode = TtmlTimingMode.UNSPECIFIED
    private var currentLine: MutableTtmlLine? = null
    private var currentHeadText: MutableHeadTranslation? = null
    private var currentInlineTranslation: StringBuilder? = null
    private val voices = linkedMapOf<String, LyricVoice>()
    private var currentAgent: MutableAgent? = null
    private var agentNameDepth = 0

    private var translationsContainerDepth = 0
    private var translationTrackDepth = 0
    private var transliterationTrackDepth = 0
    private var inlineTranslationDepth = 0
    private var backgroundDepth = 0
    private var romanizationDepth = 0
    private var rubyTextDepth = 0

    override fun setDocumentLocator(locator: Locator?) {
        this.locator = locator
    }

    override fun resolveEntity(publicId: String?, systemId: String?): InputSource {
        fail(
            reason = TtmlParseFailureReason.UNSAFE_XML,
            message = "External XML entities are not supported.",
        )
    }

    override fun startElement(
        uri: String?,
        localName: String?,
        qName: String?,
        attributes: Attributes,
    ) {
        val name = normalizedElementName(localName, qName)
        if (frames.size >= MAX_ELEMENT_DEPTH) {
            fail(TtmlParseFailureReason.INVALID_STRUCTURE, "TTML nesting is too deep.")
        }
        if (!sawRoot) {
            if (name != "tt") {
                fail(TtmlParseFailureReason.INVALID_STRUCTURE, "The TTML root element must be <tt>.")
            }
            sawRoot = true
            declaredTimingMode = parseTimingMode(attributes.attributeValue("timing"))
        }

        val frame = ElementFrame(name = name)
        when (name) {
            "head" -> {
                if (inBody) {
                    fail(TtmlParseFailureReason.INVALID_STRUCTURE, "<head> cannot appear inside <body>.")
                }
                frame.startsHead = true
                inHead = true
            }
            "body" -> {
                if (sawBody || inHead) {
                    fail(TtmlParseFailureReason.INVALID_STRUCTURE, "TTML must contain one <body> element.")
                }
                sawBody = true
                frame.startsBody = true
                inBody = true
                bodyDurationMs = attributes.attributeValue("dur")?.let { rawDuration ->
                    parseTime(rawDuration) ?: failInvalidTime("body dur", rawDuration)
                }
            }
        }

        if (inHead && name == "translations") {
            translationsContainerDepth++
            frame.startsTranslationsContainer = true
        } else if (inHead && name == "transliteration" && attributes.attributeValue("lang").orEmpty().endsWith("-Latn", ignoreCase = true)) {
            transliterationTrackDepth++
            frame.startsTransliterationTrack = true
        } else if (inHead && name == "translation" && translationsContainerDepth > 0) {
            translationTrackDepth++
            frame.startsTranslationTrack = true
        } else if (
            inHead &&
            name == "text" &&
            (translationTrackDepth > 0 || transliterationTrackDepth > 0) &&
            currentHeadText == null
        ) {
            currentHeadText = MutableHeadTranslation(attributes.attributeValue("for"))
            frame.startsHeadText = true
        } else if (inHead && name == "agent" && currentAgent == null) {
            val id = attributes.attributeValue("id")?.trim().orEmpty()
            if (id.isNotEmpty()) {
                currentAgent = MutableAgent(
                    id = id,
                    isGroup = attributes.attributeValue("type")?.trim().equals("group", ignoreCase = true),
                )
                frame.startsAgent = true
            }
        } else if (inHead && name == "name" && currentAgent != null) {
            agentNameDepth++
            frame.startsAgentName = true
        }

        val role = if (name == "p" || name == "span" || name == "rt") {
            attributes.attributeValue("role")
                ?.trim()
                ?.lowercase(Locale.ROOT)
        } else {
            null
        }
        if (name == "p") {
            when (role) {
                "x-bg" -> {
                    backgroundDepth++
                    frame.startsBackground = true
                }
                "x-roman" -> {
                    romanizationDepth++
                    frame.startsRomanization = true
                }
            }
        }

        if (inBody && name == "p" && backgroundDepth == 0 && romanizationDepth == 0) {
            if (currentLine != null) {
                fail(TtmlParseFailureReason.INVALID_STRUCTURE, "Nested <p> elements are not supported.")
            }
            val lineNumber = currentSourceLine()
            val range = parseTimedRange(
                attributes = attributes,
                elementDescription = "lyric line",
                requireTiming = true,
                allowZeroDuration = false,
            )!!
            bodyDurationMs?.let { durationMs ->
                if (range.endMs > durationMs && !lenient) {
                    fail(
                        TtmlParseFailureReason.INVALID_TIMING,
                        "Lyric line time exceeds the body duration.",
                    )
                }
            }
            currentLine = MutableTtmlLine(
                startMs = range.startMs,
                endMs = range.endMs,
                key = attributes.attributeValue("key")?.trim()?.takeIf { it.isNotEmpty() },
                sourceLine = lineNumber,
                agentId = attributes.attributeValue("agent")
                    ?.trim()
                    ?.substringBefore(' ')
                    ?.takeIf { it.isNotEmpty() },
            )
            frame.startsLine = true
        }

        if (name == "span" || name == "rt") {
            when (role) {
                "x-bg" -> {
                    backgroundDepth++
                    frame.startsBackground = true
                }
                "x-roman" -> {
                    romanizationDepth++
                    frame.startsRomanization = true
                }
                "x-translation" -> {
                    if (currentLine != null) {
                        if (inlineTranslationDepth == 0) {
                            currentInlineTranslation = StringBuilder()
                        }
                        inlineTranslationDepth++
                        frame.startsInlineTranslation = true
                    }
                }
            }

            val ruby = attributes.attributeValue("ruby")
                ?.trim()
                ?.lowercase(Locale.ROOT)
            if (name == "rt" || ruby in rubyTextValues) {
                rubyTextDepth++
                frame.startsRubyText = true
            }
        }

        if (name == "span" && transliterationTrackDepth > 0 && backgroundDepth == 0) {
            attributes.attributeValue("begin")?.let(::parseTime)?.let { startMs -> currentHeadText?.times?.add(startMs to 0) }
        }

        if (
            name == "span" &&
            currentLine != null &&
            isMainLyricContext() &&
            declaredTimingMode != TtmlTimingMode.LINE
        ) {
            parseTimedRange(
                attributes = attributes,
                elementDescription = "lyric span",
                requireTiming = false,
                allowZeroDuration = true,
            )?.let { range ->
                val line = currentLine!!
                if (line.activeSegment != null) {
                    fail(
                        TtmlParseFailureReason.INVALID_STRUCTURE,
                        "Nested timed lyric spans are not supported.",
                    )
                }
                if (!lenient && (range.startMs < line.startMs || range.endMs > line.endMs)) {
                    fail(
                        TtmlParseFailureReason.INVALID_TIMING,
                        "Lyric span time must stay within its lyric line.",
                    )
                }
                val startMs = if (lenient) range.startMs.coerceIn(line.startMs, line.endMs) else range.startMs
                val segment = MutableTtmlSegment(
                    startMs = startMs,
                    endMs = if (lenient) range.endMs.coerceIn(startMs, line.endMs) else range.endMs,
                    sourceLine = currentSourceLine(),
                )
                line.segments += segment
                line.activeSegment = segment
                frame.segment = segment
            }
        }

        if (name == "span" && backgroundDepth > 0 && isBackgroundLyricContext()) {
            startBackgroundSegment(attributes, frame)
        }

        if (name == "br") {
            appendText(" ")
        }

        frames.addLast(frame)
    }

    override fun characters(ch: CharArray, start: Int, length: Int) {
        appendText(String(ch, start, length))
    }

    override fun endElement(uri: String?, localName: String?, qName: String?) {
        val name = normalizedElementName(localName, qName)
        val frame = frames.removeLastOrNull()
            ?: fail(TtmlParseFailureReason.INVALID_STRUCTURE, "Unexpected closing element.")
        if (frame.name != name) {
            fail(TtmlParseFailureReason.INVALID_STRUCTURE, "Unexpected closing element </$name>.")
        }

        frame.segment?.let { segment ->
            val line = currentLine
                ?: fail(TtmlParseFailureReason.INVALID_STRUCTURE, "Timed span is outside a lyric line.")
            if (line.activeSegment !== segment) {
                fail(TtmlParseFailureReason.INVALID_STRUCTURE, "Invalid timed span nesting.")
            }
            line.activeSegment = null
        }
        if (frame.backgroundSegment != null) currentLine?.background?.activeSegment = null

        if (frame.startsInlineTranslation) {
            inlineTranslationDepth--
            if (inlineTranslationDepth == 0) {
                val target = if (backgroundDepth > 0) currentLine?.background?.translations else currentLine?.translations
                normalizeDisplayText(currentInlineTranslation ?: "")
                    .takeIf { it.isNotBlank() }
                    ?.let { target?.add(it) }
                currentInlineTranslation = null
            }
        }

        if (frame.startsHeadText) {
            val headText = currentHeadText
            currentHeadText = null
            val key = headText?.key?.trim().orEmpty()
            val text = normalizeDisplayText(headText?.text ?: "")
            if (transliterationTrackDepth > 0) {
                if (key.isNotBlank() && headText != null) headRomanizationsByKey.putIfAbsent(key, headText)
            } else if (key.isNotBlank() && text.isNotBlank()) {
                headTranslationsByKey.getOrPut(key) { mutableListOf() } += text
            }
            val background = normalizeDisplayText(headText?.background ?: "")
            if (transliterationTrackDepth == 0 && key.isNotBlank() && background.isNotBlank()) {
                headBackgroundsByKey.getOrPut(key) { mutableListOf() } += background
            }
        }

        if (frame.startsAgentName) agentNameDepth--
        if (frame.startsAgent) {
            currentAgent?.let { agent ->
                voices[agent.id] = LyricVoice(agent.id, normalizeDisplayText(agent.name), agent.isGroup)
            }
            currentAgent = null
        }

        if (frame.startsRubyText) rubyTextDepth--
        if (frame.startsRomanization) romanizationDepth--
        if (frame.startsBackground) backgroundDepth--

        if (frame.startsLine) {
            finishCurrentLine()
        }
        if (frame.startsTranslationTrack) translationTrackDepth--
        if (frame.startsTransliterationTrack) transliterationTrackDepth--
        if (frame.startsTranslationsContainer) translationsContainerDepth--
        if (frame.startsHead) inHead = false
        if (frame.startsBody) inBody = false
    }

    override fun error(exception: SAXParseException) {
        throw exception
    }

    override fun fatalError(exception: SAXParseException) {
        throw exception
    }

    fun buildDocument(): ParsedTtmlDocument {
        if (!sawRoot) {
            fail(TtmlParseFailureReason.INVALID_STRUCTURE, "The TTML document is empty.")
        }
        if (!sawBody) {
            fail(TtmlParseFailureReason.INVALID_STRUCTURE, "The TTML document must contain <body>.")
        }

        val linesWithHeadTranslations = parsedLines.map { line ->
            val headTranslations = line.key
                ?.let { headTranslationsByKey[it] }
                .orEmpty()
            val effectiveTranslations = (line.translations + headTranslations)
                .asSequence()
                .map { it.trim() }
                .filter { it.isNotBlank() && it != line.text.trim() }
                .distinct()
                .toList()
            val headBackgrounds = line.key?.let { headBackgroundsByKey[it] }.orEmpty()
            val headRomanization = line.key?.let { headRomanizationsByKey[it] }
            line.copy(
                translations = effectiveTranslations,
                romanization = line.romanization.ifBlank { normalizeDisplayText(headRomanization?.text ?: "") }.takeIf { it != line.text }.orEmpty(),
                romanizationTimes = headRomanization?.times?.takeIf { line.romanization.isBlank() }.orEmpty(),
                background = line.background?.let { background ->
                    background.copy(
                        translations = (background.translations + headBackgrounds).distinct().filter { it != background.text },
                        romanization = background.romanization.ifBlank { normalizeDisplayText(headRomanization?.background ?: "") },
                    )
                },
            )
        }
        val effectiveTimingMode = when (declaredTimingMode) {
            TtmlTimingMode.UNSPECIFIED -> {
                if (linesWithHeadTranslations.any { it.segments.isNotEmpty() }) {
                    TtmlTimingMode.WORD
                } else {
                    TtmlTimingMode.LINE
                }
            }
            else -> declaredTimingMode
        }
        return ParsedTtmlDocument(
            lines = linesWithHeadTranslations,
            timingMode = effectiveTimingMode,
            voices = voices.toMap(),
        )
    }

    private fun appendText(rawText: String) {
        val text = meaningfulTextChunk(rawText) ?: return
        val line = currentLine
        if (line != null) {
            when {
                rubyTextDepth > 0 -> Unit
                backgroundDepth > 0 -> appendBackgroundText(line, text)
                romanizationDepth > 0 -> if (inlineTranslationDepth == 0) line.romanization.append(text)
                inlineTranslationDepth > 0 -> currentInlineTranslation?.append(text)
                else -> {
                    line.text.append(text)
                    (line.activeSegment ?: line.segments.lastOrNull())?.text?.append(text)
                }
            }
            return
        }
        if (agentNameDepth > 0) {
            currentAgent?.name?.append(text)
            return
        }

        if (
            currentHeadText != null &&
            romanizationDepth == 0 &&
            rubyTextDepth == 0
        ) {
            (if (backgroundDepth > 0) currentHeadText?.background else currentHeadText?.text)?.append(text)
            currentHeadText?.times?.takeIf { backgroundDepth == 0 && it.isNotEmpty() }?.let { times ->
                val (startMs, letters) = times.last()
                times[times.lastIndex] = startMs to letters + text.count(Char::isLetterOrDigit)
            }
        }
    }

    private fun appendBackgroundText(line: MutableTtmlLine, text: String) {
        val background = line.background ?: return
        when {
            inlineTranslationDepth > 0 -> currentInlineTranslation?.append(text)
            romanizationDepth > 0 -> background.romanization.append(text)
            else -> {
                background.text.append(text)
                (background.activeSegment ?: background.segments.lastOrNull())?.text?.append(text)
            }
        }
    }

    /** Backing vocals never make a file invalid: a span without usable timing just adds its text. */
    private fun startBackgroundSegment(attributes: Attributes, frame: ElementFrame) {
        val line = currentLine ?: return
        val background = line.background ?: MutableTtmlBackground().also { line.background = it }
        if (declaredTimingMode == TtmlTimingMode.LINE) return
        val startMs = attributes.attributeValue("begin")?.let(::parseTime) ?: return
        val endMs = attributes.attributeValue("end")?.let(::parseTime) ?: return
        if (endMs <= startMs) return
        // The wrapping span carries the whole range; its words replace it.
        background.activeSegment?.takeIf { it.text.isBlank() }?.let(background.segments::remove)
        val segment = MutableTtmlSegment(startMs, endMs, currentSourceLine())
        background.segments += segment
        background.activeSegment = segment
        frame.backgroundSegment = segment
    }

    private fun MutableTtmlLine.finishedBackground(): ParsedTtmlBackground? {
        val source = background ?: return null
        val text = normalizeDisplayText(source.text)
        if (text.isBlank()) return null
        val segments = source.segments.mapNotNull { segment ->
            normalizeSegmentText(segment.text.toString()).takeIf { it.isNotBlank() }
                ?.let { ParsedTtmlSegment(it, segment.startMs, segment.endMs) }
        }
        return ParsedTtmlBackground(
            startMs = segments.minOfOrNull { it.startMs } ?: startMs,
            endMs = segments.maxOfOrNull { it.endMs } ?: endMs,
            text = text,
            segments = segments,
            translations = source.translations.toList(),
            romanization = normalizeDisplayText(source.romanization),
        )
    }

    private fun finishCurrentLine() {
        val line = currentLine
            ?: fail(TtmlParseFailureReason.INVALID_STRUCTURE, "Missing lyric line state.")
        val segments = line.segments.mapNotNull { segment ->
            val text = normalizeSegmentText(segment.text.toString())
            if (text.isEmpty()) return@mapNotNull null
            if (!lenient && segment.endMs == segment.startMs && text.isNotBlank()) {
                fail(
                    reason = TtmlParseFailureReason.INVALID_TIMING,
                    message = "A non-empty lyric span must have a positive duration.",
                    lineNumber = segment.sourceLine,
                )
            }
            ParsedTtmlSegment(
                text = text,
                startMs = segment.startMs,
                endMs = if (lenient) segment.endMs.coerceAtLeast(segment.startMs + 1) else segment.endMs,
            )
        }
        parsedLines += ParsedTtmlLine(
            startMs = line.startMs,
            endMs = line.endMs,
            text = normalizeDisplayText(line.text.toString()),
            segments = segments,
            translations = line.translations
                .asSequence()
                .map(::normalizeDisplayText)
                .filter { it.isNotBlank() }
                .distinct()
                .toList(),
            key = line.key,
            romanization = normalizeDisplayText(line.romanization),
            agentId = line.agentId,
            background = line.finishedBackground(),
        )
        currentLine = null
    }

    private fun parseTimedRange(
        attributes: Attributes,
        elementDescription: String,
        requireTiming: Boolean,
        allowZeroDuration: Boolean,
    ): TimedRange? {
        val beginRaw = attributes.attributeValue("begin")
        val endRaw = attributes.attributeValue("end")
        val durationRaw = attributes.attributeValue("dur")
        if (beginRaw == null && endRaw == null && durationRaw == null) {
            if (requireTiming) {
                fail(
                    TtmlParseFailureReason.INVALID_TIMING,
                    "The $elementDescription is missing begin and end timing.",
                )
            }
            return null
        }
        if (beginRaw == null) {
            fail(TtmlParseFailureReason.INVALID_TIMING, "The $elementDescription is missing begin timing.")
        }
        if (endRaw == null && durationRaw == null) {
            fail(TtmlParseFailureReason.INVALID_TIMING, "The $elementDescription is missing end or dur timing.")
        }

        val startMs = parseTime(beginRaw) ?: failInvalidTime("begin", beginRaw)
        val explicitEndMs = endRaw?.let { parseTime(it) ?: failInvalidTime("end", it) }
        val durationMs = durationRaw?.let { parseTime(it) ?: failInvalidTime("dur", it) }
        val endMs = explicitEndMs ?: addTime(startMs, durationMs!!)
            ?: fail(TtmlParseFailureReason.INVALID_TIMING, "The $elementDescription time is too large.")
        val validDuration = if (allowZeroDuration) endMs >= startMs else endMs > startMs
        if (!validDuration) {
            fail(
                TtmlParseFailureReason.INVALID_TIMING,
                "The $elementDescription end time must be after its begin time.",
            )
        }
        return TimedRange(startMs = startMs, endMs = endMs)
    }

    private fun isMainLyricContext(): Boolean {
        return backgroundDepth == 0 &&
            romanizationDepth == 0 &&
            inlineTranslationDepth == 0 &&
            rubyTextDepth == 0
    }

    private fun isBackgroundLyricContext(): Boolean =
        currentLine != null && romanizationDepth == 0 && inlineTranslationDepth == 0 && rubyTextDepth == 0

    private fun currentSourceLine(): Int? = locator?.lineNumber?.takeIf { it > 0 }

    private fun failInvalidTime(attribute: String, value: String): Nothing {
        fail(
            TtmlParseFailureReason.INVALID_TIMING,
            "Invalid $attribute time: $value",
        )
    }

    private fun fail(
        reason: TtmlParseFailureReason,
        message: String,
        lineNumber: Int? = currentSourceLine(),
    ): Nothing {
        throw TtmlAbortException(
            TtmlParseResult.Failure(
                reason = reason,
                message = message,
                lineNumber = lineNumber,
                columnNumber = locator?.columnNumber?.takeIf { it > 0 },
            ),
        )
    }
}

private data class ElementFrame(
    val name: String,
    var startsHead: Boolean = false,
    var startsBody: Boolean = false,
    var startsLine: Boolean = false,
    var startsTranslationsContainer: Boolean = false,
    var startsTranslationTrack: Boolean = false,
    var startsTransliterationTrack: Boolean = false,
    var startsHeadText: Boolean = false,
    var startsAgent: Boolean = false,
    var startsAgentName: Boolean = false,
    var startsInlineTranslation: Boolean = false,
    var startsBackground: Boolean = false,
    var startsRomanization: Boolean = false,
    var startsRubyText: Boolean = false,
    var segment: MutableTtmlSegment? = null,
    var backgroundSegment: MutableTtmlSegment? = null,
)

private data class MutableTtmlLine(
    val startMs: Long,
    val endMs: Long,
    val key: String?,
    val sourceLine: Int?,
    val text: StringBuilder = StringBuilder(),
    val segments: MutableList<MutableTtmlSegment> = mutableListOf(),
    val translations: MutableList<String> = mutableListOf(),
    var activeSegment: MutableTtmlSegment? = null,
    val romanization: StringBuilder = StringBuilder(),
    val agentId: String? = null,
    var background: MutableTtmlBackground? = null,
)

private class MutableTtmlBackground {
    val text = StringBuilder()
    val romanization = StringBuilder()
    val segments = mutableListOf<MutableTtmlSegment>()
    val translations = mutableListOf<String>()
    var activeSegment: MutableTtmlSegment? = null
}

private data class MutableAgent(
    val id: String,
    val isGroup: Boolean,
    val name: StringBuilder = StringBuilder(),
)

private data class MutableTtmlSegment(
    val startMs: Long,
    val endMs: Long,
    val sourceLine: Int?,
    val text: StringBuilder = StringBuilder(),
)

private data class MutableHeadTranslation(
    val key: String?,
    val text: StringBuilder = StringBuilder(),
    val background: StringBuilder = StringBuilder(),
    /** Start of each timed piece of the text, with its number of letters. */
    val times: MutableList<Pair<Long, Int>> = mutableListOf(),
)

private data class TimedRange(val startMs: Long, val endMs: Long)

private class TtmlAbortException(
    val failure: TtmlParseResult.Failure,
) : SAXException(failure.message)

private fun SAXParserFactory.setFeatureIfSupported(feature: String, enabled: Boolean) {
    runCatching { setFeature(feature, enabled) }
}

private fun org.xml.sax.XMLReader.disableFeatureIfSupported(feature: String) {
    runCatching { setFeature(feature, false) }
}

private fun Attributes.attributeValue(localName: String): String? {
    for (index in 0 until length) {
        val actualLocalName = getLocalName(index)
            .takeIf { it.isNotBlank() }
            ?: getQName(index).substringAfterLast(':')
        if (actualLocalName.equals(localName, ignoreCase = true)) {
            return getValue(index)
        }
    }
    return null
}

private fun normalizedElementName(localName: String?, qName: String?): String {
    return localName
        ?.takeIf { it.isNotBlank() }
        ?.lowercase(Locale.ROOT)
        ?: qName.orEmpty().substringAfterLast(':').lowercase(Locale.ROOT)
}

private fun parseTimingMode(rawValue: String?): TtmlTimingMode {
    return when (rawValue?.trim()?.lowercase(Locale.ROOT)) {
        "line" -> TtmlTimingMode.LINE
        "word" -> TtmlTimingMode.WORD
        else -> TtmlTimingMode.UNSPECIFIED
    }
}

private fun parseTime(rawValue: String): Long? {
    val value = rawValue.trim()
    if (value.isEmpty()) return null

    secondsWithSuffixRegex.matchEntire(value)?.let { match ->
        return runCatching {
            BigDecimal(match.groupValues[1])
                .movePointRight(3)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrNull()?.takeIf { it >= 0L }
    }

    hoursClockRegex.matchEntire(value)?.let { match ->
        val hours = match.groupValues[1].toLongOrNull() ?: return null
        val minutes = match.groupValues[2].toLongOrNull()?.takeIf { it < 60L } ?: return null
        val seconds = match.groupValues[3].toLongOrNull()?.takeIf { it < 60L } ?: return null
        val millis = fractionToMillis(match.groupValues[4]) ?: return null
        return clockTimeToMillis(hours, minutes, seconds, millis)
    }

    minutesClockRegex.matchEntire(value)?.let { match ->
        val minutes = match.groupValues[1].toLongOrNull()?.takeIf { it < 60L } ?: return null
        val seconds = match.groupValues[2].toLongOrNull()?.takeIf { it < 60L } ?: return null
        val millis = fractionToMillis(match.groupValues[3]) ?: return null
        return clockTimeToMillis(0L, minutes, seconds, millis)
    }

    secondsOnlyRegex.matchEntire(value)?.let { match ->
        val seconds = match.groupValues[1].toLongOrNull() ?: return null
        val millis = fractionToMillis(match.groupValues[2]) ?: return null
        return addTime(seconds.timesWithoutOverflow(1_000L) ?: return null, millis)
    }

    return null
}

private fun fractionToMillis(fraction: String): Long? {
    if (fraction.isEmpty()) return 0L
    if (fraction.length > 3) return null
    return fraction.padEnd(3, '0').toLongOrNull()
}

private fun clockTimeToMillis(hours: Long, minutes: Long, seconds: Long, millis: Long): Long? {
    val hourMs = hours.timesWithoutOverflow(3_600_000L) ?: return null
    val minuteMs = minutes.timesWithoutOverflow(60_000L) ?: return null
    return addTime(addTime(addTime(hourMs, minuteMs) ?: return null, seconds * 1_000L) ?: return null, millis)
}

private fun Long.timesWithoutOverflow(other: Long): Long? {
    return runCatching { Math.multiplyExact(this, other) }.getOrNull()
}

private fun addTime(first: Long, second: Long): Long? {
    return runCatching { Math.addExact(first, second) }.getOrNull()
}

private fun meaningfulTextChunk(rawText: String): String? {
    if (rawText.isEmpty()) return null
    if (rawText.all(Char::isWhitespace)) {
        return if (rawText.any(::isLayoutWhitespace)) null else " "
    }
    return rawText.replace(whitespaceRegex, " ")
}

private fun normalizeDisplayText(text: CharSequence): String {
    return text.toString().replace(whitespaceRegex, " ").trim()
}

private fun normalizeSegmentText(text: String): String {
    if (text.isEmpty()) return ""
    if (text.isBlank()) return " "

    val hasLeadingSpace = text.first().isWhitespace()
    val hasTrailingSpace = text.last().isWhitespace()
    val core = text.replace(whitespaceRegex, " ").trim()
    return buildString {
        if (hasLeadingSpace) append(' ')
        append(core)
        if (hasTrailingSpace) append(' ')
    }
}

private fun isLayoutWhitespace(character: Char): Boolean {
    return character == '\n' || character == '\r' || character == '\t'
}

private fun Throwable.findTtmlAbort(): TtmlAbortException? {
    var current: Throwable? = this
    while (current != null) {
        if (current is TtmlAbortException) return current
        current = current.cause
    }
    return null
}

private fun Throwable.findSaxParseException(): SAXParseException? {
    var current: Throwable? = this
    while (current != null) {
        if (current is SAXParseException) return current
        current = current.cause
    }
    return null
}

private const val MAX_ELEMENT_DEPTH = 256
private const val DISALLOW_DOCTYPE_FEATURE = "http://apache.org/xml/features/disallow-doctype-decl"
private const val EXTERNAL_GENERAL_ENTITIES_FEATURE = "http://xml.org/sax/features/external-general-entities"
private const val EXTERNAL_PARAMETER_ENTITIES_FEATURE = "http://xml.org/sax/features/external-parameter-entities"
private const val LOAD_EXTERNAL_DTD_FEATURE = "http://apache.org/xml/features/nonvalidating/load-external-dtd"

private val unsafeXmlDeclarationRegex = Regex(
    pattern = """<!\s*(?:DOCTYPE|ENTITY)\b""",
    option = RegexOption.IGNORE_CASE,
)
private val hoursClockRegex = Regex("""^(\d+):(\d{1,2}):(\d{1,2})(?:\.(\d{1,3}))?$""")
private val minutesClockRegex = Regex("""^(\d{1,2}):(\d{1,2})(?:\.(\d{1,3}))?$""")
private val secondsOnlyRegex = Regex("""^(\d+)(?:\.(\d{1,3}))?$""")
private val secondsWithSuffixRegex = Regex("""^(\d+(?:\.\d+)?)s$""", RegexOption.IGNORE_CASE)
private val whitespaceRegex = Regex("\\s+")
private val rubyTextValues = setOf("text", "textcontainer", "delimiter")
