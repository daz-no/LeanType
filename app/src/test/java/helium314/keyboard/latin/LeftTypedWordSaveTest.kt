// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin

import android.app.Activity
import android.os.Looper
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.SuggestedWords.SuggestedWordInfo
import helium314.keyboard.latin.dictionary.Dictionary
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.suggestions.SuggestionStripLayoutHelper
import helium314.keyboard.latin.suggestions.SuggestionStripView
import helium314.keyboard.latin.utils.prefs
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class LeftTypedWordSaveTest {
    private lateinit var latinIme: LatinIME
    private lateinit var host: FrameLayout
    private val switcher get() = KeyboardSwitcher.getInstance()

    @Before
    fun setUp() {
        latinIme = Robolectric.setupService(LatinIME::class.java)
        host = FrameLayout(latinIme)
        Robolectric.buildActivity(Activity::class.java).setup().get().setContentView(host)
    }

    @Test
    fun leftTypedWordPositionMapping() {
        // count = 3 (center = 1): 0 -> left(0), 1 -> center(1), 2 -> right(2)
        assertEquals(0, SuggestionStripLayoutHelper.getLeftTypedWordPosition(0, 3, 1))
        assertEquals(1, SuggestionStripLayoutHelper.getLeftTypedWordPosition(1, 3, 1))
        assertEquals(2, SuggestionStripLayoutHelper.getLeftTypedWordPosition(2, 3, 1))
        assertEquals(-1, SuggestionStripLayoutHelper.getLeftTypedWordPosition(3, 3, 1))

        // count = 2 (center = 1): 0 -> left(0), 1 -> right(1)
        assertEquals(0, SuggestionStripLayoutHelper.getLeftTypedWordPosition(0, 2, 1))
        assertEquals(1, SuggestionStripLayoutHelper.getLeftTypedWordPosition(1, 2, 1))

        // count = 5 (center = 2): 0 -> 0, 1 -> 2, 2 -> 3, 3 -> 1, 4 -> 4
        assertEquals(0, SuggestionStripLayoutHelper.getLeftTypedWordPosition(0, 5, 2))
        assertEquals(2, SuggestionStripLayoutHelper.getLeftTypedWordPosition(1, 5, 2))
        assertEquals(3, SuggestionStripLayoutHelper.getLeftTypedWordPosition(2, 5, 2))
        assertEquals(1, SuggestionStripLayoutHelper.getLeftTypedWordPosition(3, 5, 2))
        assertEquals(4, SuggestionStripLayoutHelper.getLeftTypedWordPosition(4, 5, 2))
    }

    @Test
    fun displaysTypedWordOnLeftQuotedWhenUnknownAndPlainWhenValid() {
        val prefs = latinIme.prefs()
        prefs.edit(commit = true) {
            putBoolean(Settings.PREF_LEFT_TYPED_WORD_SAVE, true)
            putBoolean(Settings.PREF_CENTER_TYPED_WORD, false)
            putBoolean(Settings.PREF_SHOW_SUGGESTIONS, true)
            putBoolean(Settings.PREF_SHOW_DOWNLOAD_BUTTON_IN_TOOLBAR, false)
            putInt(Settings.PREF_SUGGESTIONS_COUNT_IN_STRIP, 3)
        }

        val view = switcher.onCreateInputView(latinIme, false)
        host.removeAllViews()
        host.addView(view)
        view.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(1233, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(900, android.view.View.MeasureSpec.AT_MOST)
        )
        view.layout(0, 0, 1233, view.measuredHeight)
        shadowOf(Looper.getMainLooper()).idle()

        val stripView = view.findViewById<SuggestionStripView>(R.id.suggestion_strip_view)
        val strip = stripView.findViewById<ViewGroup>(R.id.suggestions_strip)

        val typed = SuggestedWordInfo(
            "xyzzy", "", SuggestedWordInfo.MAX_SCORE, SuggestedWordInfo.KIND_TYPED,
            Dictionary.DICTIONARY_USER_TYPED, SuggestedWordInfo.NOT_AN_INDEX, SuggestedWordInfo.NOT_A_CONFIDENCE
        )
        val cand1 = SuggestedWordInfo(
            "fuzzy", "", 100, SuggestedWordInfo.KIND_CORRECTION,
            Dictionary.DICTIONARY_USER_TYPED, SuggestedWordInfo.NOT_AN_INDEX, SuggestedWordInfo.NOT_A_CONFIDENCE
        )
        val cand2 = SuggestedWordInfo(
            "dizzy", "", 90, SuggestedWordInfo.KIND_CORRECTION,
            Dictionary.DICTIONARY_USER_TYPED, SuggestedWordInfo.NOT_AN_INDEX, SuggestedWordInfo.NOT_A_CONFIDENCE
        )

        val unknownWords = SuggestedWords(
            arrayListOf(typed, cand1, cand2), null, typed,
            mTypedWordValid = false, mWillAutoCorrect = true, mIsObsoleteSuggestions = false,
            mInputStyle = SuggestedWords.INPUT_STYLE_TYPING, mSequenceNumber = 1
        )
        stripView.setSuggestions(unknownWords, isRtlLanguage = false)
        val unknownLabels = (0 until strip.childCount).mapNotNull { (strip.getChildAt(it) as? TextView)?.text?.toString() }
        assertEquals(listOf("\"xyzzy\"", "fuzzy", "dizzy"), unknownLabels)

        val validWords = SuggestedWords(
            arrayListOf(typed, cand1, cand2), null, typed,
            mTypedWordValid = true, mWillAutoCorrect = false, mIsObsoleteSuggestions = false,
            mInputStyle = SuggestedWords.INPUT_STYLE_TYPING, mSequenceNumber = 2
        )
        stripView.setSuggestions(validWords, isRtlLanguage = false)
        val validLabels = (0 until strip.childCount).mapNotNull { (strip.getChildAt(it) as? TextView)?.text?.toString() }
        assertEquals(listOf("xyzzy", "fuzzy", "dizzy"), validLabels)
    }
}
