package com.example.ui.components.parking

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.location.Location
import android.view.MotionEvent
import android.view.View
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.createBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.data.ParkedLocation
import com.example.data.location.CompassSensorHelper
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.util.VibrationHelper
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

private fun ensureOsmConfigured(context: Context) {
    val cfg = Configuration.getInstance()
    cfg.userAgentValue = "${BuildConfig.APPLICATION_ID}/${BuildConfig.VERSION_NAME}"
    val basePath = File(context.cacheDir, "osmdroid")
    val tileCache = File(basePath, "tiles")
    cfg.osmdroidBasePath = basePath
    cfg.osmdroidTileCache = tileCache
}

@SuppressLint("ClickableViewAccessibility")
private fun createSmoothOsmMapView(
    context: Context,
    initialLat: Double,
    initialLon: Double,
    initialZoom: Double,
    onTouchDraggingChanged: ((Boolean) -> Unit)? = null
): MapView {
    ensureOsmConfigured(context)
    return MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        isFlingEnabled = true
        isTilesScaledToDpi = true
        minZoomLevel = 4.0
        maxZoomLevel = 20.5
        setLayerType(View.LAYER_TYPE_HARDWARE, null)
        controller.setZoom(initialZoom)
        controller.setCenter(GeoPoint(initialLat, initialLon))

        // Prevent parent Compose verticalScroll from intercepting pan & pinch-zoom touches
        setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_MOVE,
                MotionEvent.ACTION_POINTER_DOWN -> {
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                    onTouchDraggingChanged?.invoke(true)
                }
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    v.parent?.requestDisallowInterceptTouchEvent(false)
                    onTouchDraggingChanged?.invoke(false)
                }
            }
            false
        }
    }
}

