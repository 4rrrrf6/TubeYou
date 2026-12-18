package com.example.adaptive

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.example.model.DeviceLayoutOverride
import com.example.model.NavMode
import com.example.model.UserSettings

@Immutable
data class DeviceAdaptiveProfile(
    val widthSizeClass: WindowWidthSizeClass,
    val heightSizeClass: WindowHeightSizeClass,
    val availableWidthDp: Dp,
    val availableHeightDp: Dp,
    val isLandscape: Boolean,
    val aspectRatio: Float,
    val densityDpi: Int,
    val isTouchScreen: Boolean,
    val isFoldable: Boolean,
    val isTabletopPosture: Boolean,
    val isBookPosture: Boolean,
    val hingeTopRatio: Float,
    val isTabletLayout: Boolean,
    val useNavigationRail: Boolean,
    val homeGridColumns: Int,
    val libraryGridColumns: Int,
    val useDualPaneSettings: Boolean,
    val useSideRecommendationsInPlayer: Boolean,
    val deviceCategoryLabel: String,
)

tailrec fun Context?.findActivity(): Activity? =
    when (this) {
      is Activity -> this
      is ContextWrapper -> baseContext.findActivity()
      else -> null
    }

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun rememberDeviceAdaptiveProfile(settings: UserSettings): DeviceAdaptiveProfile {
  val context = LocalContext.current
  val activity = context.findActivity()
  val config = LocalConfiguration.current
  val density = LocalDensity.current

  val windowSizeClass: WindowSizeClass? =
      activity?.let { calculateWindowSizeClass(it) }

  val widthClass = windowSizeClass?.widthSizeClass ?: when {
    config.screenWidthDp >= 840 -> WindowWidthSizeClass.Expanded
    config.screenWidthDp >= 600 -> WindowWidthSizeClass.Medium
    else -> WindowWidthSizeClass.Compact
  }
  val heightClass = windowSizeClass?.heightSizeClass ?: when {
    config.screenHeightDp >= 900 -> WindowHeightSizeClass.Expanded
    config.screenHeightDp >= 480 -> WindowHeightSizeClass.Medium
    else -> WindowHeightSizeClass.Compact
  }

  val layoutInfo by
      produceState<androidx.window.layout.WindowLayoutInfo?>(
          initialValue = null,
          key1 = activity,
      ) {
        if (activity != null) {
          WindowInfoTracker.getOrCreate(activity)
              .windowLayoutInfo(activity)
              .collect { value = it }
        }
      }

  val foldingFeature =
      if (settings.foldableSupport) {
        layoutInfo?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull()
      } else null

  val isFoldable = foldingFeature != null
  val isTabletop =
      foldingFeature?.state == FoldingFeature.State.HALF_OPENED &&
          foldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL
  val isBook =
      foldingFeature?.state == FoldingFeature.State.HALF_OPENED &&
          foldingFeature.orientation == FoldingFeature.Orientation.VERTICAL

  val availW = config.screenWidthDp.dp
  val availH = config.screenHeightDp.dp
  val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE || availW > availH
  val aspectRatio =
      if (availH.value > 0f) availW.value / availH.value else 16f / 9f

  val hingeTopRatio =
      if (foldingFeature != null && availH.value > 0f) {
        val hingeCenterPx = foldingFeature.bounds.centerY().toFloat()
        val totalPx = with(density) { availH.toPx() }.coerceAtLeast(1f)
        (hingeCenterPx / totalPx).coerceIn(0.3f, 0.7f)
      } else 0.5f

  val isTouchScreen = config.touchscreen != Configuration.TOUCHSCREEN_NOTOUCH

  val autoIsTablet =
      widthClass != WindowWidthSizeClass.Compact ||
          (config.smallestScreenWidthDp >= 600)

  val resolvedIsTablet =
      when {
        !settings.autoAdaptDevice &&
            settings.resolvedDeviceOverride == DeviceLayoutOverride.PHONE -> false
        !settings.autoAdaptDevice &&
            settings.resolvedDeviceOverride == DeviceLayoutOverride.TABLET -> true
        settings.resolvedDeviceOverride == DeviceLayoutOverride.PHONE -> false
        settings.resolvedDeviceOverride == DeviceLayoutOverride.TABLET -> true
        else -> autoIsTablet
      }

  val useRail =
      when (settings.resolvedNavMode) {
        NavMode.BOTTOM -> false
        NavMode.RAIL -> true
        NavMode.AUTO -> resolvedIsTablet || (isLandscape && availW >= 600.dp)
      }

  val autoHomeCols =
      when {
        availW >= 1100.dp -> 4
        availW >= 840.dp -> 3
        availW >= 600.dp -> 2
        isLandscape -> 2
        else -> 1
      }

  val resolvedHomeCols =
      when {
        settings.homeColumns in 1..6 -> settings.homeColumns
        resolvedIsTablet -> settings.tabletColumns.coerceIn(2, 5).let {
          if (availW >= 1000.dp) maxOf(it, 3) else if (availW < 680.dp) 2 else it
        }
        else -> autoHomeCols
      }

  val libraryCols =
      when {
        availW >= 960.dp -> 3
        availW >= 600.dp || isLandscape -> 2
        else -> 1
      }

  val deviceLabel =
      when {
        isTabletop -> "Plegable (Modo Tabletop)"
        isBook -> "Plegable (Modo Libro)"
        isFoldable -> "Dispositivo Plegable"
        resolvedIsTablet && isLandscape -> "Tablet Horizontal"
        resolvedIsTablet -> "Tablet Vertical"
        isLandscape -> "Teléfono Horizontal"
        else -> "Teléfono Vertical"
      }

  return DeviceAdaptiveProfile(
      widthSizeClass = widthClass,
      heightSizeClass = heightClass,
      availableWidthDp = availW,
      availableHeightDp = availH,
      isLandscape = isLandscape,
      aspectRatio = aspectRatio,
      densityDpi = config.densityDpi,
      isTouchScreen = isTouchScreen,
      isFoldable = isFoldable,
      isTabletopPosture = isTabletop,
      isBookPosture = isBook,
      hingeTopRatio = hingeTopRatio,
      isTabletLayout = resolvedIsTablet,
      useNavigationRail = useRail,
      homeGridColumns = resolvedHomeCols,
      libraryGridColumns = libraryCols,
      useDualPaneSettings = resolvedIsTablet || availW >= 720.dp,
      useSideRecommendationsInPlayer = (resolvedIsTablet && isLandscape) || availW >= 840.dp || isBook,
      deviceCategoryLabel = deviceLabel,
  )
}
