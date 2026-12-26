// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.suggestions

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.BlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat
import androidx.core.graphics.ColorUtils
import helium314.keyboard.event.HapticEvent
import helium314.keyboard.keyboard.KeyboardActionListenerImpl
import helium314.keyboard.keyboard.internal.KeyboardIconsSet
import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode
import helium314.keyboard.latin.AudioAndHapticFeedbackManager
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.Colors
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.ToolbarKey
import helium314.keyboard.latin.utils.dpToPx
import helium314.keyboard.latin.utils.getAllAvailableToolbarKeys
import helium314.keyboard.latin.utils.getEnabledToolbarKeys
import helium314.keyboard.latin.utils.getPinnedToolbarKeys
import helium314.keyboard.latin.utils.getStringResourceOrName
import helium314.keyboard.latin.utils.isBrightColor
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SettingsActivity2
import java.util.Locale

class ToolbarToolsPanelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val scrollView: ScrollView
    private val gridContainer: LinearLayout
    private val bottomBar: LinearLayout
    private val editButton: ImageButton

    var onToolSelected: ((ToolbarKey) -> Unit)? = null
    var onEditToolbarClicked: (() -> Unit)? = null

    init {
        orientation = VERTICAL
        val padH = 14.dpToPx(resources)
        val padTop = 10.dpToPx(resources)
        val padBottom = 6.dpToPx(resources)

        gridContainer = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(padH, padTop, padH, padBottom)
        }

        scrollView = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = OVER_SCROLL_IF_CONTENT_SCROLLS
            addView(
                gridContainer,
                LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            )
        }
        addView(scrollView, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))

        editButton = ImageButton(context).apply {
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setImageDrawable(ContextCompat.getDrawable(context, R.drawable.ic_toolbar_edit)?.mutate())
            contentDescription = context.getString(R.string.toolbar_keys)
            val pH = 14.dpToPx(resources)
            val pV = 6.dpToPx(resources)
            setPadding(pH, pV, pH, pV)
            setOnClickListener {
                AudioAndHapticFeedbackManager.getInstance()
                    .performHapticAndAudioFeedback(KeyCode.NOT_SPECIFIED, this, HapticEvent.KEY_PRESS)
                onEditToolbarClicked?.invoke()
                val intent = Intent(context, SettingsActivity2::class.java).apply {
                    putExtra("screen", "toolbar")
                    putExtra("from_ime", true)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                context.startActivity(intent)
            }
        }

        bottomBar = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            setPadding(padH, 4.dpToPx(resources), padH, 8.dpToPx(resources))
            addView(
                editButton,
                LayoutParams(54.dpToPx(resources), 34.dpToPx(resources))
            )
        }
        addView(bottomBar, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    fun populate(colors: Colors) {
        colors.setBackground(this, ColorType.MAIN_BACKGROUND)
        gridContainer.removeAllViews()
        scrollView.scrollTo(0, 0)

        val prefs = context.prefs()
        val topKeys = (getEnabledToolbarKeys(prefs) + getPinnedToolbarKeys(prefs)).toSet()
        val allKeys = getAllAvailableToolbarKeys(prefs)
        val drawerKeys = allKeys.filterNot { it in topKeys }.ifEmpty { allKeys }

        val rowGap = 10.dpToPx(resources)
        val colGap = 10.dpToPx(resources)
        val pillHeight = 48.dpToPx(resources)

        var i = 0
        while (i < drawerKeys.size) {
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    if (i > 0) topMargin = rowGap
                }
            }
            val leftPill = createToolPill(drawerKeys[i], colors)
            row.addView(
                leftPill,
                LayoutParams(0, pillHeight, 1f).apply {
                    marginEnd = colGap / 2
                }
            )
            if (i + 1 < drawerKeys.size) {
                val rightPill = createToolPill(drawerKeys[i + 1], colors)
                row.addView(
                    rightPill,
                    LayoutParams(0, pillHeight, 1f).apply {
                        marginStart = colGap / 2
                    }
                )
            } else {
                val spacer = android.view.View(context)
                row.addView(
                    spacer,
                    LayoutParams(0, pillHeight, 1f).apply {
                        marginStart = colGap / 2
                    }
                )
            }
            gridContainer.addView(row)
            i += 2
        }

        styleEditButton(colors)
    }

    private fun styleEditButton(colors: Colors) {
        val textColor = colors.get(ColorType.KEY_TEXT)
        val strokeColor = ColorUtils.setAlphaComponent(textColor, 110)
        val shape = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999f
            setColor(Color.TRANSPARENT)
            setStroke(1.dpToPx(resources).coerceAtLeast(1), strokeColor)
        }
        val rippleColor = ColorUtils.setAlphaComponent(textColor, 50)
        editButton.background = RippleDrawable(ColorStateList.valueOf(rippleColor), shape, shape)
        editButton.drawable?.colorFilter =
            BlendModeColorFilterCompat.createBlendModeColorFilterCompat(textColor, BlendModeCompat.SRC_IN)
    }

    private fun isKeyActive(key: ToolbarKey): Boolean {
        val settingsValues = Settings.getValues()
        return when (key) {
            ToolbarKey.INCOGNITO -> context.prefs().getBoolean(Settings.PREF_ALWAYS_INCOGNITO_MODE, Defaults.PREF_ALWAYS_INCOGNITO_MODE)
            ToolbarKey.ONE_HANDED -> settingsValues.mOneHandedModeEnabled
            ToolbarKey.SPLIT -> settingsValues.mIsSplitKeyboardEnabled
            ToolbarKey.AUTOCORRECT -> settingsValues.mAutoCorrectionEnabledPerUserSettings
            ToolbarKey.AUTO_CAP -> settingsValues.mAutoCap
            ToolbarKey.FORCE_AUTO_CAPS -> settingsValues.mAutoCap && settingsValues.mForceAutoCaps
            ToolbarKey.SELECT_MODE -> KeyboardActionListenerImpl.sPersistentSelectionModeActive
            ToolbarKey.FONT_STYLE -> helium314.keyboard.latin.style.UnicodeStyleEngine.isLiveStyleActive()
            else -> false
        }
    }

    private fun createToolPill(key: ToolbarKey, colors: Colors): LinearLayout {
        val active = isKeyActive(key)
        val bgColor = if (active) {
            colors.get(ColorType.TOOL_BAR_KEY_ENABLED_BACKGROUND)
        } else {
            colors.get(ColorType.TOOL_BAR_EXPAND_KEY_BACKGROUND)
        }
        val fgColor = if (active) {
            val opaqueBg = if (Color.alpha(bgColor) < 255) ColorUtils.compositeColors(bgColor, Color.BLACK) else bgColor
            val isLightBg = isBrightColor(bgColor) ||
                ColorUtils.calculateContrast(Color.DKGRAY, opaqueBg) > ColorUtils.calculateContrast(Color.WHITE, opaqueBg)
            if (isLightBg) Color.DKGRAY else colors.get(ColorType.ACTION_KEY_ICON)
        } else {
            colors.get(ColorType.KEY_TEXT)
        }

        val shape = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 999f
            setColor(bgColor)
        }
        val rippleColor = ColorUtils.setAlphaComponent(fgColor, 55)
        val ripple = RippleDrawable(ColorStateList.valueOf(rippleColor), shape, shape)

        val pill = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = ripple
            isClickable = true
            isFocusable = true
            setPadding(16.dpToPx(resources), 0, 14.dpToPx(resources), 0)
            setOnClickListener {
                AudioAndHapticFeedbackManager.getInstance()
                    .performHapticAndAudioFeedback(KeyCode.NOT_SPECIFIED, this, HapticEvent.KEY_PRESS)
                onToolSelected?.invoke(key)
            }
        }

        val iconSize = 20.dpToPx(resources)
        val iconView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            val drawable = KeyboardIconsSet.instance.getNewDrawable(key.name, context)?.mutate()
            if (drawable != null) {
                drawable.colorFilter = BlendModeColorFilterCompat.createBlendModeColorFilterCompat(fgColor, BlendModeCompat.SRC_IN)
                setImageDrawable(drawable)
            }
        }
        pill.addView(iconView, LayoutParams(iconSize, iconSize))

        val label = key.name.lowercase(Locale.US).getStringResourceOrName("", context)
        val textView = TextView(context).apply {
            text = label
            setTextColor(fgColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL
        }
        pill.addView(
            textView,
            LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 12.dpToPx(resources)
            }
        )

        return pill
    }
}
