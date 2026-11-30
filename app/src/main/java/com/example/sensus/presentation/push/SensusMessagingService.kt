package com.example.sensus.presentation.push

import com.example.sensus.SensusApp
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Punto de entrada de FCM (FT-39). No escribe el token ni el contenido del mensaje en logs.
 */
class SensusMessagingService : FirebaseMessagingService() {

    /** FCM rota el token: se vuelve a registrar si hay usuario registrado y permiso de notificaciones. */
    override fun onNewToken(token: String) {
        (application as? SensusApp)?.notificationsDeviceSync?.sync(token)
    }

    /** Se invoca tanto con la app abierta como con mensajes de solo datos en segundo plano/cerrada. */
    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body = message.notification?.body ?: message.data["body"]
        PushNotificationPresenter.show(applicationContext, title, body, message.data)
    }
}
