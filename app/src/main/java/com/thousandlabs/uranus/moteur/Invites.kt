package com.thousandlabs.uranus.moteur

import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSession.PermissionDelegate.MediaCallback
import org.mozilla.geckoview.GeckoSession.PermissionDelegate.MediaSource
import org.mozilla.geckoview.GeckoSession.PromptDelegate.PromptResponse

/** Fenêtres demandées par les pages (alertes, listes déroulantes, autorisations…). */
sealed class Invite {
    abstract val onglet: Onglet?

    class Alerte(override val onglet: Onglet?, val titre: String?, val message: String, val prompt: GeckoSession.PromptDelegate.AlertPrompt, val r: GeckoResult<PromptResponse>) : Invite()
    class Confirmation(override val onglet: Onglet?, val titre: String?, val message: String, val prompt: GeckoSession.PromptDelegate.ButtonPrompt, val r: GeckoResult<PromptResponse>) : Invite()
    class Saisie(override val onglet: Onglet?, val titre: String?, val message: String, val defaut: String, val prompt: GeckoSession.PromptDelegate.TextPrompt, val r: GeckoResult<PromptResponse>) : Invite()
    class Identification(override val onglet: Onglet?, val titre: String?, val message: String, val prompt: GeckoSession.PromptDelegate.AuthPrompt, val r: GeckoResult<PromptResponse>) : Invite()
    class Choix(override val onglet: Onglet?, val prompt: GeckoSession.PromptDelegate.ChoicePrompt, val r: GeckoResult<PromptResponse>) : Invite()
    class Couleur(override val onglet: Onglet?, val prompt: GeckoSession.PromptDelegate.ColorPrompt, val r: GeckoResult<PromptResponse>) : Invite()
    class DateHeure(override val onglet: Onglet?, val prompt: GeckoSession.PromptDelegate.DateTimePrompt, val r: GeckoResult<PromptResponse>) : Invite()
    class Fenetre(override val onglet: Onglet?, val cible: String?, val prompt: GeckoSession.PromptDelegate.PopupPrompt, val r: GeckoResult<PromptResponse>) : Invite()
    class Renvoi(override val onglet: Onglet?, val prompt: GeckoSession.PromptDelegate.RepostConfirmPrompt, val r: GeckoResult<PromptResponse>) : Invite()
    class Quitter(override val onglet: Onglet?, val prompt: GeckoSession.PromptDelegate.BeforeUnloadPrompt, val r: GeckoResult<PromptResponse>) : Invite()
    class Autorisation(override val onglet: Onglet?, val site: String, val type: Int, val r: GeckoResult<Int>) : Invite()
    class Media(
        override val onglet: Onglet?, val site: String,
        val videos: Array<MediaSource>?, val audios: Array<MediaSource>?, val rappel: MediaCallback
    ) : Invite()
    class MenuLien(override val onglet: Onglet?, val element: GeckoSession.ContentDelegate.ContextElement) : Invite()
    class Telechargement(override val onglet: Onglet?, val nom: String, val type: String, val taille: Long, val source: String, val flux: java.io.InputStream) : Invite()
    class Fichier(override val onglet: Onglet?, val prompt: GeckoSession.PromptDelegate.FilePrompt, val r: GeckoResult<PromptResponse>) : Invite()
}