private fun applyDarkModeMapFilter(mapView: MapView, isDark: Boolean) {
    if (isDark) {
        val inverseMatrix = ColorMatrix(
            floatArrayOf(
                -0.88f, 0f, 0f, 0f, 235f,
                0f, -0.88f, 0f, 0f, 235f,
                0f, 0f, -0.88f, 0f, 240f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        mapView.overlayManager.tilesOverlay.setColorFilter(ColorMatrixColorFilter(inverseMatrix))
    } else {
        mapView.overlayManager.tilesOverlay.setColorFilter(null)
    }
}

/**
 * Interactive OpenStreetMap view via osmdroid (zero API key required).
 * Uses persistent Marker instances and touch-interception protection for 60/120fps pan & pinch-zoom.
 */
@Composable
fun ParkingOsmMapView(
    parkedLocation: ParkedLocation,
    userLocation: Location?,
    strings: AppStrings,
    modifier: Modifier = Modifier,
    onMapTouchChanged: (Boolean) -> Unit = {}
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnTouchChanged by rememberUpdatedState(onMapTouchChanged)

    val carColorArgb = tokens.primaryAccent.toArgb()
    val userColorArgb = tokens.statusGreen.toArgb()

    val carPinDrawable = remember(carColorArgb) {
        createPinDrawable(context, carColorArgb, sizePx = 68, innerWhite = true)
    }
    val userDotDrawable = remember(userColorArgb) {
        createPinDrawable(context, userColorArgb, sizePx = 42, innerWhite = true)
    }

    val mapView = remember(context) {
        createSmoothOsmMapView(
            context = context,
            initialLat = parkedLocation.lat,
            initialLon = parkedLocation.lon,
            initialZoom = 18.0,
            onTouchDraggingChanged = { dragging -> latestOnTouchChanged(dragging) }
        )
    }

    // Persistent markers added once so pan/zoom animations are never interrupted by recomposition
    val carMarker = remember(mapView) {
        Marker(mapView).apply {
            position = GeoPoint(parkedLocation.lat, parkedLocation.lon)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = carPinDrawable
            mapView.overlays.add(this)
        }
    }
    val userMarker = remember(mapView) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = userDotDrawable
            infoWindow = null
            setEnabled(false)
            mapView.overlays.add(this)
        }
    }

    remember(mapView, tokens.isDark) {
        applyDarkModeMapFilter(mapView, tokens.isDark)
        true
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.timelineTrackColor.copy(alpha = 0.35f))
        ) {
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize(),
                update = { mv ->
                    var changed = false

                    val curCarPos = carMarker.position
                    if (curCarPos == null || curCarPos.latitude != parkedLocation.lat || curCarPos.longitude != parkedLocation.lon) {
                        carMarker.position = GeoPoint(parkedLocation.lat, parkedLocation.lon)
                        changed = true
                    }
                    carMarker.title = parkedLocation.address.ifBlank { strings.parkingTitle }
                    carMarker.snippet = parkedLocation.note.takeIf { it.isNotBlank() }
                    carMarker.icon = carPinDrawable

                    if (userLocation != null) {
                        val curUserPos = userMarker.position
                        if (!userMarker.isEnabled ||
                            curUserPos == null ||
                            curUserPos.latitude != userLocation.latitude ||
                            curUserPos.longitude != userLocation.longitude
                        ) {
                            userMarker.position = GeoPoint(userLocation.latitude, userLocation.longitude)
                            userMarker.isEnabled = true
                            changed = true
                        }
                        userMarker.icon = userDotDrawable
                    } else if (userMarker.isEnabled) {
                        userMarker.isEnabled = false
                        changed = true
                    }

                    if (changed) {
                        mv.postInvalidate()
                    }
                }
            )

            // Floating "Center on car" button
            SmallFloatingActionButton(
                onClick = {
                    VibrationHelper.click(context)
                    mapView.controller.animateTo(GeoPoint(parkedLocation.lat, parkedLocation.lon), 18.0, 400L)
                },
                shape = CircleShape,
                containerColor = tokens.cardBackground,
                contentColor = tokens.primaryAccent,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = strings.parkingCenterOnCar,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Open turn-by-turn walking navigation in Google Maps
        Button(
            onClick = {
                VibrationHelper.click(context)
                CompassSensorHelper.openGoogleMapsNavigation(
                    context = context,
                    lat = parkedLocation.lat,
                    lon = parkedLocation.lon,
                    label = parkedLocation.address.ifBlank { strings.parkingTitle }
                )
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Directions,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.parkingOpenGoogleMaps,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * Interactive pin-drop map allowing the user to pan & zoom fluidly and place the exact
 * parking spot under the center crosshair pin before saving.
 */
@Composable
fun ParkingPinPickerMapView(
    initialLat: Double,
    initialLon: Double,
    userLocation: Location?,
    hintText: String,
    recenterContentDescription: String,
    onCenterChanged: (lat: Double, lon: Double) -> Unit,
    modifier: Modifier = Modifier,
    onMapTouchChanged: (Boolean) -> Unit = {}
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnCenterChanged by rememberUpdatedState(onCenterChanged)
    val latestOnTouchChanged by rememberUpdatedState(onMapTouchChanged)

    var isDragging by remember { mutableStateOf(false) }
    val pinLiftOffset by animateDpAsState(
        targetValue = if (isDragging) (-10).dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pinLift"
    )

    val userColorArgb = tokens.statusGreen.toArgb()
    val userDotDrawable = remember(userColorArgb) {
        createPinDrawable(context, userColorArgb, sizePx = 40, innerWhite = true)
    }

    val mapView = remember(context) {
        createSmoothOsmMapView(
            context = context,
            initialLat = initialLat,
            initialLon = initialLon,
            initialZoom = 18.8,
            onTouchDraggingChanged = { dragging ->
                isDragging = dragging
                latestOnTouchChanged(dragging)
            }
        ).apply {
            addMapListener(object : MapListener {
                override fun onScroll(event: ScrollEvent?): Boolean {
                    val c = mapCenter
                    latestOnCenterChanged(c.latitude, c.longitude)
                    return false
                }

                override fun onZoom(event: ZoomEvent?): Boolean {
                    val c = mapCenter
                    latestOnCenterChanged(c.latitude, c.longitude)
                    return false
                }
            })
        }
    }

    val userMarker = remember(mapView) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = userDotDrawable
            infoWindow = null
            setEnabled(false)
            mapView.overlays.add(this)
        }
    }

    remember(mapView, tokens.isDark) {
        applyDarkModeMapFilter(mapView, tokens.isDark)
        true
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(275.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.timelineTrackColor.copy(alpha = 0.35f))
    ) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { mv ->
                if (userLocation != null) {
                    val cur = userMarker.position
                    if (!userMarker.isEnabled ||
                        cur == null ||
                        cur.latitude != userLocation.latitude ||
                        cur.longitude != userLocation.longitude
                    ) {
                        userMarker.position = GeoPoint(userLocation.latitude, userLocation.longitude)
                        userMarker.isEnabled = true
                        userMarker.icon = userDotDrawable
                        mv.postInvalidate()
                    }
                }
            }
        )

        // Subtle instruction pill at the top of the picker map
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp, start = 12.dp, end = 12.dp)
                .clip(RoundedCornerShape(50))
                .background(tokens.cardBackground.copy(alpha = 0.92f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = hintText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary
            )
        }

        // Fixed center drop-pin crosshair (lifts smoothly while panning, drops when released)
        Box(
            modifier = Modifier.align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            // Exact ground target dot
            Box(
                modifier = Modifier
                    .size(if (isDragging) 10.dp else 7.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
            )
            // Pin icon anchored right above the ground target dot
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = tokens.primaryAccent,
                modifier = Modifier
                    .offset(y = (-20).dp + pinLiftOffset)
                    .size(44.dp)
            )
        }

        // Recenter on current live GPS button
        if (userLocation != null) {
            SmallFloatingActionButton(
                onClick = {
                    VibrationHelper.click(context)
                    mapView.controller.animateTo(
                        GeoPoint(userLocation.latitude, userLocation.longitude),
                        18.8,
                        380L
                    )
                    latestOnCenterChanged(userLocation.latitude, userLocation.longitude)
                },
                shape = CircleShape,
                containerColor = tokens.cardBackground,
                contentColor = tokens.primaryAccent,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = recenterContentDescription,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun createPinDrawable(
    context: Context,
    fillColorArgb: Int,
    sizePx: Int,
    innerWhite: Boolean
): BitmapDrawable {
    val bmp = createBitmap(sizePx, sizePx)
    val canvas = Canvas(bmp)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val outerR = sizePx * 0.44f

    // Soft halo
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColorArgb
        alpha = 64
    }
    canvas.drawCircle(cx, cy, sizePx * 0.49f, haloPaint)

    // Crisp white border
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    canvas.drawCircle(cx, cy, outerR, borderPaint)

    // Main colored circle
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColorArgb
    }
    canvas.drawCircle(cx, cy, outerR * 0.80f, fillPaint)

    if (innerWhite) {
        val centerDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
        }
        canvas.drawCircle(cx, cy, outerR * 0.28f, centerDot)
    }

    return BitmapDrawable(context.resources, bmp)
}
