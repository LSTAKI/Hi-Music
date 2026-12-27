package app.himusic.android.preferences

import app.himusic.android.GlobalPreferencesHolder
import app.himusic.android.preferences.OldPreferences.ColorPaletteMode
import app.himusic.android.preferences.OldPreferences.ColorPaletteName
import app.himusic.core.ui.BuiltInFontFamily
import app.himusic.core.ui.ColorMode
import app.himusic.core.ui.ColorSource
import app.himusic.core.ui.Darkness
import app.himusic.core.ui.ThumbnailRoundness

object AppearancePreferences : GlobalPreferencesHolder() {
    var colorSource by enum(ColorSource.MaterialYou)
    var colorMode by enum(ColorMode.Dark)
    var darkness by enum(
        when (OldPreferences.oldColorPaletteName) {
            ColorPaletteName.Default, ColorPaletteName.Dynamic, ColorPaletteName.MaterialYou -> Darkness.Normal
            ColorPaletteName.PureBlack -> Darkness.PureBlack
            ColorPaletteName.AMOLED -> Darkness.AMOLED
        }
    )
    var thumbnailRoundness by enum(ThumbnailRoundness.Medium)
    var fontFamily by enum(BuiltInFontFamily.Poppins)
    var applyFontPadding by boolean(false)
    val isShowingThumbnailInLockscreenProperty = boolean(true)
    var isShowingThumbnailInLockscreen by isShowingThumbnailInLockscreenProperty
    var swipeToHideSong by boolean(false)
    var swipeToHideSongConfirm by boolean(true)
    var maxThumbnailSize by int(1920)
    var hideExplicit by boolean(false)
    var autoPip by boolean(false)
    var openPlayer by boolean(true)
}
