package app.absentmotion.editor

import app.absentmotion.ai.captionSize
import app.absentmotion.model.Layer
import app.absentmotion.model.XmlNode
import app.absentmotion.model.formatFloats
import app.absentmotion.model.withContent
import app.absentmotion.model.withShadowEnabled
import kotlin.math.roundToInt

const val SOURCE_PREFIX = "Source: "

/** Adds a normal text layer reading "Source: <agency>" in the bottom-left corner of the video. */
fun EditorState.addSource(agency: String, font: String) {
    val name = agency.trim()
    if (name.isEmpty()) return
    val w = scene.width
    val h = scene.height
    val wrap = (w * 0.6f).roundToInt()
    val size = captionSize(w, h, 110)
    val id = Layer.newId()
    val layer = Layer(XmlNode("text", linkedMapOf("id" to "$id",
        "startTime" to "${scene.frameStart(frame)}", "endTime" to "${scene.endTimeFor(frame, settings.defaultLayerDuration * 1000)}",
        "fillType" to "color", "mediaFillMode" to "fill", "size" to formatFloats(floatArrayOf(size)),
        "font" to font, "wrapWidth" to "$wrap", "align" to "left", "textMetrics" to "pixel")))
        .withTransform("location", w * 0.05f + wrap / 2f, h * 0.92f, 0f)
        .withFill("color", 0xFFFFFFFF.toInt()).withContent(SOURCE_PREFIX + name)
        .withShadowEnabled(true)
    edit { it.add(layer) }
    selectedId = id
    addOpen = false
}
