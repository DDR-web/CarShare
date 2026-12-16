package com.example.ui.components.parking

import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.location.Location
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

/**
 * Interactive OpenStreetMap view via osmdroid (zero API key required).
 * Displays the parked car marker, live user position dot, a center-on-car FAB,
 * and a button to launch turn-by-turn walking navigation in Google Maps.
 */
@Composable
fun ParkingOsmMapView(
    parkedLocation: ParkedLocation,
    userLocation: Location?,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val tokens = LocalThemeTokens.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Configure osmdroid tile cache inside app cacheDir (zero external storage permissions)
    remember(context) {
        val cfg = Configuration.getInstance()
        cfg.userAgentValue = "${BuildConfig.APPLICATION_ID}/${BuildConfig.VERSION_NAME}"
        val basePath = File(context.cacheDir, "osmdroid")
        val tileCache = File(basePath, "tiles")
        cfg.osmdroidBasePath = basePath
        cfg.osmdroidTileCache = tileCache
        true
    }

    val carColorArgb = tokens.primaryAccent.toArgb()
    val userColorArgb = tokens.statusGreen.toArgb()

    val carPinDrawable = remember(carColorArgb) {
        createPinDrawable(context, carColorArgb, sizePx = 68, innerWhite = true)
    }
    val userDotDrawable = remember(userColorArgb) {
        createPinDrawable(context, userColorArgb, sizePx = 42, innerWhite = true)
    }

    val mapView = remember(context) {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(17.5)
            controller.setCenter(GeoPoint(parkedLocation.lat, parkedLocation.lon))
        }
    }

    // Apply subtle dark-mode tile inversion filter when dark theme is active
    remember(mapView, tokens.isDark) {
        if (tokens.isDark) {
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
                .height(270.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(tokens.timelineTrackColor.copy(alpha = 0.35f))
        ) {
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize(),
                update = { mv ->
                    mv.overlays.clear()

                    // Parked car marker
                    val carPoint = GeoPoint(parkedLocation.lat, parkedLocation.lon)
                    val carMarker = Marker(mv).apply {
                        position = carPoint
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = parkedLocation.address.ifBlank { strings.parkingTitle }
                        snippet = parkedLocation.note.takeIf { it.isNotBlank() }
                        icon = carPinDrawable
                    }
                    mv.overlays.add(carMarker)

                    // Live user position marker
                    if (userLocation != null) {
                        val userMarker = Marker(mv).apply {
                            position = GeoPoint(userLocation.latitude, userLocation.longitude)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = userDotDrawable
                            infoWindow = null
                        }
                        mv.overlays.add(userMarker)
                    }

                    mv.invalidate()
                }
            )

            // Floating "Center on car" button
            SmallFloatingActionButton(
                onClick = {
                    VibrationHelper.click(context)
                    mapView.controller.animateTo(GeoPoint(parkedLocation.lat, parkedLocation.lon), 17.5, 450L)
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

private fun createPinDrawable(
    context: android.content.Context,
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
