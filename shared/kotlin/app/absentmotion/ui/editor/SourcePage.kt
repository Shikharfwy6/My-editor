package app.absentmotion.ui.editor

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.absentmotion.R
import app.absentmotion.editor.EditorState
import app.absentmotion.editor.addSource
import app.absentmotion.fonts.FontLibrary
import app.absentmotion.fonts.FontName
import app.absentmotion.platform.Context
import app.absentmotion.platform.LocalContext
import app.absentmotion.ui.AppDialog
import app.absentmotion.ui.home.DialogPill
import app.absentmotion.ui.theme.Am
import org.json.JSONArray

private val ScriptFonts = listOf("Dancing Script", "Pacifico", "Great Vibes", "Satisfy", "Kaushan Script", "Caveat", "Lobster")
private val PlainFonts = listOf("Roboto", "Oswald", "Montserrat", "Playfair Display", "Bebas Neue", "Hind")
private val SourceFonts = (ScriptFonts + PlainFonts).map { FontName("googlefonts", it).xml }

private val DefaultAgencies = listOf(
    "Reuters", "Associated Press", "AFP", "BBC News", "CNN", "Al Jazeera", "Bloomberg", "The New York Times", "The Guardian",
    "DW News", "France 24", "ANI", "PTI", "NDTV", "India Today", "Aaj Tak", "ABP News", "The Hindu", "Times of India",
    "Hindustan Times", "The Indian Express", "WION", "DD News", "Dainik Bhaskar", "Zee News", "News18", "Republic World",
)

private fun fontLabel(xml: String) = FontName.parse(xml).family

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun SourcePage(state: EditorState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("source_tab", Context.MODE_PRIVATE) }
    val library = remember { state.engine.fonts ?: FontLibrary(context) }
    val custom = remember {
        mutableStateListOf<String>().also { list ->
            runCatching { JSONArray(prefs.getString("agencies", "[]")) }.getOrNull()?.let { a ->
                for (i in 0 until a.length()) a.optString(i).takeIf { it.isNotBlank() }?.let(list::add)
            }
        }
    }
    var font by remember { mutableStateOf(prefs.getString("font", null)?.takeIf { it in SourceFonts } ?: SourceFonts.first()) }
    var adding by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<String?>(null) }
    val family = rememberFontFamily(library, font)

    fun saveAgencies() = prefs.edit().putString("agencies", JSONArray(custom.toList()).toString()).apply()

    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SourceFonts.forEach { name ->
                val chosen = name == font
                val face = rememberFontFamily(library, name, download = false)
                Box(
                    Modifier.height(32.dp).clip(RoundedCornerShape(8.dp)).background(Am.Field)
                        .border(1.5.dp, if (chosen) Am.Accent else Am.Field, RoundedCornerShape(8.dp))
                        .clickable { font = name; prefs.edit().putString("font", name).apply() }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(fontLabel(name), fontFamily = face, color = if (chosen) Am.Accent else Am.OnDark, fontSize = 15.sp, maxLines = 1, softWrap = false)
                }
            }
        }
        FlowRow(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).border(1.5.dp, Am.Accent, RoundedCornerShape(17.dp))
                    .clickable { adding = true }.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text("+ " + stringResource(R.string.source_add_agency), color = Am.Accent, fontSize = 14.sp, maxLines = 1) }
            (custom.toList() + DefaultAgencies).forEach { agency ->
                val own = agency in custom
                Box(
                    Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(Am.Button)
                        .combinedClickable(onLongClick = { if (own) removing = agency }) { state.addSource(agency, font) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(agency, fontFamily = family, color = Am.OnDark, fontSize = 16.sp, maxLines = 1, softWrap = false) }
            }
        }
    }

    if (adding) {
        var text by remember { mutableStateOf("") }
        val done = {
            val name = text.trim()
            if (name.isNotEmpty() && name !in custom && name !in DefaultAgencies) { custom.add(0, name); saveAgencies() }
            adding = false
        }
        AppDialog(
            onDismissRequest = { adding = false },
            title = { Text(stringResource(R.string.source_add_agency)) },
            text = {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Am.Panel).padding(12.dp)) {
                    BasicTextField(
                        text, { text = it }, Modifier.fillMaxWidth(), singleLine = true,
                        textStyle = TextStyle(color = Am.OnDark, fontSize = 16.sp), cursorBrush = SolidColor(Am.Accent),
                    )
                }
            },
            confirmButton = { DialogPill(stringResource(R.string.ok), enabled = text.isNotBlank()) { done() } },
            dismissButton = { DialogPill(stringResource(R.string.cancel), primary = false, editor = true) { adding = false } },
            containerColor = Am.Field, titleContentColor = Am.OnDark, textContentColor = Am.OnDark,
        )
    }
    removing?.let { agency ->
        AppDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.source_remove_agency)) },
            text = { Text(agency) },
            confirmButton = { DialogPill(stringResource(R.string.delete)) { custom.remove(agency); saveAgencies(); removing = null } },
            dismissButton = { DialogPill(stringResource(R.string.cancel), primary = false, editor = true) { removing = null } },
            containerColor = Am.Field, titleContentColor = Am.OnDark, textContentColor = Am.OnDark,
        )
    }
}
