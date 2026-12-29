package fr.cabas.courses

import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import org.junit.Test

class StoresSystemTest : SystemTest() {
    @Test
    fun us01_firstLaunchInvitesToCreateAStore() {
        see(string(R.string.empty_title))
        createStore("leclerc")
        see(string(R.string.list_empty))
        home()
        see("Leclerc")
        see(string(R.string.list_empty_short))
        gone(string(R.string.empty_title))
    }

    @Test
    fun us01_emptyOrTakenNameIsRefusedAndExplained() {
        createStoreThenHome("Marché")
        tap(string(R.string.new_store_link))
        tap(string(R.string.save))
        see(string(R.string.store_name_empty))
        type(R.string.field_name, "MARCHE")
        tap(string(R.string.save))
        see(string(R.string.name_taken, "Marché"))
        see(string(R.string.new_store))
    }

    @Test
    fun us01_leavingAStartedEntryAsksFirst() {
        tap(string(R.string.empty_action))
        type(R.string.field_name, "Biocoop")
        tap(string(R.string.back))
        see(string(R.string.leave_title))
        tap(string(R.string.leave_cancel))
        gone(string(R.string.leave_title))
        tap(string(R.string.back))
        tap(string(R.string.leave_confirm))
        see(string(R.string.empty_title))
    }

    @Test
    fun us03_renameIsSavedAloneAndCanBeUndone() {
        createStoreThenHome("Leclerc")
        openStorePage("Leclerc")
        type(R.string.field_name, "Super U")
        field(R.string.field_name).performImeAction()
        see(string(R.string.name_changed))
        tap(string(R.string.undo))
        gone(string(R.string.name_changed))
        see("Leclerc")
        type(R.string.field_name, "Carrefour")
        tap(string(R.string.back))
        gone(string(R.string.delete_store))
        home()
        see("Carrefour")
        gone("Leclerc")
    }

    @Test
    fun us03_renameToATakenNameKeepsTheOldName() {
        createStoreThenHome("Leclerc")
        createStoreThenHome("Biocoop")
        openStorePage("Biocoop")
        type(R.string.field_name, "leclerc")
        field(R.string.field_name).performImeAction()
        see(string(R.string.name_taken, "Leclerc"))
        tap(string(R.string.back))
        gone(string(R.string.delete_store))
        home()
        see("Biocoop")
    }

    @Test
    fun us03_deleteAsksFirst() {
        createStoreThenHome("Leclerc")
        openStorePage("Leclerc")
        tap(string(R.string.delete_store))
        see(string(R.string.delete_store_empty))
        tap(string(R.string.keep))
        gone(string(R.string.delete_store_empty))
        tap(string(R.string.delete_store))
        tap(string(R.string.delete))
        see(string(R.string.empty_title))
    }

    @Test
    fun us03_deletingAStoreTellsHowManyProductsAreLost() {
        createStore("Leclerc")
        add("Tomates")
        add("Riz")
        box("Riz").performClick()
        tap(string(R.string.edit))
        tap(string(R.string.delete_store))
        see(app.resources.getQuantityString(R.plurals.delete_store_body, 2, 2, 1))
        tap(string(R.string.delete))
        see(string(R.string.empty_title))
    }

    @Test
    fun storesSurviveRecreation() {
        createStoreThenHome("Leclerc")
        ui.activityRule.scenario.recreate()
        see("Leclerc")
    }

    private fun openStorePage(name: String) {
        tap(name)
        tap(string(R.string.edit))
        see(string(R.string.delete_store))
    }
}
