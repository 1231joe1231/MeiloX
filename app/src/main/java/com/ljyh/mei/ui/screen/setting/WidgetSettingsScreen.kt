package com.ljyh.mei.ui.screen.setting

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ljyh.mei.R
import com.ljyh.mei.ui.local.LocalNavController
import com.ljyh.mei.ui.navigation.MeiloXPinnedListPage
import com.ljyh.mei.widget.WidgetFamily
import com.ljyh.mei.widget.WidgetPinResult
import com.ljyh.mei.widget.requestMusicWidget
import com.ljyh.mei.widget.widgetAppDetailsIntent
import com.ljyh.mei.widget.xiaomiWidgetPermissionIntent
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioListRow

@Composable
internal fun WidgetSettingsScreen() {
    val navController = LocalNavController.current
    val context = LocalContext.current
    var pendingFamily by rememberSaveable { mutableStateOf<WidgetFamily?>(null) }
    fun showRequestResult(result: WidgetPinResult) {
        val message = when (result) {
            WidgetPinResult.REQUESTED -> return
            WidgetPinResult.SHORTCUT_PERMISSION_REQUIRED -> R.string.widget_shortcut_permission_required
            WidgetPinResult.UNAVAILABLE -> R.string.widget_add_unavailable
        }
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
    val permissionEditor = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Permission editors do not have to return RESULT_OK after a change.
        val family = pendingFamily ?: return@rememberLauncherForActivityResult
        pendingFamily = null
        showRequestResult(requestMusicWidget(context, family))
    }
    fun addWidget(family: WidgetFamily) {
        val result = requestMusicWidget(context, family)
        if (result != WidgetPinResult.SHORTCUT_PERMISSION_REQUIRED) {
            showRequestResult(result)
            return
        }
        pendingFamily = family
        for (intent in listOf(xiaomiWidgetPermissionIntent(context), widgetAppDetailsIntent(context))) {
            try {
                permissionEditor.launch(intent)
                Toast.makeText(context, R.string.widget_shortcut_permission_required, Toast.LENGTH_LONG).show()
                return
            } catch (_: ActivityNotFoundException) {
                // Continue to the next permission screen.
            } catch (_: SecurityException) {
                // Some Xiaomi versions restrict access to the permission editor.
            }
        }
        pendingFamily = null
        showRequestResult(result)
    }

    MeiloXPinnedListPage(
        title = stringResource(R.string.settings_widgets),
        onNavigateBack = navController::navigateUp,
    ) {
        items(WidgetFamily.entries, key = { it.name }) { family ->
            SettingsGroupedList {
                GlasmioListRow(
                    title = stringResource(family.title),
                    detail = family.cells,
                    leading = {
                        Image(painterResource(family.preview), null, Modifier.size(72.dp, 36.dp))
                    },
                    trailing = { SfIcon("plus.circle", null, size = 22.dp) },
                    showTopSeparator = false,
                    onClick = { addWidget(family) },
                )
            }
        }
    }
}
