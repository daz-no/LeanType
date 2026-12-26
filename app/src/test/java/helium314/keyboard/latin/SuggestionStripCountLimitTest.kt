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
class SuggestionStripCountLimitTest {
    private lateinit var latinIme: LatinIME
    private lateinit var host: FrameLayout
    private val switcher get() = KeyboardSwitcher.getInstance()

    @Before
    fun setUp() {
        latinIme = Robolectric.setupService(LatinIME::class.java)
        host = FrameLayout(latinIme)
        Robolectric.buildActivity(Activity::class.java).setup().get().setContentView(host)
    }

    private fun createStripView(): SuggestionStripView {
        val view = switcher.onCreateInputView(latinIme, false)
        host.removeAllViews()
        host.addView(view)
        view.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(1440, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(800, android.view.View.MeasureSpec.AT_MOST)
        )
        view.layout(0, 0, 1440, view.measuredHeight)
        shadowOf(Looper.getMainLooper()).idle()
        return view.findViewById(R.id.suggestion_strip_view)
    }

    private fun sampleSuggestions(count: Int = 8): SuggestedWords {
        val list = ArrayList<SuggestedWordInfo>(count)
        for (i in 0 until count) {
            list.add(
                SuggestedWordInfo(
                    "w$i", "", 100 - i,
                    SuggestedWordInfo.KIND_CORRECTION,
                    Dictionary.DICTIONARY_USER_TYPED, SuggestedWordInfo.NOT_AN_INDEX, SuggestedWordInfo.NOT_A_CONFIDENCE
                )
            )
        }
        return SuggestedWords(
            list, null, list[0],
            mTypedWordValid = false,
            mWillAutoCorrect = false,
            mIsObsoleteSuggestions = false,
            mInputStyle = SuggestedWords.INPUT_STYLE_PREDICTION,
            mSequenceNumber = SuggestedWords.NOT_A_SEQUENCE_NUMBER
        )
    }

    private fun displayedWordCount(stripView: SuggestionStripView): Int {
        val strip = stripView.findViewById<ViewGroup>(R.id.suggestions_strip)
        var words = 0
        for (i in 0 until strip.childCount) {
            if (strip.getChildAt(i) is TextView) words++
        }
        return words
    }

    @Test
    fun respectsConfiguredLimitInNormalToolbar() {
        val prefs = latinIme.prefs()
        prefs.edit(commit = true) {
            putBoolean(Settings.PREF_SPLIT_TOOLBAR, false)
            putBoolean(Settings.PREF_SHOW_SUGGESTIONS, true)
            putBoolean(Settings.PREF_SHOW_DOWNLOAD_BUTTON_IN_TOOLBAR, false)
        }
        val stripView = createStripView()
        val words = sampleSuggestions()

        for (limit in 2..6) {
            prefs.edit(commit = true) { putInt(Settings.PREF_SUGGESTIONS_COUNT_IN_STRIP, limit) }
            stripView.setSuggestions(words, isRtlLanguage = false)
            assertEquals("Expected $limit suggestions in normal toolbar", limit, displayedWordCount(stripView))
        }
    }

    @Test
    fun respectsConfiguredLimitInSplitToolbar() {
        val prefs = latinIme.prefs()
        prefs.edit(commit = true) {
            putBoolean(Settings.PREF_SPLIT_TOOLBAR, true)
            putBoolean(Settings.PREF_SHOW_SUGGESTIONS, true)
            putBoolean(Settings.PREF_SHOW_DOWNLOAD_BUTTON_IN_TOOLBAR, false)
        }
        val stripView = createStripView()
        val words = sampleSuggestions()

        for (limit in 2..6) {
            prefs.edit(commit = true) { putInt(Settings.PREF_SUGGESTIONS_COUNT_IN_STRIP, limit) }
            stripView.setSuggestions(words, isRtlLanguage = false)
            assertEquals("Expected $limit suggestions in split toolbar", limit, displayedWordCount(stripView))
        }
    }
}
