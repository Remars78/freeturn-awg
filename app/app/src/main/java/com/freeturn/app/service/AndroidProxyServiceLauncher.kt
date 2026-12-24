package com.freeturn.app.service

import android.content.Context
import android.content.Intent
import android.os.Build
import com.freeturn.app.R
import com.freeturn.app.data.AppPreferences
import com.freeturn.app.domain.proxy.ProxyServiceLauncher
import com.freeturn.app.domain.proxy.ProxyStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Единственная точка запуска/остановки [ProxyService] - для UI и внешних входов.
 * Здесь же персистится намерение пользователя: команда учтена, даже если сервис её
 * не получил (фон без права поднимать FGS), и переживает смерть процесса.
 */
class AndroidProxyServiceLauncher(
    private val context: Context,
    private val prefs: AppPreferences,
    private val store: ProxyStore
) : ProxyServiceLauncher {

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dispatchScope =
        CoroutineScope(Dispatchers.IO.limitedParallelism(1) + SupervisorJob())

    @Volatile private var desired: Boolean? = null

    override fun start(allowVkCallCreation: Boolean): Job {
        prefs.setProxyDesired(true)
        prefs.setEngineModeAsync(ENGINE_FREETURN)
        desired = true
        store.starting(directAwg = false)
        return dispatchScope.launch { sendStart(allowVkCallCreation) }
    }

    override fun startDirectAwg(profileId: String): Job {
        prefs.setProxyDesired(true)
        prefs.setEngineModeAsync(ENGINE_DIRECT_AWG)
        desired = true
        store.starting(directAwg = true)
        return dispatchScope.launch { sendStartDirectAwg(profileId) }
    }

    /**
     * Команда, а не `stopService`: пока `startForegroundService` ждёт в очереди,
     * останавливать нечего - `stopService` уходит впустую, и сервис поднимается уже
     * после отмены. Команда встаёт в ту же очередь и гасит его гарантированно.
     */
    override fun stop(): Job {
        prefs.setProxyDesired(false)
        desired = false
        store.idle()
        return dispatchScope.launch {
            try {
                context.startService(command(ProxyActions.STOP))
            } catch (_: Exception) {
                // Фон без права поднимать сервис - значит и поднимать уже нечего.
                context.stopService(Intent(context, ProxyService::class.java))
            }
        }
    }

    override fun restartIfRunning(): Job = dispatchScope.launch {
        if (desired == false || !store.status.value.busy) return@launch
        val wasDirect = store.status.value.directAwg
        store.starting(directAwg = wasDirect)
        if (wasDirect) sendStartDirectAwg(null) else sendStart()
    }

    private fun sendStart(allowVkCallCreation: Boolean = false) {
        try {
            val intent = command(ProxyActions.START)
                .putExtra(ProxyActions.ALLOW_VK_CALL_CREATION, allowVkCallCreation)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        } catch (e: Exception) {
            store.fail(context.getString(R.string.proxy_error_service, e.detail()))
        }
    }

    private fun sendStartDirectAwg(profileId: String?) {
        try {
            val intent = command(ProxyActions.START_DIRECT_AWG).apply {
                if (profileId != null) putExtra(ProxyActions.EXTRA_AWG_PROFILE_ID, profileId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        } catch (e: Exception) {
            store.fail(context.getString(R.string.proxy_error_service, e.detail()))
        }
    }

    private fun command(action: String) =
        Intent(context, ProxyService::class.java).setAction(action)

    companion object {
        const val ENGINE_FREETURN = "freeturn"
        const val ENGINE_DIRECT_AWG = "direct_awg"
    }
}
