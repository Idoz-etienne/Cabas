package fr.cabas.courses

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import java.io.File
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.startsWith
import org.junit.After
import org.junit.Before
import org.junit.Test

/** Le choix du fichier appartient à Android : il est remplacé ici par une réponse toute prête. */
class BackupSystemTest : SystemTest() {
    private val file by lazy { File(app.cacheDir, "cabas-test.json") }

    @Before
    fun start() {
        file.delete()
        Intents.init()
    }

    @After
    fun stop() = Intents.release()

    private fun answer(action: String, uri: Uri?) = Intents.intending(hasAction(action)).respondWith(
        if (uri == null) {
            ActivityResult(Activity.RESULT_CANCELED, null)
        } else {
            ActivityResult(Activity.RESULT_OK, Intent().setData(uri))
        },
    )

    private fun choose(text: Int) {
        see(string(text))
        ui.onNode(hasText(string(text))).performScrollTo()
        tap(string(text))
    }

    @Test
    fun us16_us17_exportThenImportBringsEverythingBack() {
        createStore("Leclerc")
        add("Tomates", "1 kg")
        add("Riz")
        box("Riz").performClick()
        waitForItems("Tomates")
        home()
        tap(string(R.string.settings))
        answer(Intent.ACTION_CREATE_DOCUMENT, Uri.fromFile(file))
        choose(R.string.export)
        see(string(R.string.export_done, file.name))
        Intents.intended(
            allOf(hasAction(Intent.ACTION_CREATE_DOCUMENT), hasExtra(equalTo(Intent.EXTRA_TITLE), startsWith("cabas-20"))),
        )
        home()

        tap("Leclerc")
        tap(string(R.string.edit))
        tap(string(R.string.delete_store))
        tap(string(R.string.delete))
        createStoreThenHome("Biocoop")
        tap(string(R.string.settings))
        answer(Intent.ACTION_OPEN_DOCUMENT, Uri.fromFile(file))
        choose(R.string.import_file)
        val question = app.resources.getQuantityString(R.plurals.import_body, 1, 1, file.name)
        see(question)
        tap(string(R.string.import_cancel))
        gone(question)
        home()
        see("Biocoop")
        gone("Leclerc")

        tap(string(R.string.settings))
        choose(R.string.import_file)
        tap(string(R.string.import_confirm))
        see(string(R.string.import_done))
        home()
        gone("Biocoop")
        tap("Leclerc")
        waitForItems("Tomates")
        see("1 kg")
        see(string(R.string.category_done))
    }

    @Test
    fun us17_anUnreadableFileIsRefusedWithoutAsking() {
        createStoreThenHome("Leclerc")
        file.writeText("Liste : tomates, riz")
        tap(string(R.string.settings))
        answer(Intent.ACTION_OPEN_DOCUMENT, Uri.fromFile(file))
        choose(R.string.import_file)
        see(string(R.string.import_unreadable))
        gone(string(R.string.import_title))
        home()
        see("Leclerc")
    }

    @Test
    fun us16_us17_leavingTheFilePickerChangesNothing() {
        createStoreThenHome("Leclerc")
        tap(string(R.string.settings))
        answer(Intent.ACTION_CREATE_DOCUMENT, null)
        answer(Intent.ACTION_OPEN_DOCUMENT, null)
        choose(R.string.export)
        choose(R.string.import_file)
        gone(string(R.string.import_title))
        home()
        see("Leclerc")
    }
}
